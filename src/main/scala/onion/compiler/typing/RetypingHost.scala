package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import java.util.{TreeSet => JTreeSet}
import java.util.function.{BiPredicate, Predicate}

import scala.jdk.CollectionConverters.*

/**
 * Call arguments re-typed against the parameter a call resolves to. `OnionArgumentRetyping.on`
 * implements it; [[ArgumentExpectedTypeRetyping]] calls it. An answer of null means
 * "nothing changed" (the Scala `None`).
 */
trait ArgumentRetyping {
  def retypeArguments(sourceType: ObjectType, name: String, args: Array[AST.Expression], params: Array[Term],
                      context: LocalContext, filter: Predicate[Method], receiverType: Type): Array[Term]
  def retypeArgumentsForOverloads(sourceType: ObjectType, name: String, args: Array[AST.Expression], params: Array[Term],
                                  context: LocalContext, filter: Predicate[Method], receiverType: Type,
                                  resolves: BiPredicate[Array[Term], Method]): Array[Term]
  def resolveArgsAfterFailure(sourceType: ObjectType, name: String, args: Array[AST.Expression], context: LocalContext,
                              filter: Predicate[Method], receiverType: Type): Array[Term]
  /** `params` itself when nothing changed. */
  def retypeTargetTypedClosures(callNode: AST.Node, method: Method, args: Array[AST.Expression], params: Array[Term],
                                classSubst: AnyRef, context: LocalContext, expected: Type): Array[Term]
  def isNestedGenericCall(e: AST.Expression): Boolean
  def isMalleable(e: AST.Expression): Boolean
}

object ArgumentRetyping {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.typing.OnionArgumentRetyping")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the argument re-typing (OnionArgumentRetyping) is missing from this build", e)
    }
  def create(host: RetypingHost): ArgumentRetyping =
    implementation.getConstructor(classOf[RetypingHost]).newInstance(host).asInstanceOf[ArgumentRetyping]
}

/** What the argument re-typing written in Onion reaches of the typing in progress. */
final class RetypingHost(typing: Typing, calls: CallTypingContext) {
  /** `expr` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(expr: AST.Expression, context: LocalContext, expected: Type): Term = calls.typed(expr, context, expected).orNull
  /** As [[typed]], its errors kept back: a speculative re-type. */
  def typedQuietly(expr: AST.Expression, context: LocalContext, expected: Type): Term =
    typing.withSuppressedReporting(calls.typed(expr, context, expected)).orNull
  def suppressedErrorCount: Long = typing.suppressedErrorCount
  /** The methods named `name` that `filter` keeps, in overload order. */
  def candidates(sourceType: ObjectType, name: String, filter: Predicate[Method]): Array[Method] = {
    val set = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(sourceType, name, set, m => filter.test(m))
    set.asScala.toArray
  }
  def classSubstitution(tp: Type): AnyRef = TypeSubstitution.classSubstitution(tp)
  def noSubstitution: AnyRef = scala.collection.immutable.Map.empty[String, Type]
  def substitute(tp: Type, classSubst: AnyRef, methodSubst: AnyRef, defaultToBound: Boolean): Type =
    TypeSubstitution.substituteType(tp, classSubst.asInstanceOf[scala.collection.immutable.Map[String, Type]],
      methodSubst.asInstanceOf[scala.collection.immutable.Map[String, Type]], defaultToBound)
  /** The method type arguments a call's other arguments and its target fix, errors kept back. */
  def inferWithoutDefaults(callNode: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, target: Type): AnyRef =
    typing.withSuppressedReporting {
      GenericMethodTypeArguments.inferWithoutDefaults(typing, callNode, method, params,
        classSubst.asInstanceOf[scala.collection.immutable.Map[String, Type]], target)
    }
  def containsTypeVariable(tp: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(tp)
  def isAssignable(expected: Type, actual: Type): Boolean = TypeRules.isAssignable(expected, actual)
  def hasTypeParameters(method: Method): Boolean = method.typeParameters.nonEmpty
  def typeParameterNames(method: Method): java.util.Set[String] = method.typeParameters.map(_.name).toSet.asJava

  // Types.
  def typeArguments(tp: Type): Array[Type] = tp match {
    case a: AppliedClassType => a.typeArguments.toArray
    case _ => Array()
  }
  def isApplied(tp: Type): Boolean = tp.isInstanceOf[AppliedClassType]
  def applied(of: Type, args: Array[Type]): Type = AppliedClassType(of.asInstanceOf[AppliedClassType].raw, java.util.Arrays.asList(args*))
  def nullableOf(tp: Type): Type = NullableType.of(tp)
  def nullableInner(tp: Type): Type = tp match {
    case n: NullableType => n.innerType
    case _ => null
  }
  def typeVariableName(tp: Type): String = tp match {
    case tv: TypeVariableType => tv.name
    case _ => null
  }
  def arrayBase(tp: Type): Type = tp match {
    case at: ArrayType => at.base
    case _ => null
  }
  def isWildcard(tp: Type): Boolean = tp.isInstanceOf[WildcardType]
  def wildcardUpper(tp: Type): Type = tp.asInstanceOf[WildcardType].upperBound
  /** A wildcard's lower bound; null for none. */
  def wildcardLower(tp: Type): Type = tp.asInstanceOf[WildcardType].lowerBound.orNull

  // The source.
  def arguments(node: AST.ClosureExpression): Array[AST.Argument] = node.argsList.asScala.toArray
  def elements(node: AST.BlockExpression): Array[AST.Node] = node.elementsList.asScala.toArray[AST.Node]
  def containsReturn(node: AST.Node): Boolean = new onion.compiler.OnionAstScans().containsReturn(node)
}
