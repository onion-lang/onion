package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingUnitContext

import scala.jdk.CollectionConverters.*

/**
 * A script's top level, field initializers and entry point, as the compiler calls the versions
 * written in Onion (`src/main/onion-late/onion/compiler/typing/OnionTopLevel.on`).
 * The body pass, [[ClassInitializerSupport]] and [[EntryPointSupport]] delegate
 * here; the Onion classes are required.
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

object TopLevelParts {
  private def load[A](name: String): A =
    try Class.forName("onion.compiler.typing." + name).getConstructor().newInstance().asInstanceOf[A]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: " + name + ", written in Onion, is not on the classpath", e) }
  private lazy val entryPoints: EntryPoints = load("OnionEntryPoints")
  private lazy val classInitializers: ClassInitializers = load("OnionClassInitializers")

  /** The versions written in Onion; the compiler has no others. */
  def entryPointsInOnion: EntryPoints = entryPoints
  def classInitializersInOnion: ClassInitializers = classInitializers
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
  body: TypingBody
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

  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement = body.translate(node, context)
  def processClass(node: AST.ClassDeclaration): Unit = body.processClassDeclaration(node)
  def processInterface(node: AST.InterfaceDeclaration): Unit = body.processInterfaceDeclaration(node)
  def processRecord(node: AST.RecordDeclaration): Unit = body.processRecordDeclaration(node)
  def processEnum(node: AST.EnumDeclaration): Unit = body.processEnumDeclaration(node)
  def processExtension(node: AST.ExtensionDeclaration): Unit = body.processExtensionDeclaration(node)
  def processFunction(node: AST.FunctionDeclaration): Unit = body.processFunctionDeclaration(node)
  /** The field initializer a top-level `val`/`var` becomes; null when it becomes a plain statement. */
  def processTopLevelVar(node: AST.LocalVariableDeclaration, klass: ClassDefinition, context: LocalContext): ActionStatement =
    body.processTopLevelVarDeclaration(node, klass, context).orNull
  /** The initializer of a global variable; null when it has none. */
  def processGlobalVariable(node: AST.GlobalVariableDeclaration, context: LocalContext): ActionStatement =
    body.processGlobalVariableDeclaration(node, context).orNull
  def attachStartAndMain(prepared: PreparedTopLevel): Unit =
    entryPointSupport.attachStartAndMain(prepared.klass, prepared.startMethod, prepared.statements,
      prepared.fieldInitStatements, prepared.context, prepared.argsType)
}
