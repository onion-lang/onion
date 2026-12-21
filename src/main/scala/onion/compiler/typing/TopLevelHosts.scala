package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingUnitContext

import scala.jdk.CollectionConverters.*

/**
 * A script's top level, field initializers and entry point, as the compiler calls the versions
 * written in Onion (`src/main/onion-late/onion/compiler/typing/OnionTopLevel.on`).
 * [[TopLevelTypingSupport]], [[ClassInitializerSupport]] and [[EntryPointSupport]] delegate
 * here and keep their Scala bodies as the stand-in (`-Donion.toplevel=scala`); each method is
 * documented there.
 */
trait EntryPoints {
  def createMain(host: EntryPointHost, top: ClassType, ref: Method, name: String, args: Array[Type], ret: Type): MethodDefinition
  def attachStartAndMain(host: EntryPointHost, klass: ClassDefinition, startMethod: MethodDefinition,
    statements: java.util.List[ActionStatement], fieldInitStatements: java.util.List[ActionStatement],
    context: LocalContext, argsType: Type): Unit
}

trait ClassInitializers {
  /** Adds the initializer of a field declared with `modifiers` to `instance` or `statics`; nothing when it has none or it does not type. */
  def collectInitializer(host: ClassInitializerHost, modifiers: Int, init: AST.Expression, field: FieldDefinition,
    definition: ClassDefinition, instance: java.util.List[ActionStatement], statics: java.util.List[ActionStatement]): Unit
  def injectInstanceInitializers(host: ClassInitializerHost, classDef: ClassDefinition, initializers: java.util.List[ActionStatement]): Unit
}

trait TopLevelTyping {
  def prepareUnit(host: TopLevelHost, unit: AST.CompilationUnit): PreparedTopLevel
  def processToplevels(host: TopLevelHost, toplevels: Array[AST.Toplevel], prepared: PreparedTopLevel): Unit
  def finishUnit(host: TopLevelHost, prepared: PreparedTopLevel): Unit
}

object TopLevelParts {
  private def load[A](name: String): A =
    if (System.getProperty("onion.toplevel", "onion") == "scala") null.asInstanceOf[A]
    else
      try Class.forName("onion.compiler.typing." + name).getConstructor().newInstance().asInstanceOf[A]
      catch { case _: ClassNotFoundException => null.asInstanceOf[A] }
  private val entryPoints: EntryPoints = load("OnionEntryPoints")
  private val classInitializers: ClassInitializers = load("OnionClassInitializers")
  private val topLevel: TopLevelTyping = load("OnionTopLevelTyping")

  /** The versions written in Onion; null in the build step that compiles them, with `-Donion.toplevel=scala` and inside [[StandIns.run]]. */
  def entryPointsInOnion: EntryPoints = if (entryPoints == null || StandIns.forced) null else entryPoints
  def classInitializersInOnion: ClassInitializers = if (classInitializers == null || StandIns.forced) null else classInitializers
  def topLevelInOnion: TopLevelTyping = if (topLevel == null || StandIns.forced) null else topLevel
}

/** A script's top level while it is typed: what goes into `start`, and what of it initializes a field. */
final class PreparedTopLevel(
  val context: LocalContext,
  val statements: java.util.List[ActionStatement],
  val fieldInitStatements: java.util.List[ActionStatement],
  val klass: ClassDefinition,
  val argsType: Type,
  val startMethod: MethodDefinition
)

/** What the entry-point code written in Onion asks of the typing in progress. */
final class EntryPointHost(typing: Typing, addReturnNode: (ActionStatement, Type) => StatementBlock) {
  def newMethod(location: Location, modifiers: Int, owner: ClassType, name: String, args: Array[Type], ret: Type): MethodDefinition =
    new MethodDefinition(location, modifiers, owner, name, args, ret, null)
  def block(statements: java.util.List[ActionStatement]): StatementBlock = new StatementBlock(statements)
  def withVoidReturn(block: StatementBlock): StatementBlock = addReturnNode(block, BasicType.VOID)
  def warnDiscardedTopLevelStatements(location: Location, count: Int): Unit =
    typing.warningReporter_.discardedTopLevelStatements(location, count)
}

/** What the field-initializer code written in Onion asks of the typing in progress. */
final class ClassInitializerHost(
  typedFn: (AST.Expression, LocalContext, Type) => Option[Term],
  processAssignable: (AST.Node, Type, Term) => Term
) {
  /** The typed initializer; null when it does not type. */
  def typed(init: AST.Expression, context: LocalContext, expected: Type): Term = typedFn(init, context, expected).orNull
  /** The value converted to the field's type; null when it does not fit (reported). */
  def assignable(node: AST.Node, expected: Type, term: Term): Term = processAssignable(node, expected, term)
  def initializer(frame: LocalFrame, store: ActionStatement): ActionStatement = new FieldInitializerBlock(frame, store)
  def constructorsOf(classDef: ClassDefinition): Array[ConstructorRef] = classDef.constructors.toArray
  def setBlock(ctor: ConstructorDefinition, statements: java.util.List[ActionStatement]): Unit =
    ctor.block = new StatementBlock(statements.asScala.toSeq*)
}

