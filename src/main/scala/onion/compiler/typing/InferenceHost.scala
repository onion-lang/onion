package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

/**
 * One call's type-argument inference: the constraints it collects, read two ways.
 * `src/main/onion-late/onion/compiler/typing/OnionMethodTypeInference.on` implements it;
 * [[GenericMethodTypeArguments]] keeps its Scala `Constraints` as the stand-in.
 */
trait InferenceConstraints {
  /** Only the type parameters the call constrained, with no default to a bound. */
  def constrainedOnly(): java.util.Map[String, Type]
  /** Every type parameter: inferred, else its lower limit, else its bound; violations reported. */
  def withDefaults(): java.util.Map[String, Type]
  /** Set by `withDefaults()`: some type parameter has limits no type meets. */
  def limitsConflict(): Boolean
}

trait MethodTypeInference {
  def constraints(host: InferenceHost, method: Method, args: Array[Term]): InferenceConstraints
}

object MethodTypeInference {
  private val chosen: MethodTypeInference =
    if (System.getProperty("onion.typeinference", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionMethodTypeInference").getConstructor().newInstance().asInstanceOf[MethodTypeInference]
      catch { case _: ClassNotFoundException => null }
  def inOnion: MethodTypeInference = if (chosen == null || StandIns.forced) null else chosen
}

/** What the Onion inference reaches of the typing in progress, for one call. */
final class InferenceHost(
  typing: Typing,
  val callNode: AST.Node,
  reportErrors: Boolean,
  classSubst: scala.collection.immutable.Map[String, Type],
  val expectedReturn: Type
) {
  def rootClass: ClassType = typing.rootClass
  def table: ClassTable = typing.table_
  def boxed(tp: Type): Type = typing.boxedTypeArgument(tp)
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID

  /** An E0000-style mismatch of two types; a bound error of the final inference is kept with the call. */
  def incompatible(finalInference: Boolean, node: AST.Node, left: Type, right: Type): Unit =
    if (reportErrors) {
      if (finalInference) typing.reportBoundError(callNode, INCOMPATIBLE_TYPE, node, left, right)
      else typing.report(INCOMPATIBLE_TYPE, node, left, right)
    }

  def substituteClass(tp: Type, defaultToBound: Boolean): Type =
    TypeSubstitution.substituteType(tp, classSubst, scala.collection.immutable.Map.empty, defaultToBound)
  def substituteWith(tp: Type, methodSubst: java.util.Map[String, Type], defaultToBound: Boolean): Type = {
    val b = scala.collection.immutable.Map.newBuilder[String, Type]
    methodSubst.forEach((k, v) => b += k -> v)
    TypeSubstitution.substituteType(tp, classSubst, b.result(), defaultToBound)
  }

  def upperBound(tp: TypeParameter): Type = tp.upperBound.orNull
  def isNonNull(tp: TypeParameter): Boolean = tp.nullability == Nullability.NonNull
  def lowerBound(w: WildcardType): Type = w.lowerBound.orNull

  def isSuperType(left: Type, right: Type): Boolean = TypeRules.isSuperType(left, right)
  def isAssignable(left: Type, right: Type): Boolean = TypeRules.isAssignable(left, right)
  def ownViewRejects(left: Type, right: Type): Boolean = TypeRelations.ownViewRejects(typing.table_, left, right)
  def boxSupertypeAccepts(applied: AppliedClassType, raw: ClassType): Boolean =
    TypeRelations.boxSupertypeAccepts(typing.table_, applied, raw)
  def typeVariableFitsAppliedBound(applied: AppliedClassType, tv: TypeVariableType): Boolean =
    TypeRelations.typeVariableFitsAppliedBound(applied, tv, typing.table_)
  def boundVariablesFit(upper: Type, actual: Type): Boolean = TypeRelations.boundVariablesFit(typing.table_, upper, actual)
  def joinsStrictly(upper: Type, other: Type): Boolean = TypeCheckingHelpers.joinsStrictly(typing.table_, upper, other)

  /** `target`'s view of `raw`: the one kept for that class, else the first of that name; null when none. */
  def viewOf(target: ClassType, raw: ClassType): AppliedClassType = TypingGlue.viewByClassOrName(target, raw)

  /** An empty `[]` or `[:]`: it carries no element type of its own. */
  def isEmptyCollectionLiteral(t: Term): Boolean = t match {
    case l: ListLiteral => l.elements.isEmpty
    case m: MapLiteral => m.keys.isEmpty
    case _ => false
  }
}
