package onion.compiler.typing

import onion.compiler.{AST, ClassTable}
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing

/**
 * Common type checking utility functions shared across typing components.
 *
 * These functions are pure utilities that don't depend on typing state,
 * extracted to eliminate duplication across ClosureTyping, ControlExpressionTyping,
 * and TypingBodyPass.
 */
private[typing] object TypeCheckingHelpers {

  /** A type descriptor as the source wrote it, for diagnostics (#3009, #3159). */
  def writtenForm(desc: AST.TypeDescriptor): String = desc match {
    case AST.PrimitiveType(kind) => kind.toString.capitalize
    case AST.ParameterizedType(c, ps) => writtenForm(c) + ps.map(writtenForm).mkString("[", ", ", "]")
    case AST.ArrayType(c) => writtenForm(c) + "[]"
    case AST.NullableType(i) => writtenForm(i) + "?"
    case AST.FunctionType(List(p @ (_: AST.PrimitiveType | _: AST.ReferenceType)), r) =>
      writtenForm(p) + " -> " + writtenForm(r)
    case AST.FunctionType(ps, r) => ps.map(writtenForm).mkString("(", ", ", ")") + " -> " + writtenForm(r)
    case other => other.toString
  }

  /** A Java wildcard slot read at its bounds, as the expected type for retyping an argument:
   *  `Collection[? extends String]` expects a `Collection[String]`, so `[]` and `List::of()`
   *  infer a `List[String]`, which the wildcard slot then accepts (#3171). */
  def wildcardsAtBounds(formal: Type): Type = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.wildcardsAtBounds(formal) else standInWildcardsAtBounds(formal)
  }

  private def standInWildcardsAtBounds(formal: Type): Type = formal match {
    case ap: AppliedClassType if ap.typeArguments.exists(_.isInstanceOf[WildcardType]) =>
      AppliedClassType(ap.raw, ap.typeArguments.toList.map {
        case w: WildcardType => w.lowerBound.getOrElse(w.upperBound)
        case t => t
      })
    case _ => formal
  }

  /**
   * Recursively check if a type contains any type variables.
   * Used for generic type inference and structural type matching.
   */
  def containsTypeVariable(typ: Type): Boolean = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.containsTypeVariable(typ) else standInContainsTypeVariable(typ)
  }

  private def standInContainsTypeVariable(typ: Type): Boolean = typ match {
    case _: TypeVariableType => true
    case applied: AppliedClassType =>
      applied.typeArguments.exists(containsTypeVariable)
    case array: ArrayType =>
      containsTypeVariable(array.component)
    case nullable: NullableType =>
      containsTypeVariable(nullable.innerType)
    case w: WildcardType =>
      // A bounded wildcard such as `? extends U` / `? super U` carries a type
      // variable through its bound. Without recursing here, a SAM whose return
      // position is `? extends U` (java.util.function.Function<? super T,
      // ? extends U>: thenApply / Stream.map / Optional.map) was reported as
      // free of type variables, so the closure's expected return type was left
      // as the raw wildcard rather than being inferred, leaking `? extends U`
      // into later checks (issue #259).
      containsTypeVariable(w.upperBound) || w.lowerBound.exists(containsTypeVariable)
    case _ => false
  }

  // A value fits a slot typed by an Onion-declared type variable `tv` only
  // if it is a `tv`: the same variable (or its non-null view), or one whose
  // bound chain reaches it. Fitting `tv`'s bound is not enough -- `t = u`
  // between unrelated `T` and `U`, or `item = o` with `o: Object`, compiled
  // and then threw a ClassCastException on the next read (#2308). A Java
  // (platform) type variable keeps the loose rule: on a raw receiver it is
  // never instantiated, and Java's own erasure accepts its bound there.
  def fitsTypeVariable(tv: TypeVariableType, actual: Type): Boolean = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.fitsTypeVariable(tv, actual) else standInFitsTypeVariable(tv, actual)
  }

  private def standInFitsTypeVariable(tv: TypeVariableType, actual: Type): Boolean =
    tv.nullability == Nullability.Platform || isValueOf(tv, actual)

  private def isValueOf(tv: TypeVariableType, actual: Type): Boolean = actual match {
    case nt if nt.isNullType => true
    case rtv: TypeVariableType => (rtv.declared eq tv.declared) || isValueOf(tv, rtv.upperBound)
    case w: WildcardType => isValueOf(tv, w.upperBound)
    case n: NullableType => isValueOf(tv, n.innerType)
    case _ => false
  }

  // `isSuperType` alone, read through a type variable's bound, called `T` a
  // supertype of `String`; a branch join then typed `if c { t } else { "s" }`
  // as `T` and rejected its own else-branch, even under an `Object` target.
  /** Whether `other` joins into `upper` as `lub` reads it: a type variable takes only its
   *  own values, and type arguments that mention one must match. Collection literals use
   *  it to join their elements, so `[t, u]` in `S[T, U]` is not a `List[T]` (#2332). */
  def joinsStrictly(table: ClassTable, upper: Type, other: Type): Boolean = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.joinsStrictly(table, upper, other) else standInJoinsStrictly(table, upper, other)
  }

  private def standInJoinsStrictly(table: ClassTable, upper: Type, other: Type): Boolean =
    joinsInto(upper, other) && argumentsFit(table, upper, other)

  private def joinsInto(upper: Type, other: Type): Boolean =
    TypeRules.isSuperType(upper, other) && (upper match {
      case tv: TypeVariableType => fitsTypeVariable(tv, other)
      case n: NullableType => n.innerType match {
        case tv: TypeVariableType => fitsTypeVariable(tv, other)
        case _ => true
      }
      case _ => true
    })

  // A branch that is a type variable but not a value of the other branch's
  // type joins through its bound, as in Java: `if c { n } else { 3 }` with
  // `N extends Number` is a `Number`, not `Serializable`.
  // A bound that mentions a type variable joins through its raw class:
  // with `T extends Comparable[T]`, neither `t` nor `"s"` is accepted as a
  // `Comparable[T]`, so that join rejected both branches; `Comparable` takes
  // both, as on `main` before the retry existed.
  // A bare `T` may hold null, so its bound joins as nullable: otherwise
  // `(if c { t } else { "s" }).toString()` lost E0057 and threw at run time.
  // Collection literals join their elements through it too (#2589 review).
  def boundOf(t: Type): Type = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.boundOf(t) else standInBoundOf(t)
  }

  private def standInBoundOf(t: Type): Type = t match {
    case tv: TypeVariableType =>
      if (tv.nullability == Nullability.Nullable) NullableType.of(joinBound(tv)) else joinBound(tv)
    case n: NullableType => n.innerType match {
      case tv: TypeVariableType => NullableType.of(joinBound(tv))
      case _ => null
    }
    case _ => null
  }

  // Type arguments are invariant, and a slot whose type mentions a type
  // variable checks them strictly. A join must too: read loosely, `[t]` and
  // `[u]` in `P[T, U]` joined as `List[T]`, and the `[u]` branch was then
  // rejected even under an `Object` target (#2328 review). Arguments that
  // mention no type variable keep the loose rule they always had.
  private def argumentsFit(table: ClassTable, upper: Type, other: Type): Boolean = (upper, other) match {
    case (n: NullableType, o: NullableType) => argumentsFit(table, n.innerType, o.innerType)
    case (n: NullableType, o) => argumentsFit(table, n.innerType, o)
    case (ap: AppliedClassType, o: AppliedClassType) if containsTypeVariable(ap) || containsTypeVariable(o) =>
      val view =
        if (TypeRelations.sameClass(ap.raw, o.raw)) Some(o)
        else table.appliedViewsOf(o)(AppliedTypeViews.collectAppliedViewsFrom(o))
          .collectFirst { case (raw, v) if TypeRelations.sameClass(raw, ap.raw) => v }
      view.forall { v =>
        v.typeArguments.length == ap.typeArguments.length &&
          ap.typeArguments.zip(v.typeArguments).forall { case (e, a) => sameArgument(e, a) }
      }
    case _ => true
  }

  private def sameArgument(expected: Type, actual: Type): Boolean = (expected, actual) match {
    case (_: WildcardType, _) => true
    case (e: TypeVariableType, a: TypeVariableType) => e.declared eq a.declared
    case (e: AppliedClassType, a: AppliedClassType) if TypeRelations.sameClass(e.raw, a.raw) =>
      e.typeArguments.length == a.typeArguments.length &&
        e.typeArguments.zip(a.typeArguments).forall { case (x, y) => sameArgument(x, y) }
    case (e: NullableType, a: NullableType) => sameArgument(e.innerType, a.innerType)
    case (e, a) => !containsTypeVariable(e) && !containsTypeVariable(a)
  }

  // Applied types whose arguments do not fit each other join as their
  // common raw class, so both branches are accepted and nothing claims an
  // argument that one branch does not have.
  private def eraseIfArgumentsDiffer(table: ClassTable, join: Type, left: Type, right: Type): Type = join match {
    case ap: AppliedClassType if containsTypeVariable(ap) &&
        !(argumentsFit(table, ap, left) && argumentsFit(table, ap, right)) => ap.raw
    case other => other
  }

  private def joinBound(tv: TypeVariableType): Type = tv.upperBound match {
    case ap: AppliedClassType if containsTypeVariable(ap) => ap.raw
    case b => b
  }

  /**
   * Compute the least upper bound (LUB) of two types.
   *
   * @param table The class table (used to box a primitive branch to its wrapper)
   * @param node The AST node for error reporting
   * @param left First type
   * @param right Second type
   * @param rootClass The root class type (java.lang.Object)
   * @param reportError Function to report incompatible type errors
   * @return The LUB type, or null if types are incompatible
   */
  def leastUpperBound(
    table: ClassTable,
    node: AST.Node,
    left: Type,
    right: Type,
    rootClass: ClassType,
    reportError: (AST.Node, Type, Type) => Unit
  ): Type = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.leastUpperBound(table, left, right, rootClass, (l, r) => reportError(node, l, r))
    else standInLeastUpperBound(table, node, left, right, rootClass, reportError)
  }

  private def standInLeastUpperBound(
    table: ClassTable,
    node: AST.Node,
    left: Type,
    right: Type,
    rootClass: ClassType,
    reportError: (AST.Node, Type, Type) => Unit
  ): Type = {
    if (left == null || right == null) return null
    if (left.isBottomType) return right
    if (right.isBottomType) return left
    if (left eq right) return left
    if (left.isNullType && right.isNullType) return left
    // LUB(null, T) where T is a reference type is the *nullable* form T?, not the
    // raw T: the merged value genuinely may be null, so the result type must admit
    // it. Without this, branch merges that mix `null` with a reference type yield a
    // non-null type and spuriously trip the W0012 null-flow warning even when the
    // target is already declared nullable. (NullableType.of collapses T?? and
    // passes through types that can't be wrapped.)
    if (left.isNullType && !right.isNullType && right.isObjectType && !right.isNullable)
      return NullableType.of(right)
    if (right.isNullType && !left.isNullType && left.isObjectType && !left.isNullable)
      return NullableType.of(left)
    if ((left eq BasicType.VOID) || (right eq BasicType.VOID)) {
      if ((left eq BasicType.VOID) && (right eq BasicType.VOID)) return BasicType.VOID
      reportError(node, left, right)
      return null
    }
    if (joinsInto(left, right) && argumentsFit(table, left, right)) return left
    if (joinsInto(right, left) && argumentsFit(table, right, left)) return right
    val leftBound = boundOf(left)
    if (leftBound != null) return leastUpperBound(table, node, leftBound, right, rootClass, reportError)
    val rightBound = boundOf(right)
    if (rightBound != null) return leastUpperBound(table, node, left, rightBound, rootClass, reportError)
    if (!left.isBasicType && !right.isBasicType) {
      // Neither reference type is a supertype of the other: walk the class
      // hierarchy to the nearest common ancestor instead of collapsing straight
      // to Object. This keeps `if b { new Dog() } else { new Cat() }` typed as
      // their shared superclass `Animal` (and, for interface-only siblings, the
      // single shared interface), so members declared there stay callable.
      (left, right) match {
        case (la: AppliedClassType, ra: AppliedClassType) if TypeRelations.sameClass(la.raw, ra.raw) =>
          // Arguments that differ join as `Option[?]`, not the raw `Option`: a raw value
          // fits every instantiation, so `Option[String]` joined with `Option[Int]` was
          // accepted as an `Option[Int]` (#3255). A wildcard argument fits none.
          if (containsTypeVariable(la) || containsTypeVariable(ra) ||
              la.typeArguments.length != ra.typeArguments.length) return la.raw
          val any = new WildcardType(rootClass, None)
          return AppliedClassType(la.raw, la.typeArguments.toList.map(_ => any))
        case (lc: ClassType, rc: ClassType) =>
          return eraseIfArgumentsDiffer(table, nearestCommonAncestor(lc, rc, rootClass), lc, rc)
        case (la: ArrayType, ra: ArrayType) if la.dimension == ra.dimension =>
          // LUB of two array types is the array of their component LUB: JVM array
          // covariance makes `Dog[]`/`Cat[]` both assignable to `Animal[]`, so the
          // merged reference is already valid with no conversion (codegen-safe — the
          // element type is only a compile-time refinement of an object reference).
          // Only form it when the component LUB is a reference type; primitive-
          // component arrays (`int[]` vs `long[]`) share no common array supertype,
          // so fall back to Object. A no-op reporter is used for the recursive
          // component LUB so a mismatch falls back silently instead of erroring.
          val compLub = leastUpperBound(table, node, la.component, ra.component, rootClass, (_, _, _) => ())
          if (compLub != null && !compLub.isBasicType)
            return la.table.loadArray(compLub, la.dimension)
          else
            return rootClass
        case _ =>
          return rootClass
      }
    }
    // Exactly one side is a primitive and the other a reference (VOID already
    // handled above). A primitive and a reference share no common type unless the
    // primitive is boxed: box it to its wrapper and let the reference path compute
    // the LUB, so `if b { 1 } else { "s" }` merges to Object (Integer|String) and
    // `if b { 1 } else { someNumber }` merges to Number (Integer|Number), instead
    // of erroring. (issue #308)
    (left, right) match {
      case (lb: BasicType, _) if !right.isBasicType =>
        return leastUpperBound(table, node, Boxing.boxedType(table, lb), right, rootClass, reportError)
      case (_, rb: BasicType) if !left.isBasicType =>
        return leastUpperBound(table, node, left, Boxing.boxedType(table, rb), rootClass, reportError)
      case _ =>
    }
    reportError(node, left, right)
    null
  }

  /**
   * Nearest common ancestor of two class types when neither is a supertype of
   * the other. Prefers a common SUPERCLASS (walking `left`'s superclass chain
   * and returning the first ancestor that is also a supertype of `right`); if
   * that only reaches Object but there is exactly one shared interface, returns
   * that interface. When the choice is ambiguous (Onion has no intersection
   * types), falls back to `rootClass` (Object) — the previous behaviour.
   *
   * Whatever is returned is a genuine supertype of BOTH operands: superclass
   * candidates come from `left`'s own chain and are checked against `right`;
   * interface candidates are implemented by `left` and checked against `right`.
   */
  private def nearestCommonAncestor(
    left: ClassType,
    right: ClassType,
    rootClass: ClassType
  ): Type = {
    // Walk left's proper superclass chain (excluding Object) for the first
    // ancestor that is also a supertype of right.
    var superCandidate: ClassType = left.superClass
    while (superCandidate != null) {
      if ((superCandidate ne rootClass) &&
          (superCandidate.name != "java.lang.Object") &&
          TypeRules.isSuperType(superCandidate, right)) {
        return superCandidate
      }
      superCandidate = superCandidate.superClass
    }
    // No common superclass below Object. Look for shared interfaces (transitive)
    // implemented by left that are supertypes of right. A unique winner is the
    // LUB; multiple unrelated ones have no unique LUB without intersection
    // types, so fall back to Object.
    val commonIfaces = collectInterfaces(left).filter { iface =>
      (iface ne rootClass) && TypeRules.isSuperType(iface, right)
    }
    // Keep only the most specific interfaces (drop any that are a supertype of
    // another candidate), so `Speaker` wins even if it also extends a broader
    // interface both share.
    val mostSpecific = commonIfaces.filter { c =>
      !commonIfaces.exists(o => (o ne c) && TypeRules.isSuperType(c, o))
    }
    mostSpecific match {
      case Seq(single) => single
      case _           => rootClass
    }
  }

  /**
   * All interfaces (directly declared and transitively inherited, including
   * super-interfaces reached via superclasses) implemented by a class type.
   */
  private def collectInterfaces(tp: ClassType): List[ClassType] = {
    val seen = scala.collection.mutable.LinkedHashMap.empty[String, ClassType]
    def visitClass(c: ClassType): Unit = {
      if (c == null) return
      c.interfaces.foreach(visitInterface)
      visitClass(c.superClass)
    }
    def visitInterface(i: ClassType): Unit = {
      if (i == null || seen.contains(i.name)) return
      seen(i.name) = i
      i.interfaces.foreach(visitInterface)
    }
    visitClass(tp)
    seen.values.toList
  }

  /**
   * Check if two type arrays are identical by reference equality.
   */
  def sameTypes(left: Array[Type], right: Array[Type]): Boolean = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.sameTypes(left, right) else standInSameTypes(left, right)
  }

  private def standInSameTypes(left: Array[Type], right: Array[Type]): Boolean = {
    if (left.length != right.length) return false
    left.indices.forall(i => left(i) eq right(i))
  }

  /**
   * Check whether two types are the same, allowing a primitive type to match
   * its boxed counterpart (e.g. `Int` <-> `java.lang.Integer`).
   */
  def sameOrBoxed(table: ClassTable, a: Type, b: Type): Boolean = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.sameOrBoxed(table, a, b) else standInSameOrBoxed(table, a, b)
  }

  private def standInSameOrBoxed(table: ClassTable, a: Type, b: Type): Boolean = {
    if (a eq b) return true
    (a, b) match {
      case (bt: BasicType, ct: ClassType) if bt != BasicType.VOID =>
        Boxing.boxedType(table, bt) eq ct
      case (ct: ClassType, bt: BasicType) if bt != BasicType.VOID =>
        Boxing.boxedType(table, bt) eq ct
      case _ => false
    }
  }

  /**
   * Normalize a type for structural matching: wildcard types collapse to their
   * effective bound (`? super T` -> `T`, `? extends T` -> `T`).
   */
  def effectiveType(tp: Type): Type = {
    val inOnion = TypeJoins.inOnion
    if (inOnion != null) inOnion.effectiveType(tp) else standInEffectiveType(tp)
  }

  private def standInEffectiveType(tp: Type): Type = tp match {
    case w: WildcardType => w.lowerBound.getOrElse(w.upperBound)
    case other => other
  }

  /**
   * Ensures a term is boolean, unboxing java.lang.Boolean if needed.
   * Reports via reportError when the result is still non-boolean and returns
   * the (possibly unboxed) term either way; callers decide how to recover.
   */
  def ensureBoolean(
    table: ClassTable,
    node: AST.Node,
    term: Term,
    reportError: (AST.Node, Type) => Unit
  ): Term = {
    if (term == null) return null
    val result = Boxing.tryUnboxToBoolean(table, term)
    if (result.`type` != BasicType.BOOLEAN) {
      reportError(node, result.`type`)
    }
    result
  }
}