/** What the top-level code written in Onion asks of the typing in progress, and the body pass's steps it hands declarations to. */
final class TopLevelHost(
  typing: Typing,
  unitContext: TypingUnitContext,
  entryPointSupport: EntryPointSupport,
  translateFn: (AST.BlockElement, LocalContext) => ActionStatement,
  processClassDeclaration: (AST.ClassDeclaration, LocalContext) => Unit,
  processInterfaceDeclaration: (AST.InterfaceDeclaration, LocalContext) => Unit,
  processRecordDeclaration: (AST.RecordDeclaration, LocalContext) => Unit,
  processEnumDeclaration: (AST.EnumDeclaration, LocalContext) => Unit,
  processExtensionDeclaration: AST.ExtensionDeclaration => Unit,
  processFunctionDeclaration: (AST.FunctionDeclaration, LocalContext) => Unit,
  processGlobalVariableDeclaration: (AST.GlobalVariableDeclaration, LocalContext) => Option[ActionStatement],
  processTopLevelVarDeclaration: (AST.LocalVariableDeclaration, ClassDefinition, LocalContext) => Option[ActionStatement]
) {
  def toplevels(unit: AST.CompilationUnit): Array[AST.Toplevel] = unit.toplevels.toArray
  def useTopClassMapper(): Unit = typing.findTopClassMapper.foreach(unitContext.currentMapper = _)
  def setCurrentDefinition(klass: ClassDefinition): Unit = unitContext.currentDefinition = klass
  /** The script's container class; null when the unit has none. */
  def topClassDefinition: ClassDefinition = typing.loadTopClass.collect { case cd: ClassDefinition => cd }.orNull
  def stringArgsType: ArrayType = entryPointSupport.stringArgsType
  def createStartMethod(unit: AST.CompilationUnit, klass: ClassDefinition, argsType: Type): MethodDefinition =
    entryPointSupport.createStartMethod(unit, klass, argsType)
  def allowUninitializedLocals(context: LocalContext): Unit = context.allowUninitializedLocal = true

  /**
   * A closure that captures a top-level `var`/`val` shares the cell of the script around it:
   * such names are boxed. A top-level `var` no statement reassigns narrows like a `val` (#273).
   * `argsBindingName` is a real parameter slot, so it is never boxed.
   */
  def markScriptVariables(context: LocalContext, unit: AST.CompilationUnit, argsBindingName: String): Unit = {
    val blockElements = unit.toplevels.collect { case be: AST.BlockElement => be }
    context.markAsBoxed(CapturedVariableScanner.scanElements(blockElements, Set(argsBindingName)))
    context.setReassignedNames(
      if (unit.topLevelAssignedNames != null) unit.topLevelAssignedNames // recorded by the parser
      else blockElements.flatMap(AssignedVariableScanner.scan).toSet)
    context.addClosureAssignedNames(blockElements.iterator.flatMap(e =>
      CapturedVariableScanner.assignedInClosures(e, n => AssignedVariableScanner.scan(n))).toSet)
  }

  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement = translateFn(node, context)
  def processClass(node: AST.ClassDeclaration, context: LocalContext): Unit = processClassDeclaration(node, context)
  def processInterface(node: AST.InterfaceDeclaration, context: LocalContext): Unit = processInterfaceDeclaration(node, context)
  def processRecord(node: AST.RecordDeclaration, context: LocalContext): Unit = processRecordDeclaration(node, context)
  def processEnum(node: AST.EnumDeclaration, context: LocalContext): Unit = processEnumDeclaration(node, context)
  def processExtension(node: AST.ExtensionDeclaration): Unit = processExtensionDeclaration(node)
  def processFunction(node: AST.FunctionDeclaration, context: LocalContext): Unit = processFunctionDeclaration(node, context)
  /** The field initializer a top-level `val`/`var` becomes; null when it becomes a plain statement. */
  def processTopLevelVar(node: AST.LocalVariableDeclaration, klass: ClassDefinition, context: LocalContext): ActionStatement =
    processTopLevelVarDeclaration(node, klass, context).orNull
  /** The initializer of a global variable; null when it has none. */
  def processGlobalVariable(node: AST.GlobalVariableDeclaration, context: LocalContext): ActionStatement =
    processGlobalVariableDeclaration(node, context).orNull
  def attachStartAndMain(prepared: PreparedTopLevel): Unit =
    entryPointSupport.attachStartAndMain(prepared.klass, prepared.startMethod, prepared.statements,
      prepared.fieldInitStatements, prepared.context, prepared.argsType)
}
