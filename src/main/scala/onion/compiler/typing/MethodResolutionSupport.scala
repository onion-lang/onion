package onion.compiler.typing

import onion.compiler.TypedAST.*
import onion.compiler.ClassTable

import scala.collection.mutable.HashMap

private[compiler] final class MethodResolutionSupport(
  views: scala.collection.immutable.Map[ClassType, AppliedClassType],
  params: Array[Term],
  table: ClassTable
) {
  // Created on first use: a support object is built per call site, and most call sites
  // never touch all three. (Plain null checks -- a `lazy val` here measurably slowed the
  // hot path.)
  private var methodArgsWithTypeParamsCache0: HashMap[Method, Array[Type]] = null
  private def methodArgsWithTypeParamsCache: HashMap[Method, Array[Type]] =
    if methodArgsWithTypeParamsCache0 == null then methodArgsWithTypeParamsCache0 = HashMap[Method, Array[Type]]()
    methodArgsWithTypeParamsCache0
  private var viewSubstCache0: HashMap[ClassType, scala.collection.immutable.Map[String, Type]] = null
  private def viewSubstCache: HashMap[ClassType, scala.collection.immutable.Map[String, Type]] =
    if viewSubstCache0 == null then viewSubstCache0 = HashMap[ClassType, scala.collection.immutable.Map[String, Type]]()
    viewSubstCache0
  private val emptySubst = scala.collection.immutable.Map.empty[String, Type]

  def specializedArgs(method: Method): Array[Type] =
    table.specializedArgsOf(views, method)(
      {
        val args = method.arguments
        val substituted = new Array[Type](args.length)
        val ownerSubst = ownerViewSubst(method)
        var i = 0
        while i < args.length do
          // Leave a class type parameter with no concrete substitution (a
          // same-class self-call, `ownerSubst` empty) as the variable itself
          // rather than collapsing it to its declared bound. Collapsing made
          // `set(v: T)` inside `[B, T extends B, U extends B]` effectively
          // check the *bound* B against an argument's type, so a sibling
          // `U extends B` -- never actually assignable to T -- matched by
          // coincidentally sharing that same bound (#2259 review repro,
          // reproduced at runtime as a ClassCastException). Matching against
          // T itself lets isSuperType's identity-aware chain walk tell "the
          // argument's chain passes through T" apart from "both happen to
          // share a bound", exactly as it already does for a direct
          // assignment or return.
          substituted(i) = TypeSubstitution.substituteType(args(i), ownerSubst, emptySubst, defaultToBound = false)
          i += 1
        substituted
      }
    )

  def applicable(method: Method): Boolean = applicable(method, narrowConstants = true)

  /** `narrowConstants = false` is Java's invocation context: an int literal is never narrowed to byte/short/char. */
  def applicable(method: Method, narrowConstants: Boolean): Boolean = {
    // Substitution preserves arity. Reject impossible candidates before creating
    // specialized parameter arrays or inspecting generic parameter names.
    val arity = method.argumentCount
    if method.isVararg && arity > 0 then
      if params.length < arity - 1 then return false
    else
      if params.length < method.minArguments || params.length > arity then return false

    val expected = specializedArgs(method)
    val methodTypeParams = table.typeParamNamesOf(method)
    val argsWithTypeParams =
      if methodTypeParams.nonEmpty then methodArgsWithTypeParams(method) else expected

    def checkArg(idx: Int): Boolean =
      if methodTypeParams.nonEmpty && containsMethodTypeParam(argsWithTypeParams(idx), methodTypeParams) then
        structuralMatch(argsWithTypeParams(idx), params(idx).`type`, methodTypeParams)
      else if writesIntoUnknown(expected(idx), params(idx).`type`) then false
      else
        isAssignableWithBoxing(expected(idx), params(idx).`type`) ||
          TypeRules.emptyCollectionLiteralAccepts(expected(idx), params(idx)) ||
          (expected(idx) match {
            case bt: BasicType if narrowConstants => ConstantNarrowing.constantIntOf(params(idx)).exists(v => ConstantNarrowing.fits(bt, v))
            case _ => false
          })

    if method.isVararg && expected.nonEmpty then
      val fixedArgCount = expected.length - 1
      val varargType = expected.last
      if !varargType.isArrayType then return false

      val componentType = varargType.asInstanceOf[ArrayType].base
      val componentTypeWithParams =
        if methodTypeParams.nonEmpty then
          argsWithTypeParams.last match
            case at: ArrayType => at.base
            case _ => componentType
        else componentType

      var i = 0
      while i < fixedArgCount do
        if !checkArg(i) then return false
        i += 1

      if params.length == expected.length then
        val lastParamType = params.last.`type`
        if lastParamType.isArrayType && TypeRules.isSuperType(varargType, lastParamType) then
          true
        else if methodTypeParams.nonEmpty && containsMethodTypeParam(componentTypeWithParams, methodTypeParams) then
          structuralMatch(componentTypeWithParams, lastParamType, methodTypeParams) &&
            viewBindingsAgree(slotPairs(argsWithTypeParams, componentTypeWithParams, fixedArgCount), methodTypeParams)
        else
          isAssignableWithBoxing(componentType, lastParamType)
      else if params.length > expected.length then
        var j = fixedArgCount
        while j < params.length do
          val argOk =
            if methodTypeParams.nonEmpty && containsMethodTypeParam(componentTypeWithParams, methodTypeParams) then
              structuralMatch(componentTypeWithParams, params(j).`type`, methodTypeParams)
            else
              isAssignableWithBoxing(componentType, params(j).`type`)
          if !argOk then return false
          j += 1
        viewBindingsAgree(slotPairs(argsWithTypeParams, componentTypeWithParams, fixedArgCount), methodTypeParams)
      else
        true
    else
      var i = 0
      while i < params.length do
        if !checkArg(i) then return false
        i += 1
      viewBindingsAgree(argsWithTypeParams.toSeq.zip(params.map(_.`type`)), methodTypeParams)
  }

  /**
   * A method type variable bound through a plain class's applied view (`String` as
   * `Comparable[String]`, #2845) is invariant there, so every argument whose formal is that
   * bare variable must fit the binding: `pick[T](c: Comparable[T], d: T)` does not accept
   * `("a", 1)`, and the `Object` overload must win as in Java.
   */
  private def slotPairs(formals: Array[Type], component: Type, fixed: Int): Seq[(Type, Type)] =
    (0 until params.length).map { k =>
      (if k < fixed then formals(k) else component, params(k).`type`)
    }

  private def viewBindingsAgree(slots: Seq[(Type, Type)], methodTypeParams: Set[String]): Boolean =
    if methodTypeParams.isEmpty then return true
    val bound = scala.collection.mutable.Map.empty[String, Type]
    slots.foreach { (formal, actual) =>
      (formal, actual) match
        case (ae: AppliedClassType, aa: ClassType) if !aa.isInstanceOf[AppliedClassType] && !sameClass(ae.raw, aa) =>
          table.appliedViewsOf(aa)(AppliedTypeViews.collectAppliedViewsFrom(aa))
            .collectFirst { case (raw, view) if sameClass(raw, ae.raw) => view }
            .foreach { view =>
              ae.typeArguments.zip(view.typeArguments).foreach {
                case (tv: TypeVariableType, a: ClassType) if methodTypeParams.contains(tv.name) && !bound.contains(tv.name) =>
                  bound(tv.name) = a
                case _ =>
              }
            }
        case _ =>
    }
    if bound.isEmpty then return true
    // Every formal that mentions a bound variable must accept its argument with the binding
    // substituted, wherever the variable sits: `d: T`, `d: Comparable[T]` and `d: List[T]`
    // alike. This is the check the call gets after selection, so a candidate that passes here
    // cannot fail there.
    val subst = bound.toMap
    val empty = scala.collection.immutable.Map.empty[String, Type]
    slots.forall { (formal0, actual) =>
      if mentionsAny(formal0, subst.keySet) then
        val formal = TypeSubstitution.substituteType(formal0, empty, subst, defaultToBound = false)
        if containsMethodTypeParam(formal, methodTypeParams) then
          structuralMatch(formal, actual, methodTypeParams)
        else
          isAssignableWithBoxing(formal, actual) || viewFits(formal, actual)
      else true
    }

  private def mentionsAny(tp: Type, names: Set[String]): Boolean = tp match
    case tv: TypeVariableType => names.contains(tv.name)
    case ap: AppliedClassType => ap.typeArguments.exists(mentionsAny(_, names))
    case at: ArrayType => mentionsAny(at.component, names)
    case n: NullableType => mentionsAny(n.innerType, names)
    case _ => false

  /** A plain class fits an applied formal through its own applied view with equal arguments. */
  private def viewFits(formal: Type, actual: Type): Boolean = (formal, actual) match
    case (ae: AppliedClassType, aa: ClassType) if !aa.isInstanceOf[AppliedClassType] =>
      table.appliedViewsOf(aa)(AppliedTypeViews.collectAppliedViewsFrom(aa))
        .collectFirst { case (raw, view) if sameClass(raw, ae.raw) => view }
        .exists(view => view.typeArguments.length == ae.typeArguments.length &&
          view.typeArguments.zip(ae.typeArguments).forall((a, e) => isAssignableWithBoxing(e, a) && isAssignableWithBoxing(a, e)))
    case _ => false

  /**
   * Whether every reference argument fills its slot by the rule the argument check after
   * selection applies (`AssignabilitySupport.fitsWithoutConversion`), for each slot whose
   * type mentions a class type variable. `applicable` reads such a variable through its
   * bound, which accepts `List[Number]` for `List[T]` with `T extends Number`. Slots typed
   * by the method's own type parameters are inferred per call, so they are left to
   * `applicable`; primitives, null and empty collection literals are converted later and
   * are left alone too.
   */
  def typeVariableSlotsFit(method: Method): Boolean = {
    val expected = specializedArgs(method)
    val methodTypeParams = table.typeParamNamesOf(method)
    val argsWithTypeParams =
      if methodTypeParams.nonEmpty then methodArgsWithTypeParams(method) else expected
    val fixed = if method.isVararg then expected.length - 1 else expected.length
    var i = 0
    while i < params.length && i < fixed do
      val inferredPerCall =
        methodTypeParams.nonEmpty && containsMethodTypeParam(argsWithTypeParams(i), methodTypeParams)
      if !inferredPerCall && !AssignabilitySupport.typeVariableSlotFits(expected(i), params(i), table) then
        return false
      i += 1
    true
  }

  /**
   * Whether no `null` argument lands on a primitive formal. Java never lets `null` fill a
   * primitive slot, so `f(null)` against `f(Int)` and `f(String?)` is `f(String?)` (#2876),
   * as `new K(null)` already is. Used only to prefer among several applicable overloads:
   * a lone `f(Int)` still resolves and reports E0000 at the `null`.
   */
  def nullFitsNoPrimitive(method: Method): Boolean = {
    val expected = specializedArgs(method)
    val fixed = if method.isVararg then expected.length - 1 else expected.length
    var i = 0
    while i < params.length && i < fixed do
      val t = params(i).`type`
      if t != null && t.isNullType && expected(i).isBasicType then return false
      i += 1
    true
  }

  val specificityComparator: java.util.Comparator[Method] =
    new java.util.Comparator[Method] {
      override def compare(m1: Method, m2: Method): Int = {
        val a1 = specializedArgs(m1)
        val a2 = specializedArgs(m2)
        if TypeRules.isAllSuperType(a2, a1) then -1
        else if TypeRules.isAllSuperType(a1, a2) then 1
        else primitiveExactTiebreak(a1, a2)
      }
    }

  /**
   * Java-style most-specific tiebreak for primitive vs. reference overloads.
   *
   * When the subtype rule leaves two overloads incomparable (e.g.
   * `remove(int)` vs `remove(Object)` called with an Onion `Int`), prefer the
   * candidate whose formal parameter is the *exact* primitive matching the
   * primitive argument over one taking a reference/boxed/`Object` formal. This
   * mirrors JLS overload resolution narrowly: it only fires at positions where
   * the actual argument is a primitive and exactly one formal is that same
   * primitive while the other is a non-basic (reference) type. If both sides
   * "win" some positions (or neither does), the result stays ambiguous (0).
   */
  private def primitiveExactTiebreak(a1: Array[Type], a2: Array[Type]): Int = {
    if a1.length != a2.length || a1.length != params.length then return 0
    var oneBetter = false
    var twoBetter = false
    var i = 0
    while i < params.length do
      val actual = params(i).`type`
      if actual != null && actual.isBasicType then
        val f1 = a1(i)
        val f2 = a2(i)
        val f1Exact = (f1 eq actual)
        val f2Exact = (f2 eq actual)
        // "loses" = the other formal is a reference type (not the same primitive)
        if f1Exact && !f2Exact && !f2.isBasicType then oneBetter = true
        else if f2Exact && !f1Exact && !f1.isBasicType then twoBetter = true
      else if actual != null && !actual.isNullType && !actual.isBottomType then
        // A boxed argument (an Integer read out of a List[Int]): Java's phase 1 takes the
        // formal reached without unboxing -- `append(Object)` over `append(int)`.
        val f1 = a1(i)
        val f2 = a2(i)
        if !f1.isBasicType && f2.isBasicType then oneBetter = true
        else if !f2.isBasicType && f1.isBasicType then twoBetter = true
      i += 1
    if oneBetter && !twoBetter then -1
    else if twoBetter && !oneBetter then 1
    else 0
  }

  private def ownerViewSubst(method: Method): scala.collection.immutable.Map[String, Type] = {
    val owner0 = method.affiliation match
      case ap: AppliedClassType => ap.raw
      case ct: ClassType => ct
    viewSubstCache.getOrElseUpdate(
      owner0,
      views.get(owner0) match
        case Some(view) =>
          view.raw.typeParameters.map(_.name)(using onion.compiler.TypedAST.stringTag).zip(view.typeArguments).toMap
        case None =>
          emptySubst
    )
  }

  private def methodArgsWithTypeParams(method: Method): Array[Type] =
    methodArgsWithTypeParamsCache.getOrElseUpdate(
      method,
      {
        val args = method.arguments
        val substituted = new Array[Type](args.length)
        val ownerSubst = ownerViewSubst(method)
        var i = 0
        while i < args.length do
          substituted(i) = TypeSubstitution.substituteType(args(i), ownerSubst, emptySubst, defaultToBound = false)
          i += 1
        substituted
      }
    )

  private def isAssignableWithBoxing(target: Type, source: Type): Boolean =
    TypeRelations.isAssignableWithBoxing(target, source, table)

  /** A parameter whose type is a bare wildcard came from a receiver whose type argument is
    * unknown (`ArrayList[?]`, the join of `ArrayList[Int]` and `ArrayList[String]`). As in
    * Java, only `null` fits it: `xs.add("s")` would put a String into the `List[Int]` (#3263).
    * `? super X` still takes an `X`, and `addAll` over such a receiver takes no collection. */
  private def writesIntoUnknown(formal: Type, actual: Type): Boolean = formal match
    case w: WildcardType =>
      w.lowerBound match
        case Some(lb) => !actual.isNullType && !isAssignableWithBoxing(lb, actual)
        case None => !actual.isNullType
    // `addAll(Collection[? extends E])` with E unknown: `Collection[? extends ?]` (#3348).
    case applied: AppliedClassType if applied.typeArguments.exists(extendsUnknown) => !actual.isNullType
    case _ => false

  private def extendsUnknown(arg: Type): Boolean = arg match
    case w: WildcardType => w.lowerBound.isEmpty && w.upperBound.isInstanceOf[WildcardType]
    case _ => false

  private def containsMethodTypeParam(tp: Type, methodTypeParams: Set[String]): Boolean = tp match
    case tv: TypeVariableType => methodTypeParams.contains(tv.name)
    case applied: AppliedClassType => applied.typeArguments.exists(containsMethodTypeParam(_, methodTypeParams))
    case at: ArrayType => containsMethodTypeParam(at.base, methodTypeParams)
    case n: NullableType => containsMethodTypeParam(n.innerType, methodTypeParams)
    // A method type variable can hide inside a wildcard bound, e.g. the JDK's
    // `invokeAll(Collection[? extends Callable[T]])`. Without descending into
    // the wildcard bounds, T is treated as non-generic and the formal defaults
    // to its erased `Object` bound, so the call fails to resolve (issue #274).
    case w: WildcardType =>
      containsMethodTypeParam(w.upperBound, methodTypeParams) ||
        w.lowerBound.exists(containsMethodTypeParam(_, methodTypeParams))
    case _ => false

  private def sameClass(c1: ClassType, c2: ClassType): Boolean =
    TypeRelations.sameClass(c1, c2)

  // Only a type argument is "nested": a plain class's applied view binds a variable at the top
  // level of a formal, never inside another type's argument (javac does not look there; #2845).
  private def structuralMatchWithBoxing(expected: Type, actual: Type, methodTypeParams: Set[String]): Boolean =
    if expected.isBasicType && !actual.isBasicType then
      val boxedExpected = onion.compiler.toolbox.Boxing.boxedType(table, expected.asInstanceOf[BasicType])
      sameClass(boxedExpected, actual.asInstanceOf[ClassType])
    else if !expected.isBasicType && actual.isBasicType then
      val boxedActual = onion.compiler.toolbox.Boxing.boxedType(table, actual.asInstanceOf[BasicType])
      structuralMatch(expected, boxedActual, methodTypeParams, nested = true)
    else
      structuralMatch(expected, actual, methodTypeParams, nested = true)

  private def structuralMatch(expected: Type, actual: Type, methodTypeParams: Set[String], nested: Boolean = false): Boolean =
    (expected, actual) match
      // `T extends B` where `B` is another type parameter of the same method: what `B` binds to is
      // not known here, so the bound is checked by the inference, not by this filter (#2987).
      case (tv: TypeVariableType, _) if methodTypeParams.contains(tv.name) &&
          (tv.upperBound match
            case b: TypeVariableType => methodTypeParams.contains(b.name)
            case _ => false) => true
      case (tv: TypeVariableType, _) if methodTypeParams.contains(tv.name) =>
        if actual.isBasicType then
          val boxedActual = onion.compiler.toolbox.Boxing.boxedType(table, actual.asInstanceOf[BasicType])
          TypeRules.isSuperType(tv.upperBound, boxedActual)
        else
          TypeRules.isSuperType(tv.upperBound, actual)
      // A wildcard formal that carries a method type variable (e.g.
      // `? extends Callable[T]`) matches by descending into its bound. The
      // covariant `? extends E` case requires the actual argument to structurally
      // match E (so T can bind); `? super E` matches E contravariantly. Bounds
      // with no method type variable fall through to plain assignability so the
      // existing wildcard rules in isAssignable keep applying (issue #274).
      case (w: WildcardType, _) if containsMethodTypeParam(w, methodTypeParams) =>
        w.lowerBound match
          case Some(lb) => structuralMatch(lb, actual, methodTypeParams, nested)
          case None => structuralMatch(w.upperBound, actual, methodTypeParams, nested)
      case (ae: AppliedClassType, aa: AppliedClassType) =>
        if sameClass(ae.raw, aa.raw) && ae.typeArguments.length == aa.typeArguments.length then
          ae.typeArguments.zip(aa.typeArguments).forall { (e, a) =>
            structuralMatchWithBoxing(e, a, methodTypeParams)
          }
        else
          // Raw classes differ (e.g. formal Collection[...] vs actual
          // ArrayList[...]): align via the actual's applied supertype views so a
          // method type variable buried in a wildcard bound still gets a chance
          // to match structurally (issue #274).
          val actualViews = AppliedTypeViews.collectAppliedViewsFrom(aa)
          actualViews.get(ae.raw)
            .orElse(actualViews.find((k, _) => k.name == ae.raw.name).map(_._2)) match
            case Some(view) =>
              ae.typeArguments.length == view.typeArguments.length &&
                ae.typeArguments.zip(view.typeArguments).forall { (e, a) =>
                  structuralMatchWithBoxing(e, a, methodTypeParams)
                }
            case None =>
              isAssignableWithBoxing(expected, actual)
      case (ae: AppliedClassType, aa: ClassType) if !aa.isInstanceOf[AppliedClassType] =>
        if sameClass(ae.raw, aa) then
          ae.typeArguments.forall {
            case tv: TypeVariableType => methodTypeParams.contains(tv.name)
            case _ => false
          }
        else if nested then false
        else
          // A plain class reaches the formal through its own applied view of it:
          // `String` is a `Comparable[String]`, so `id("a")` against
          // `[T](c: Comparable[T])` can bind T (#2845).
          table.appliedViewsOf(aa)(AppliedTypeViews.collectAppliedViewsFrom(aa))
            .collectFirst { case (raw, view) if sameClass(raw, ae.raw) => view } match
            case Some(view) =>
              ae.typeArguments.length == view.typeArguments.length &&
                ae.typeArguments.zip(view.typeArguments).forall {
                  // The view's argument binds a bare variable; a variable buried in a
                  // larger argument (`Comparable[List[T]]`) is not looked into.
                  case (tv: TypeVariableType, a) if methodTypeParams.contains(tv.name) =>
                    structuralMatchWithBoxing(tv, a, methodTypeParams)
                  case (e, a) => !containsMethodTypeParam(e, methodTypeParams) && structuralMatchWithBoxing(e, a, methodTypeParams)
                }
            case None => false
      case _ =>
        isAssignableWithBoxing(expected, actual)
}
