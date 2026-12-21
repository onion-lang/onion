package onion.compiler.typing

import onion.compiler.toolbox.OnionBoxingRules
import scala.jdk.CollectionConverters.*

import onion.compiler.{AST, ClassTable}
import onion.compiler.TypedAST.*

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
    case t: AST.PrimitiveType => t.kind.toString.capitalize
    case p: AST.ParameterizedType => writtenForm(p.component) + p.paramsList.asScala.map(writtenForm).mkString("[", ", ", "]")
    case a: AST.ArrayType => writtenForm(a.component) + "[]"
    case n: AST.NullableType => writtenForm(n.inner) + "?"
    case f: AST.FunctionType =>
      val ps = f.paramsList
      val args = if ps.size == 1 && (ps.get(0).isInstanceOf[AST.PrimitiveType] || ps.get(0).isInstanceOf[AST.ReferenceType])
        then writtenForm(ps.get(0))
        else ps.asScala.map(writtenForm).mkString("(", ", ", ")")
      args + " -> " + writtenForm(f.result)
    case other => other.toString
  }

  /** A Java wildcard slot read at its bounds, as the expected type for retyping an argument:
   *  `Collection[? extends String]` expects a `Collection[String]`, so `[]` and `List::of()`
   *  infer a `List[String]`, which the wildcard slot then accepts (#3171). */
  def wildcardsAtBounds(formal: Type): Type = {
    val inOnion = TypeJoins.inOnion
    inOnion.wildcardsAtBounds(formal)
  }

  /**
   * Recursively check if a type contains any type variables.
   * Used for generic type inference and structural type matching.
   */
  def containsTypeVariable(typ: Type): Boolean = {
    val inOnion = TypeJoins.inOnion
    inOnion.containsTypeVariable(typ)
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
    inOnion.fitsTypeVariable(tv, actual)
  }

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
    inOnion.joinsStrictly(table, upper, other)
  }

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
    inOnion.boundOf(t)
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
        else table.appliedViewsOf(o, () => AppliedTypeViews.collectAppliedViewsFrom(o)).asScala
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
    inOnion.leastUpperBound(table, left, right, rootClass, (l, r) => reportError(node, l, r))
  }

  /**
   * Check if two type arrays are identical by reference equality.
   */
  def sameTypes(left: Array[Type], right: Array[Type]): Boolean = {
    val inOnion = TypeJoins.inOnion
    inOnion.sameTypes(left, right)
  }

  /**
   * Check whether two types are the same, allowing a primitive type to match
   * its boxed counterpart (e.g. `Int` <-> `java.lang.Integer`).
   */
  def sameOrBoxed(table: ClassTable, a: Type, b: Type): Boolean = {
    val inOnion = TypeJoins.inOnion
    inOnion.sameOrBoxed(table, a, b)
  }

  /**
   * Normalize a type for structural matching: wildcard types collapse to their
   * effective bound (`? super T` -> `T`, `? extends T` -> `T`).
   */
  def effectiveType(tp: Type): Type = {
    val inOnion = TypeJoins.inOnion
    inOnion.effectiveType(tp)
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
    val result = OnionBoxingRules.tryUnboxToBoolean(table, term)
    if (result.`type` != BasicType.BOOLEAN) {
      reportError(node, result.`type`)
    }
    result
  }
}
