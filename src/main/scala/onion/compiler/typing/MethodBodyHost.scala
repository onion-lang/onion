package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

/**
 * Default arguments as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionParameterDefaults.on`). [[MethodBodySupport]]
 * delegates here and keeps its Scala bodies as the stand-in (`-Donion.parameterdefaults=scala`).
 */
trait ParameterDefaults {
  def predefineDefaults(method: MethodDefinition, args: Array[AST.Argument]): Unit
  def predefineConstructorDefaults(constructor: ConstructorDefinition, args: Array[AST.Argument]): Unit
  def predefineExtensionDefaults(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit
  def predefineExtensionParameterNames(node: AST.MethodDeclaration): Unit
  /** The static method an extension method is compiled to; null when there is none. */
  def findStaticExtensionMethod(definition: ClassDefinition, node: AST.MethodDeclaration, extMethod: ExtensionMethodDefinition, receiverType: Type): MethodDefinition
  /**
   * The callee's arguments, each with its default, if any. The owner is the callee: its name,
   * modifiers, type parameters and class (null for the class being typed).
   */
  def buildArgumentsWithDefaults(args: Array[AST.Argument], types: Array[Type], recordUsage: java.util.function.Consumer[String],
                                 ownerName: String, ownerModifier: Int, ownerTypeParameters: Array[TypeParameter], ownerClass: ClassDefinition): Array[MethodArgument]
}

object ParameterDefaults {
  private val chosen: Class[?] =
    if (System.getProperty("onion.parameterdefaults", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionParameterDefaults")
      catch { case _: ClassNotFoundException => null }
  def create(host: MethodBodyHost): ParameterDefaults =
    if (chosen == null) null
    else chosen.getConstructor(classOf[MethodBodyHost]).newInstance(host).asInstanceOf[ParameterDefaults]
}

/**
 * `def this(..) : Parent(..)` / `: this(..)` as the compiler calls the version written in Onion
 * (`OnionConstructorBodies.on`). [[MethodBodySupport]] keeps its Scala body as the stand-in
 * (`-Donion.constructorbodies=scala`).
 */
trait ConstructorBodies {
  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit
}

object ConstructorBodies {
  private val chosen: Class[?] =
    if (System.getProperty("onion.constructorbodies", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionConstructorBodies")
      catch { case _: ClassNotFoundException => null }
  def create(host: MethodBodyHost): ConstructorBodies =
    if (chosen == null) null
    else chosen.getConstructor(classOf[MethodBodyHost]).newInstance(host).asInstanceOf[ConstructorBodies]
}

/**
 * A method's, a constructor's and an extension method's body as the compiler calls the version
 * written in Onion (`OnionMethodBodies.on`): the context the body is typed in (parameters,
 * captured and shared ones boxed, defaults), the missing-return check, and where the typed block
 * goes. [[MethodBodySupport]] keeps its Scala bodies as the stand-in (`-Donion.methodbodies=scala`).
 */
trait MethodBodies {
  def processMethodLikeBody(method: MethodDefinition, args: Array[AST.Argument], block: AST.BlockExpression,
                            requires: Array[AST.Expression], ensures: Array[AST.Expression]): Unit
  def prepareConstructorContext(constructor: ConstructorDefinition, args: Array[AST.Argument], block: AST.Node): LocalContext
  def finishConstructorBody(constructor: ConstructorDefinition, initializer: Super, block: AST.BlockExpression,
                            context: LocalContext, primaryAssignments: Int): Unit
  def processExtensionMethodDeclaration(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit
  def processBodilessDefaults(method: MethodDefinition, args: Array[AST.Argument]): Unit
}

object MethodBodies {
  private val chosen: Class[?] =
    if (System.getProperty("onion.methodbodies", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionMethodBodies")
      catch { case _: ClassNotFoundException => null }
  def create(host: MethodBodyHost): MethodBodies =
    if (chosen == null) null
    else chosen.getConstructor(classOf[MethodBodyHost]).newInstance(host).asInstanceOf[MethodBodies]
}

/** What the Onion method-body typing reaches of the typing in progress. */
final class MethodBodyHost(
  typing: Typing,
  unitContext: TypingUnitContext,
  bodyContext: TypingBodyContext,
  support: MethodBodySupport,
  typedFn: (AST.Expression, LocalContext, Type) => Option[Term],
  processAssignableFn: (AST.Node, Type, Term) => Term,
  typedTermsFn: (Array[AST.Expression], LocalContext) => Array[Term],
  resolveWithNamedArgsFn: (AST.Node, List[AST.Expression], ClassType, LocalContext, Array[Term]) =>
    Option[(ConstructorDefinition, Array[Term], Array[AST.Node])],
  translateFn: (AST.BlockElement, LocalContext) => ActionStatement,
  addReturnNodeFn: (ActionStatement, Type) => StatementBlock
) {
  // Constructors.
  /** The constructor `node` declares; null when there is none. */
  def constructorOf(node: AST.ConstructorDeclaration): ConstructorDefinition = typing.kernelNodeOf[ConstructorDefinition](node).orNull
  def prepareConstructorContext(constructor: ConstructorDefinition, node: AST.ConstructorDeclaration): LocalContext =
    support.prepareConstructorContext(constructor, node.args, node.block)
  def finishConstructorBody(constructor: ConstructorDefinition, init: Super, node: AST.ConstructorDeclaration, context: LocalContext): Unit =
    support.finishConstructorBody(constructor, init, node.block, context, if node.primary then node.primaryAssignments else 0)
  def reportConstructorOnly(context: LocalContext): Unit = support.reportConstructorOnly(context)
  def superInitsOf(node: AST.ConstructorDeclaration): Array[AST.Expression] = node.superInits.toArray
  def hasNamedSuperArguments(node: AST.ConstructorDeclaration): Boolean = ArgumentHelpers.hasNamedArguments(node.superInits)
  /** The super/self initializer arguments typed while reading argument slots; null when any fails. */
  def typedSuperInits(node: AST.ConstructorDeclaration, context: LocalContext): Array[Term] =
    context.withArgumentSlots(typedTermsFn(node.superInits.toArray, context))
  /** The constructor, its arguments and their sources, bound by name with defaults filled; null when it failed (reported). */
  def resolveWithNamedArgs(node: AST.ConstructorDeclaration, targetClass: ClassType, context: LocalContext, positional: Array[Term]): Array[AnyRef] =
    context.withArgumentSlots(resolveWithNamedArgsFn(node, node.superInits, targetClass, context, positional))
      .map { case (c, params, sources) => Array[AnyRef](c, params, sources) }.orNull
  def evaluateInWrittenOrder(node: AST.ConstructorDeclaration, ctor: ConstructorDefinition, params: Array[Term], context: LocalContext): Array[Term] =
    ArgumentHelpers.evaluateInWrittenOrder(node.superInits, ctor.argumentsWithDefaults.toSeq.map(_.name), params, context)
  def newSuper(targetClass: ClassType, args: Array[Type], terms: Array[Term], selfDelegation: Boolean): Super =
    new Super(targetClass, args, terms, selfDelegation)
  def containsThis(term: Term): Boolean = TermWalk.exists(term) { case _: This => true; case _ => false }
  def findConstructor(targetClass: ClassType, params: Array[Term]): Array[ConstructorRef] = targetClass.findConstructor(params)
  def isMemberAccessible(member: MemberRef): Boolean = MemberAccess.isMemberAccessible(member, bodyContext.definition)
  def substitutedFormals(typeRef: ClassType, c: ConstructorRef): Array[Type] = {
    val classSubst = TypeSubstitution.classSubstitution(typeRef)
    c.getArgs.map(t => TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
  }
  def fillsDefaults(c: ConstructorRef, count: Int): Boolean = c match {
    case cd: ConstructorDefinition =>
      cd.argumentsWithDefaults != null && count < cd.argumentsWithDefaults.length && count >= cd.minArguments
    case _ => false
  }
  def isConstructorDefinition(c: ConstructorRef): Boolean = c.isInstanceOf[ConstructorDefinition]
  def ownViewRejects(expected: Type, actual: Type): Boolean = TypeRelations.ownViewRejects(bodyContext.table, expected, actual)
  def isConstructorArgAssignable(target: Type, source: Type): Boolean = TypeRelations.isConstructorArgAssignable(target, source, bodyContext.table)
  def isAssignableWithBoxing(target: Type, source: Type): Boolean = TypeRelations.isAssignableWithBoxing(target, source, bodyContext.table)
  def typeVariableSlotFits(slot: Type, arg: Term): Boolean = AssignabilitySupport.typeVariableSlotFits(slot, arg, bodyContext.table)
  def lambdaResultIsFree(term: Term): Boolean = AssignabilitySupport.lambdaResultIsFree(term)
  def containsTypeVariable(tp: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(tp)
  def wildcardsAtBounds(formal: Type): Type = TypeCheckingHelpers.wildcardsAtBounds(formal)
  /** `node` typed against `expected` with errors muted; null when it fails. */
  def typedQuietly(node: AST.Expression, context: LocalContext, expected: Type): Term =
    typing.withSuppressedReporting(typedFn(node, context, expected)).orNull
  def adaptArguments(terms: Array[Term], formals: Array[Type]): Array[Term] = onion.compiler.toolbox.Boxing.adaptArguments(bodyContext.table, terms, formals)
  def adaptArgument(term: Term, formal: Type): Term = onion.compiler.toolbox.Boxing.adaptArgument(bodyContext.table, term, formal)
  /** The primitive a box stands for; null for any other type. */
  def unboxedType(tp: Type): BasicType = onion.compiler.toolbox.Boxing.unboxedType(bodyContext.table, tp).orNull
  def unboxing(term: Term, target: BasicType): Term = onion.compiler.toolbox.Boxing.unboxing(bodyContext.table, term, target)
  def warnNullToNonNullable(location: Location, typeName: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.nullToNonNullable(location, typeName)
  }
  def termTypes(terms: Array[Term]): Array[Type] = if terms == null then Array.empty else terms.map(_.`type`)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def THIS_BEFORE_CONSTRUCTOR_DELEGATION: SemanticError = SemanticError.THIS_BEFORE_CONSTRUCTOR_DELEGATION
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE
  def AMBIGUOUS_CONSTRUCTOR: SemanticError = SemanticError.AMBIGUOUS_CONSTRUCTOR
  def CONSTRUCTOR_NOT_FOUND: SemanticError = SemanticError.CONSTRUCTOR_NOT_FOUND

  def definition: ClassDefinition = bodyContext.definition
  def argumentsOf(node: AST.MethodDeclaration): Array[AST.Argument] = node.args.toArray
  def hasDefault(arg: AST.Argument): Boolean = arg.defaultValue != null
  def methodArgument(name: String, tp: Type, default: Term): MethodArgument = MethodArgument(name, tp, Option(default))

  // The defaults typed ahead of the bodies, kept so a body's context reuses them.
  def hasPredefined(method: MethodDefinition): Boolean = support.predefinedDefaults.contains(method)
  def rememberPredefined(method: MethodDefinition, withDefaults: Array[MethodArgument], used: java.util.Set[String]): Unit = {
    import scala.jdk.CollectionConverters.*
    support.predefinedDefaults(method) = (withDefaults, used.asScala.toSet)
  }
  def hasPredefinedConstructor(c: ConstructorDefinition): Boolean = support.predefinedConstructorDefaults.contains(c)
  def rememberPredefinedConstructor(c: ConstructorDefinition, withDefaults: Array[MethodArgument], used: java.util.Set[String]): Unit = {
    import scala.jdk.CollectionConverters.*
    support.predefinedConstructorDefaults(c) = (withDefaults, used.asScala.toSet)
  }

  /** The extension method declared by `node`; null when there is none. */
  def extensionMethodOf(node: AST.MethodDeclaration): ExtensionMethodDefinition =
    typing.kernelNodeOf[ExtensionMethodDefinition](node).orNull
  /** `body` run with `node`'s own type parameters open beside the unit's. */
  def withMethodTypeParams(node: AST.MethodDeclaration, body: Runnable): Unit = {
    val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
    typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) { body.run() }
  }
  def methodsNamed(definition: ClassDefinition, name: String): Array[Method] = definition.methods(name).toArray
  /** The `this` parameter an extension method's static method takes first. */
  def receiverArgument(node: AST.MethodDeclaration, receiverType: Type): AST.Argument =
    AST.Argument(node.location, "this", AST.TypeNode(node.location, AST.ReferenceType(receiverType.name, true), false))
  /** The JVM descriptors of `types` after erasure, joined. */
  def erasedDescriptors(types: Array[Type]): String =
    types.map(t => onion.compiler.generics.Erasure.asmType(t).getDescriptor).mkString

  /**
   * The context a default's synthesized method is typed in: the parameters before it, unboxed,
   * and the later ones named so a read of them is reported.
   */
  def defaultContext(method: MethodDefinition, isStatic: Boolean, expr: AST.Expression, args: Array[AST.Argument], i: Int, prefixTypes: Array[Type]): LocalContext = {
    val context = new LocalContext
    if isStatic then context.setStatic(true)
    context.setMethod(method)
    context.setReassignedNames(bodyContext.assignedNames(expr))
    context.addClosureAssignedNames(CapturedVariableScanner.assignedInClosures(expr, bodyContext.assignedNames))
    context.markAsBoxed(CapturedVariableScanner.scanElements(List(expr)))
    args.take(i).zip(prefixTypes).foreach { (a, t) => context.addUnboxed(a.name, t, isMutable = false) }
    context.laterParameterNames = args.drop(i).map(_.name).toSet
    context
  }
  /** `expr` typed against `tp` and checked as an assignment; null when it fails. */
  def typedAssignable(expr: AST.Expression, context: LocalContext, tp: Type): Term =
    typedFn(expr, context, tp).map(term => processAssignableFn(expr, tp, term)).filter(_ != null).orNull
  def recordUsedNames(context: LocalContext, recordUsage: java.util.function.Consumer[String]): Unit =
    context.usedNames.foreach(n => recordUsage.accept(n))
  def tryCount: Int = bodyContext.tryCount
  def problemCount: Int = bodyContext.problemCount
  def setMayContainTry(method: MethodDefinition, value: Boolean): Unit = method.mayContainTry = value
  def returnBlock(location: Location, term: Term): StatementBlock = new StatementBlock(location, new Return(location, term))
  def isStatic(modifier: Int): Boolean = (modifier & AST.M_STATIC) != 0
  def isPublic(modifier: Int): Boolean = (modifier & AST.M_PUBLIC) != 0
  def accessOf(modifier: Int): Int = modifier & (AST.M_PUBLIC | AST.M_PROTECTED | AST.M_PRIVATE)
  def staticModifier: Int = AST.M_STATIC
  def syntheticModifier: Int = Modifier.SYNTHETIC
  def newMethod(location: Location, modifier: Int, definition: ClassDefinition, name: String, args: Array[Type], returnType: Type,
                typeParameters: Array[TypeParameter]): MethodDefinition =
    new MethodDefinition(location, modifier, definition, name, args, returnType, null, typeParameters)

  // Bodies.
  def translate(element: AST.BlockElement, context: LocalContext): ActionStatement = translateFn(element, context)
  def addReturnNode(statement: ActionStatement, returnType: Type): StatementBlock = addReturnNodeFn(statement, returnType)
  def voidType: Type = BasicType.VOID
  def definitelyReturns(statement: ActionStatement): Boolean = StatementReachability.definitelyReturns(statement)
  def isAssignable(target: Type, source: Type): Boolean = TypeRules.isAssignable(target, source)
  def statementsOf(block: StatementBlock): Array[ActionStatement] = block.statements.toArray
  def reportMissingReturn(at: AST.Node, name: String, returnType: Type, line: Integer): Unit =
    bodyContext.report(SemanticError.MISSING_RETURN, at, name, returnType, line)
  def reportUnused(context: LocalContext): Unit = typing.reportUnusedVariables(context)
  def withPrologue(context: LocalContext, body: ActionStatement): ActionStatement = {
    val prologue = context.parameterPrologue
    if prologue.isEmpty then body else new StatementBlock(prologue :+ body*)
  }
  def setConstructorBody(constructor: ConstructorDefinition, initializer: Super, block: StatementBlock, context: LocalContext,
                         primaryAssignments: Int): Unit = {
    constructor.block = block
    constructor.frame = context.getContextFrame
    constructor.primaryAssignments = primaryAssignments
  }
  def setSuperInitializer(constructor: ConstructorDefinition, initializer: Super): Unit = constructor.superInitializer = initializer
  def visitChildren(node: AST.Node, visitor: onion.compiler.NodeVisitor): Unit = ASTWalk.visitChildren(node)(visitor.visit)
  def isReturn(node: AST.Node): Boolean = node.isInstanceOf[AST.ReturnExpression]
  def extensionBlockOf(node: AST.MethodDeclaration): AST.BlockExpression = node.block
  def requiresOf(node: AST.MethodDeclaration): Array[AST.Expression] = node.requires.toArray
  def ensuresOf(node: AST.MethodDeclaration): Array[AST.Expression] = node.ensures.toArray
  def findStaticExtensionMethod(definition: ClassDefinition, node: AST.MethodDeclaration, extMethod: ExtensionMethodDefinition,
                                receiverType: Type): MethodDefinition =
    support.findStaticExtensionMethod(definition, node, extMethod, receiverType)

  // Parameters. A set of names stays a Scala set; the Onion code only asks whether it holds a name.
  /** The names `body` assigns; with no body, every parameter counts as assigned. */
  def assignedNames(args: Array[AST.Argument], body: AST.Node): AnyRef =
    if (body == null) args.map(_.name).toSet else bodyContext.assignedNames(body)
  def namesContain(names: AnyRef, name: String): Boolean = names.asInstanceOf[Set[String]].contains(name)
  def setReassignedNames(context: LocalContext, names: AnyRef): Unit = context.setReassignedNames(names.asInstanceOf[Set[String]])
  def addClosureAssignedNames(context: LocalContext, body: AST.Node): Unit =
    context.addClosureAssignedNames(CapturedVariableScanner.assignedInClosures(body, bodyContext.assignedNames))
  /** The parameters a closure captures while the body also assigns them. */
  def sharedParameters(args: Array[AST.Argument], body: AST.Node, assigned: AnyRef): AnyRef =
    CapturedVariableScanner.sharedParameters(args.map(_.name).toList, body, assigned.asInstanceOf[Set[String]])
  def markAsBoxed(context: LocalContext, names: AnyRef): Unit = context.markAsBoxed(names.asInstanceOf[Set[String]])
  def markCapturedVariables(context: LocalContext, args: Array[AST.Argument], block: AST.BlockExpression): Unit =
    context.markAsBoxed(CapturedVariableScanner.scan(block, args.map(_.name).toSet))
  def recordParameter(context: LocalContext, arg: AST.Argument): Unit = context.recordDeclaration(arg.name, arg.location, isParameter = true)
  /** `name = name#arg`, run before the body: the boxed copy of a shared parameter. */
  def copyFromArgumentSlot(arg: AST.Argument, index: Int, fromIndex: Int, tp: Type): ActionStatement =
    new ExpressionActionStatement(new SetLocal(arg.location, 0, index, tp, new RefLocal(arg.location, 0, fromIndex, tp)))

  // Defaults, reused when typed ahead of the bodies.
  def reusePredefined(method: MethodDefinition, context: LocalContext): Boolean = support.predefinedDefaults.get(method) match {
    case Some((withDefaults, used)) => used.foreach(context.recordUsage); method.setArgumentsWithDefaults(withDefaults); true
    case None => false
  }
  def reusePredefinedConstructor(constructor: ConstructorDefinition, context: LocalContext): Boolean =
    support.predefinedConstructorDefaults.get(constructor) match {
      case Some((withDefaults, used)) => used.foreach(context.recordUsage); constructor.setArgumentsWithDefaults(withDefaults); true
      case None => false
    }
  def methodDefaults(method: MethodDefinition, args: Array[AST.Argument], context: LocalContext): Array[MethodArgument] =
    support.argumentsWithDefaultsOfMethod(method, args.toList, method.arguments, context)
  def constructorDefaults(constructor: ConstructorDefinition, args: Array[AST.Argument], context: LocalContext): Array[MethodArgument] =
    support.argumentsWithDefaultsOfConstructor(constructor, args.toList, context)
  def extensionDefaults(staticMethod: MethodDefinition, args: Array[AST.Argument], context: LocalContext): Array[MethodArgument] =
    support.argumentsWithDefaultsOfExtension(staticMethod, args.toList, context)

  // Contracts, still typed by the Scala code.
  def typePreconditions(method: MethodDefinition, requires: Array[AST.Expression], context: LocalContext): Unit =
    method.preconditions = support.typeContractClauses(requires.toList, context, ContractScope.Pre)
  def setRequiresText(method: MethodDefinition, requires: Array[AST.Expression]): Unit =
    method.contractRequiresText = requires.toList.flatMap(onion.compiler.contracts.ContractText.write)
  def typePostconditions(method: MethodDefinition, ensures: Array[AST.Expression], context: LocalContext): Unit =
    method.postconditions = support.typePostconditions(method, ensures.toList, context)
  def setEnsuresText(method: MethodDefinition, ensures: Array[AST.Expression]): Unit = {
    method.contractEnsuresText = ensures.toList.flatMap(onion.compiler.contracts.ContractText.write)
    method.assertsResult = ensures.exists { case AST.Id(_, "result") => true; case _ => false }
  }
  def postconditionCount(method: MethodDefinition): Int = method.postconditions.size
  def isTrusted(method: MethodDefinition): Boolean = method.annotations.contains("Trusted")
  def warnTrusted(method: MethodDefinition, at: AST.Node): Unit =
    bodyContext.warningReporter.report(WarningCategory.ContractTrusted, at.location, onion.compiler.toolbox.Message("warning.W0027", method.name))
  /** Whether the method's class has an `invariant` or a `history`, its own or inherited. */
  def hasClassClauses(method: MethodDefinition): Boolean = method.classType match {
    case d: ClassDefinition => d.invariantSources.nonEmpty || d.historySources.nonEmpty || support.inheritedHistorySources(d).nonEmpty
    case _ => false
  }
  def isRuntimeContracts: Boolean = bodyContext.contractMode == ContractMode.Runtime
  /** Why an `ensures` cannot be guarded at run time; null when it can. */
  def ensuresRefusal(method: MethodDefinition, ensures: Array[AST.Expression]): String = EnsuresGuardSupport.refusal(method, ensures.toList).orNull
  def untypedRefusal: String = onion.compiler.toolbox.Message("warning.W0026.untyped")
  def warnNotGuarded(method: MethodDefinition, at: AST.Node, why: String): Unit = support.warnNotGuarded(method, at, why)
  def withRequiresGuards(method: MethodDefinition, requires: Array[AST.Expression], body: ActionStatement, args: Array[AST.Argument],
                         context: LocalContext): ActionStatement =
    support.withRequiresGuards(method, requires.toList, body, args.toList, context)
  def splitIntoBodyAndGuard(method: MethodDefinition, args: Array[AST.Argument], block: AST.BlockExpression, requires: Array[AST.Expression],
                            ensures: Array[AST.Expression], body: StatementBlock, context: LocalContext): Unit =
    support.splitIntoBodyAndGuard(method, args.toList, block, requires.toList, ensures.toList, body, context)
  /** The class's `invariant` guards a constructor runs after its body; null when there are none to run. */
  def constructionInvariantGuards(classType: ClassType): Array[ActionStatement] = classType match {
    case d: ClassDefinition if bodyContext.contractMode == ContractMode.Runtime && d.invariantSources.nonEmpty =>
      d.invariants.zip(d.invariantSources).map { case (t, s) => support.invariantGuard(d, "<init>", t, s, "invariant (after construction)") }.toArray
    case _ => null
  }
  def warnConstructorReturn(classType: ClassType, at: AST.Node): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.report(WarningCategory.ContractNotEnforced, at.location,
      onion.compiler.toolbox.Message("warning.W0026.constructorReturn", classType.name))
  }
  def newBlock(location: Location, statements: Array[ActionStatement]): StatementBlock = new StatementBlock(location, statements*)
}
