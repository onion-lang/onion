package onion.compiler.typing

import onion.compiler.ClassTable
import onion.compiler.TypedAST.*

private[typing] object TypeRelations {
  def sameClass(left: ClassType, right: ClassType): Boolean =
    (left eq right) || (left.name == right.name)

  /** `expected` is a supertype of the box `boxed`. The box is a raw class, which an applied
   *  type accepts by erasure, so an applied `expected` is matched against the box's own view
   *  of that class: `Comparable[JInteger]` fits `Integer`, `Comparable[String]` does not
   *  (#2561, #2594). A nullable type argument is matched by its non-null form:
   *  `Comparable[JInteger?]` fits `Integer`, as a `JInteger` value already does. */
  def boxSupertypeAccepts(table: ClassTable, expected: ClassType, boxed: ClassType): Boolean = {
    val inOnion = TypeRelationChecks.inOnion
    inOnion.boxSupertypeAccepts(table, expected, boxed)
  }

  /** A plain class's own view of an interface fixes its type arguments: `Integer` is a
   *  `Comparable[Integer]` and nothing else, and no subclass can implement `Comparable`
   *  a second time. So an applied `expected` whose erasure the class reaches, but whose
   *  arguments its view contradicts (`Comparable[String]` for an `Integer` or a `JInteger`
   *  value), can hold no value of it (#2649). Only a concrete view decides: a raw generic
   *  class, a type variable on either side, or the class itself leave the old rule alone. */
  def ownViewRejects(table: ClassTable, expected: Type, actual: Type): Boolean =
    val inOnion = TypeRelationChecks.inOnion
    inOnion.ownViewRejects(table, expected, actual)

  /** An applied type argument `actual` (`Comparable[String]`) against an applied F-bound
   *  (`Comparable[Comparable[String]]`): its view of the bound's class must carry exactly
   *  the bound's type arguments, as a type argument is invariant. Only concrete types on
   *  both sides decide; a type variable, a wildcard or an unrelated class leaves the old
   *  rule alone (#2861). */
  def appliedViewMismatch(table: ClassTable, expected: AppliedClassType, actual: AppliedClassType): Boolean =
    val inOnion = TypeRelationChecks.inOnion
    inOnion.appliedViewMismatch(table, expected, actual)

  /** A bare, Onion-declared type variable (`[T]`, or `[T extends B?]`): its type
   *  arguments may be nullable, so `null` is a valid `T` and W0012 does not apply
   *  (#2500). `[T extends B]`, and the non-null view after a smart cast, do not. */
  def isBareNullableTypeVariable(tp: Type): Boolean = tp match {
    case tv: TypeVariableType => tv.nullability == Nullability.Nullable
    case _                    => false
  }

  /** A type variable fits an applied type its own bound reaches: `T extends
   *  Comparable[T]` is a `Comparable[T]` (#2338). The bound must be applied (a raw
   *  `T extends Comparable` says nothing about type arguments), and each of the
   *  bound's type arguments must be the very type expected: a variable matches only
   *  itself, never `Object` or another variable. Callers apply it at the top level
   *  only; inside a type-argument comparison arguments stay invariant. */
  def typeVariableFitsAppliedBound(expected: AppliedClassType, tv: TypeVariableType, table: ClassTable): Boolean =
    val inOnion = TypeRelationChecks.inOnion
    inOnion.typeVariableFitsAppliedBound(expected, tv, table)

  /** A bound that, once another parameter is substituted, names a type variable of the
   *  caller (`T extends List[B]` with `B := X`) admits only that variable where it names it:
   *  `X` itself, or a variable whose bound chain reaches `X`, at the top level; the very `X`
   *  inside a type argument. The general rule reads a variable slot as "anything", which
   *  let `List[Integer]` through as a `List[X]` (#2976 panel). A bound with no type variable
   *  in it is left to the general rule. */
  def boundVariablesFit(table: ClassTable, upper: Type, actual: Type): Boolean =
    val inOnion = TypeRelationChecks.inOnion
    inOnion.boundVariablesFit(table, upper, actual)

  private def sameTypeArguments(expected: Seq[Type], actual: Seq[Type], table: ClassTable): Boolean =
    expected.length == actual.length && expected.zip(actual).forall { case (e, a) => sameTypeArgument(e, a, table) }

  private def sameTypeArgument(expected: Type, actual: Type, table: ClassTable): Boolean = (expected, actual) match
    case (ev: TypeVariableType, av: TypeVariableType) => ev.widen eq av.widen
    case (_: TypeVariableType, _) | (_, _: TypeVariableType) => false
    // `Comparable[? super T]` and `? extends T`: the wildcard's bound decides, one way,
    // with a variable bound matched by identity as above.
    case (w: WildcardType, _: WildcardType) => false
    case (w: WildcardType, a) =>
      (if w.hasLowerBound then Some(w.lowerBoundOrNull) else None) match
        case Some(lb: TypeVariableType) => a.isInstanceOf[TypeVariableType] && TypeRules.isSuperTypeByIdentity(a, lb)
        case Some(lb) => isAssignableWithBoxing(a, lb, table)
        case None =>
          w.upperBound match
            case ub: TypeVariableType => TypeRules.isSuperTypeByIdentity(ub, a)
            case ub => isAssignableWithBoxing(ub, a, table)
    case (en: NullableType, an: NullableType) => sameTypeArgument(en.innerType, an.innerType, table)
    case (ea: AppliedClassType, aa: AppliedClassType) =>
      sameClass(ea.raw, aa.raw) && sameTypeArguments(ea.typeArguments, aa.typeArguments, table)
    case _ => isAssignableWithBoxing(expected, actual, table, topLevel = false) && isAssignableWithBoxing(actual, expected, table, topLevel = false)

  /** Constructor resolution's boxing-aware match: as `isAssignableWithBoxing`, except
    * that `null` never fills a primitive slot. Boxing the slot's type would let it
    * through for a `new`, an `extends A(..)` and a `: this(..)` alike, and nothing
    * after constructor resolution rejects it (#2828). Method calls keep the plain
    * check: their argument check reports E0000 at the `null` itself. */
  def isConstructorArgAssignable(expected: Type, actual: Type, table: ClassTable): Boolean =
    !(expected.isBasicType && actual.isNullType) && isAssignableWithBoxing(expected, actual, table)

  def isAssignableWithBoxing(expected: Type, actual: Type, table: ClassTable, topLevel: Boolean = true): Boolean =
    val inOnion = TypeRelationChecks.inOnion
    inOnion.isAssignableWithBoxing(expected, actual, table, topLevel)

}
