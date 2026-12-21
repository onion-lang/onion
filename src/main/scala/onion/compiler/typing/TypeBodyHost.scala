package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

/**
 * What `OnionTypeBodies` (src/main/onion-late) asks of the body pass for the declarations it
 * walks: methods, functions, records, interfaces, enums and top-level variables. Scala lists
 * come back as arrays, options as `null`, and a scope to run code in takes a `Runnable`.
 */
final class TypeBodyHost private[typing] (
  typing: Typing,
  unitContext: TypingUnitContext,
  bodyContext: TypingBodyContext,
  body: TypingBodyPass,
  methodBodySupport: MethodBodySupport,
  declarationBodySupport: DeclarationBodySupport,
  assignabilitySupport: AssignabilitySupport
) {
  // What the typing pass made of a declaration
  def methodOf(node: AST.Node): MethodDefinition = typing.kernelNodeOf[MethodDefinition](node).orNull
  def classOf(node: AST.Node): ClassDefinition = typing.kernelNodeOf[ClassDefinition](node).orNull
  def fieldOf(node: AST.Node): FieldDefinition = typing.kernelNodeOf[FieldDefinition](node).orNull
  /** Makes `definition` the class being typed. */
  def enter(definition: ClassDefinition): Unit = {
    unitContext.currentDefinition = definition
    typing.find(definition.name).foreach(unitContext.currentMapper = _)
  }
  /** Runs `body` with the declaration's own type parameters in scope, after the enclosing
   *  ones (`fromUnit`) or alone. */
  def withTypeParams(node: AST.Node, fromUnit: Boolean, run: Runnable): Unit = {
    val own = typing.declaredTypeParams_.getOrElse(node, Seq())
    val outer = if (fromUnit) unitContext.currentTypeParams else typing.emptyTypeParams
    typing.openTypeParams(outer ++ own) { run.run() }
  }

  // Reporting
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def ABSTRACT_METHOD_WITH_BODY: SemanticError = SemanticError.ABSTRACT_METHOD_WITH_BODY
  def CONTRACTS_NOT_ENABLED: SemanticError = SemanticError.CONTRACTS_NOT_ENABLED
  def CONSTRUCTOR_IN_RECORD_OR_ENUM: SemanticError = SemanticError.CONSTRUCTOR_IN_RECORD_OR_ENUM
  def FUNCTION_BODY_REQUIRED: SemanticError = SemanticError.FUNCTION_BODY_REQUIRED
  def UNKNOWN_PARAMETER_NAME: SemanticError = SemanticError.UNKNOWN_PARAMETER_NAME
  def DUPLICATE_ARGUMENT: SemanticError = SemanticError.DUPLICATE_ARGUMENT
  def POSITIONAL_AFTER_NAMED: SemanticError = SemanticError.POSITIONAL_AFTER_NAMED
  def CONSTRUCTOR_NOT_FOUND: SemanticError = SemanticError.CONSTRUCTOR_NOT_FOUND
  def DUPLICATE_GLOBAL_VARIABLE: SemanticError = SemanticError.DUPLICATE_GLOBAL_VARIABLE
  def contractsOff: Boolean = bodyContext.contractMode == ContractMode.Off
  def contractsAtRuntime: Boolean = bodyContext.contractMode == ContractMode.Runtime
  def warnRecordInvariantNotEnforced(node: AST.RecordDeclaration): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.report(WarningCategory.ContractNotEnforced, node.location,
      onion.compiler.toolbox.Message("warning.W0026.record", node.name))
  }

  // Declarations, read as arrays
  def isAbstract(node: AST.MethodDeclaration): Boolean = AST.hasModifier(node.modifiers, AST.M_ABSTRACT)
  def isFinal(modifiers: Int): Boolean = AST.hasModifier(modifiers, AST.M_FINAL)
  def requiresOf(node: AST.MethodDeclaration): Array[AST.Expression] = node.requires.toArray
  def ensuresOf(node: AST.MethodDeclaration): Array[AST.Expression] = node.ensures.toArray
  def hasDefaults(args: List[AST.Argument]): Boolean = args.exists(_.defaultValue != null)
  /** A method that has something to type: a body, a contract clause or a parameter default. */
  def hasWorkInBody(node: AST.MethodDeclaration): Boolean =
    node.block != null || node.requires.nonEmpty || node.ensures.nonEmpty || hasDefaults(node.args)
  def sectionMembers(sections: List[AST.AccessSection]): Array[AST.MemberDeclaration] =
    sections.flatMap(_.members).toArray
  def recordMembers(node: AST.RecordDeclaration): Array[AST.MemberDeclaration] = sectionMembers(node.sections)
  def enumMembers(node: AST.EnumDeclaration): Array[AST.MemberDeclaration] = sectionMembers(node.sections)
  def synthesizedMethods(node: AST.RecordDeclaration): Array[AST.MethodDeclaration] = node.synthesizedMethods.toArray
  /** A record with nothing to type: no synthesized or user method, clause or component default. */
  def recordHasWork(node: AST.RecordDeclaration): Boolean =
    node.synthesizedMethods.nonEmpty || node.sections.nonEmpty || node.invariants.nonEmpty || node.histories.nonEmpty ||
      hasDefaults(node.args)
  def interfaceMethods(node: AST.InterfaceDeclaration): Array[AST.MethodDeclaration] = node.methods.toArray
  def interfaceHasClauses(node: AST.InterfaceDeclaration): Boolean = node.invariants.nonEmpty || node.histories.nonEmpty
  def constants(node: AST.EnumDeclaration): Array[AST.EnumConstant] = node.constants.toArray
  def constantArgs(constant: AST.EnumConstant): Array[AST.Expression] = constant.args.toArray
  def paramNames(node: AST.EnumDeclaration): Array[String] = node.params.map(_.name).toArray

  // The work the body pass does
  def methodLikeBody(method: MethodDefinition, node: AST.MethodDeclaration): Unit =
    methodBodySupport.processMethodLikeBody(method, node.args, node.block, node.requires, node.ensures)
  def functionBody(function: MethodDefinition, node: AST.FunctionDeclaration): Unit =
    methodBodySupport.processMethodLikeBody(function, node.args, node.block, node.requires, node.ensures)
  def bodilessDefaults(method: MethodDefinition, node: AST.MethodDeclaration): Unit =
    methodBodySupport.processBodilessDefaults(method, node.args)
  def bodilessContracts(method: MethodDefinition, node: AST.MethodDeclaration): Unit =
    methodBodySupport.processBodilessContracts(method, node.args, node.requires, node.ensures)
  def recordContracts(definition: ClassDefinition, node: AST.RecordDeclaration): Unit =
    methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
  def interfaceContracts(definition: ClassDefinition, node: AST.InterfaceDeclaration): Unit =
    methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
  def enumContracts(definition: ClassDefinition, node: AST.EnumDeclaration): Unit =
    methodBodySupport.processTypeContracts(definition, node.invariants, node.histories)
  def predefineRecordDefaults(node: AST.RecordDeclaration): Unit = declarationBodySupport.predefineRecordDefaults(node)
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = assignabilitySupport.processAssignable(node, expected, term)
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement = body.translate(node, context)
  def mapFrom(node: AST.TypeNode): Type = typing.mapFrom(node).orNull

  // Enum constants
  def enumConstructor(definition: ClassDefinition): ConstructorRef = definition.constructors.headOption.orNull
  /** The constructor's parameter types after the hidden name and ordinal. */
  def enumParamTypes(ctor: ConstructorRef): Array[Type] = ctor.getArgs.drop(2)
  /**
   * Each parameter's default, or `null` (#2948): a constant that omits one passes a default
   * argument, computed by a synthesized static method that sees the earlier parameters.
   */
  def enumDefaults(node: AST.EnumDeclaration, ctor: ConstructorRef): Array[Term] = {
    val count = ctor.getArgs.length - 2
    ctor match {
      case generated: ConstructorDefinition if node.params.exists(_.defaultValue != null) =>
        val hidden = List(
          AST.Argument(node.location, "$enumName", null),
          AST.Argument(node.location, "$enumOrdinal", null)
        )
        methodBodySupport.predefineConstructorDefaults(generated, hidden ++ node.params)
        val declared = generated.argumentsWithDefaults
        Array.tabulate(count)(i =>
          if (declared.length == generated.getArgs.length) declared(i + 2).defaultValue.orNull else null)
      case _ => new Array[Term](count)
    }
  }
  def staticContext(): LocalContext = {
    val context = new LocalContext
    context.setStatic(true)
    context
  }
  def rootClass: Type = bodyContext.rootClass
  def constructors(definition: ClassDefinition): AnyRef = definition.constructors
  /** `FIELD = new E("FIELD", ordinal, args...)`, a statement of the static initializer. */
  def constantInit(constant: AST.EnumConstant, definition: ClassDefinition, ctor: ConstructorRef, ordinal: Int,
                   args: Array[Term]): ActionStatement = {
    val stringType = typing.loadRequired("java.lang.String")
    val callArgs = Array[Term](new StringValue(constant.name, stringType), new IntValue(constant.location, ordinal)) ++ args
    new ExpressionActionStatement(new SetStaticField(constant.location, definition, definition.field(constant.name),
      new NewObject(ctor, callArgs)))
  }
  def setStaticInitializers(definition: ClassDefinition, statements: Array[ActionStatement]): Unit =
    definition.setStaticInitializers(statements)

  // Top-level variables
  def isVoid(tp: Type): Boolean = tp == BasicType.VOID
  def termType(term: Term): Type = term.`type`
  def setStatic(location: Location, owner: ClassType, field: FieldRef, value: Term): ActionStatement =
    new ExpressionActionStatement(new SetStaticField(location, owner, field, value))
  def emptyBlock(location: Location): ActionStatement = new StatementBlock(location)
  def block2(location: Location, first: ActionStatement, second: ActionStatement): ActionStatement =
    new StatementBlock(location, first, second)
  def hasField(klass: ClassDefinition, name: String): Boolean = klass.field(name) != null
  /** A new `public static` field of the script class; read-only for a top-level `val`. */
  def addStaticField(location: Location, klass: ClassDefinition, name: String, tp: Type, readOnly: Boolean): FieldDefinition = {
    val field = new FieldDefinition(location, AST.M_PUBLIC | AST.M_STATIC, klass, name, tp)
    if (readOnly) field.readOnly = true
    field
  }
  def addField(klass: ClassDefinition, field: FieldDefinition): Unit = klass.add(field)
  /** A literal initializer is also the field's class-file constant (#2811); else `null`. */
  def constantValueOf(init: AST.Expression, tp: Type): AnyRef = (init, tp) match {
    case (AST.IntegerLiteral(_, v, _), BasicType.INT) => Int.box(v)
    case (AST.LongLiteral(_, v), BasicType.LONG) => Long.box(v)
    case (AST.DoubleLiteral(_, v), BasicType.DOUBLE) => Double.box(v)
    case (AST.FloatLiteral(_, v), BasicType.FLOAT) => Float.box(v)
    case (AST.BooleanLiteral(_, v), BasicType.BOOLEAN) => Int.box(if (v) 1 else 0)
    case (AST.StringLiteral(_, v), t) if t.name == "java.lang.String" => v
    case _ => null
  }
  def setConstantValue(field: FieldDefinition, value: AnyRef): Unit = field.constantValue = value
  def readLocal(location: Location, binding: ClosureLocalBinding, tp: Type): Term =
    new RefLocal(location, binding.frameIndex, binding.index, tp)
}

/** The Onion walk over declaration bodies (`OnionTypeBodies.on`); `null` answers "no statement". */
trait TypeBodies {
  def processMethodDeclaration(node: AST.MethodDeclaration): Unit
  def processRecordDeclaration(node: AST.RecordDeclaration): Unit
  def processInterfaceDeclaration(node: AST.InterfaceDeclaration): Unit
  def processEnumDeclaration(node: AST.EnumDeclaration): Unit
  def processFunctionDeclaration(node: AST.FunctionDeclaration): Unit
  def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration, context: LocalContext): ActionStatement
  def processTopLevelVarDeclaration(node: AST.LocalVariableDeclaration, klass: ClassDefinition, context: LocalContext): ActionStatement
}

object TypeBodies {
  private val chosen: Class[?] =
    if (System.getProperty("onion.typebodies", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypeBodies")
      catch { case _: ClassNotFoundException => null }
  def create(host: TypeBodyHost): TypeBodies =
    if (chosen == null) null
    else chosen.getConstructor(classOf[TypeBodyHost]).newInstance(host).asInstanceOf[TypeBodies]
}
