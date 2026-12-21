package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.typing.session.TypingBodyContext

/**
 * `f(x)` where `f` is a local or field holding a function value, typed as `f.call(x)`.
 * `OnionCallableValues.on` implements it; [[CallableValueCallSupport]] keeps the stand-in.
 * The answer is one of [[CallableHost]]'s `found(term)`, `error()` or `notFound()`.
 */
trait CallableValues {
  def resolve(node: AST.UnqualifiedMethodCall, params: Array[Term], context: LocalContext, expected: Type): AnyRef
}

object CallableValues {
  private val chosen: Class[?] = SupportLoader.load("onion.callables", "onion.compiler.typing.OnionCallableValues")
  def create(host: CallableHost): CallableValues =
    if (chosen == null) null
    else chosen.getConstructor(classOf[CallableHost]).newInstance(host).asInstanceOf[CallableValues]
}

/**
 * The `case 1, 2, 3:` test of a value `select`: each pattern typed and checked against the
 * scrutinee, joined into `x == 1 || x == 2 || ...`. Null when a pattern fails (reported).
 * `OnionPatternEquals.on` implements it; [[PatternMatchSupport]] keeps the stand-in.
 */
trait PatternEquals {
  def processNodes(nodes: Array[AST.Expression], typeRef: Type, bind: ClosureLocalBinding, context: LocalContext): Term
}

object PatternEquals {
  private val chosen: Class[?] = SupportLoader.load("onion.patternequals", "onion.compiler.typing.OnionPatternEquals")
  def create(host: PatternHost): PatternEquals =
    if (chosen == null) null
    else chosen.getConstructor(classOf[PatternHost]).newInstance(host).asInstanceOf[PatternEquals]
}

/**
 * Finding the method a call names, and declaring a parameter.
 * `OnionMethodLookups.on` implements it; [[MethodLookupSupport]] keeps the stand-in.
 */
trait MethodLookups {
  /** The method; null when there is none (reported). */
  def findMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method
  /** The one accessible method, or `java.lang.Boolean`: TRUE when none exists (unreported), FALSE when one was reported. */
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type): AnyRef
  def types(terms: Array[Term]): Array[Type]
  def typeNames(types: Array[Type]): Array[String]
  /** The parameter's type, now in `context`; null when it fails (reported). */
  def addArgument(arg: AST.Argument, context: LocalContext): Type
}

object MethodLookups {
  private val chosen: Class[?] = SupportLoader.load("onion.methodlookups", "onion.compiler.typing.OnionMethodLookups")
  def create(host: LookupHost): MethodLookups =
    if (chosen == null) null
    else chosen.getConstructor(classOf[LookupHost]).newInstance(host).asInstanceOf[MethodLookups]
}

private object SupportLoader {
  /** The Onion class, or null when `-D<property>=scala` or the class is absent. */
  def load(property: String, className: String): Class[?] =
    if (System.getProperty(property, "onion") == "scala") null
    else
      try Class.forName(className)
      catch { case _: ClassNotFoundException => null }
}

/** What `OnionCallableValues` reaches: the call typing, locals and fields, and the typed tree. */
final class CallableHost(bodyContext: TypingBodyContext, calls: MethodCallTyping) {
  def found(term: Term): AnyRef = MethodFallbackLookup.Found(term)
  def error(): AnyRef = MethodFallbackLookup.Error
  def notFound(): AnyRef = MethodFallbackLookup.NotFound

  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def hasTypeArgs(node: AST.UnqualifiedMethodCall): Boolean = node.typeArgs.nonEmpty
  /** `f(args)` rewritten as `f.call(args)`. */
  def callNode(node: AST.UnqualifiedMethodCall): AST.MethodCall =
    new AST.MethodCall(node.location, new AST.Id(node.location, node.name), "call", node.args, Nil)
  /** The call typed on `target`; null when it fails (reported). */
  def typeCallOn(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type): Term =
    calls.typeMethodCallOnObject(node, target, targetType, params, context, expected).orNull

  def definition: ClassType = bodyContext.definition
  def isTopLevelClass(owner: ClassType): Boolean = bodyContext.topLevelClass.contains(owner)
  def findField(owner: ObjectType, name: String): FieldRef = MemberAccess.findField(owner, name)
  def isAccessible(member: MemberRef, owner: ClassType): Boolean = MemberAccess.isMemberAccessible(member, owner)
  def isStatic(member: MemberRef): Boolean = (member.modifier & AST.M_STATIC) != 0
  def staticFieldRef(node: AST.Node, owner: ClassType, field: FieldRef): Term = new RefStaticField(node.location, owner, field)
  def instanceFieldRef(owner: ClassType, field: FieldRef, context: LocalContext): Term =
    new RefField(if (context.isClosure) new OuterThis(owner) else new This(owner), field)
  def fieldNarrowing(context: LocalContext, name: String): Type = context.getFieldNarrowing(name).orNull
  def flowNarrowing(context: LocalContext, name: String): Type = context.getFlowNarrowing(name).orNull

  def refLocal(binding: ClosureLocalBinding): Term = new RefLocal(binding)
  def cast(term: Term, to: Type): Term = new AsInstanceOf(term, to)
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
}

/** What `OnionPatternEquals` reaches: typing a pattern, the typed tree's comparisons. */
final class PatternHost(
  bodyContext: TypingBodyContext,
  typedNode: (AST.Expression, LocalContext) => Option[Term],
  createEqualsForRef: (Term, Term) => Term
) {
  /** `node` typed; null when it fails (reported). */
  def typed(node: AST.Expression, context: LocalContext): Term = typedNode(node, context).orNull
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def isAssignable(target: Type, source: Type): Boolean = TypeRules.isAssignable(target, source)
  def rootClass: ClassType = bodyContext.rootClass
  def cast(term: Term, to: Type): Term = new AsInstanceOf(term, to)
  def refLocal(binding: ClosureLocalBinding): Term = new RefLocal(binding)
  def equalsRef(lhs: Term, rhs: Term): Term = createEqualsForRef(lhs, rhs)
  def equalTo(lhs: Term, rhs: Term): Term = new BinaryTerm(EQUAL, BasicType.BOOLEAN, lhs, rhs)
  def either(lhs: Term, rhs: Term): Term = new BinaryTerm(LOGICAL_OR, BasicType.BOOLEAN, lhs, rhs)
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
}

/** What `OnionMethodLookups` reaches: overload resolution, access checks, parameter types. */
final class LookupHost(typing: Typing, bodyContext: TypingBodyContext) {
  def findMethods(target: ObjectType, name: String, params: Array[Term]): Array[Method] =
    MethodResolution.findMethods(target, name, params, bodyContext.table)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def definition: ClassType = bodyContext.definition
  def isAccessible(member: MemberRef, receiver: Type): Boolean =
    MemberAccess.isMemberAccessible(member, bodyContext.definition, receiver)
  /** The argument types of an ambiguous call, for the E0006 message. */
  def ambiguousArguments(params: Array[Term], first: Method, second: Method): AnyRef =
    SemanticErrorReporter.AmbiguousCallArguments(
      params.map(t => if (t == null) null else t.`type`), first.isVararg, second.isVararg)
  /** The parameter's declared type; null when it does not resolve (reported). */
  def mapFrom(typeRef: AST.TypeNode): Type = typing.mapFrom(typeRef, bodyContext.mapper).orNull
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
  def AMBIGUOUS_METHOD: SemanticError = SemanticError.AMBIGUOUS_METHOD
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE
  def DUPLICATE_LOCAL_VARIABLE: SemanticError = SemanticError.DUPLICATE_LOCAL_VARIABLE
}
