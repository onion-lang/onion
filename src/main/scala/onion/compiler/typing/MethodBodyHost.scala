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
    Option[(ConstructorDefinition, Array[Term], Array[AST.Node])]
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
  def accessOf(modifier: Int): Int = modifier & (AST.M_PUBLIC | AST.M_PROTECTED | AST.M_PRIVATE)
  def staticModifier: Int = AST.M_STATIC
  def syntheticModifier: Int = Modifier.SYNTHETIC
  def newMethod(location: Location, modifier: Int, definition: ClassDefinition, name: String, args: Array[Type], returnType: Type,
                typeParameters: Array[TypeParameter]): MethodDefinition =
    new MethodDefinition(location, modifier, definition, name, args, returnType, null, typeParameters)
}
