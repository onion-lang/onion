package onion.compiler.tools;

import org.junit.Test;

/**
 * An empty list literal (`[]`) passed as a generic constructor argument whose
 * formal type is `List[T]` (or `List[G[T]]` for some other generic `G`) used
 * to be typed with no expected type before the constructor was resolved, so
 * its element type defaulted to `Object`. `List[Object]` is not assignable to
 * `List[Int]` under invariant generics, so the constructor was rejected as
 * not found (`E0021`) even though a matching constructor plainly exists --
 * `new Simple[Int](1, [])` failed while the equivalent non-empty-list call
 * and the equivalent plain generic function call both worked.
 *
 * Ordinary method/static/unqualified calls already retype a malleable
 * argument (a collection literal, or a generic static/unqualified call)
 * against the resolved candidate's expected parameter type when the eager
 * resolution fails (`ArgumentExpectedTypeRetyping`, issue #232). Constructor
 * resolution (`ConstructionTyping.typeNewObject`) did not use that fallback
 * at all; this suite pins the constructor case with its own retyping path.
 */
public class GenericConstructorEmptyListArgSpec extends ShellTest {
    // an empty list literal argument to a generic constructor

    // resolves List[T] against the constructor's own type parameter
    @Test public void test1ResolvesListTAgainstTheConstructorSOwnTypeParameter() {
        var result = run("""

            record Simple[T](value: T, items: List[T])
            def main(args: String[]): Int {
              val s: Simple[Int] = new Simple[Int](1, [])
              return s.value() + s.items().size
            }
            """, "EmptyListCtorSimple.on");
        assertSuccess(1, result);
    }

    // resolves List[T] when the type argument is inferred from the target type
    @Test public void test2ResolvesListTWhenTheTypeArgumentIsInferredFromTheTargetType() {
        var result = run("""

            record Simple[T](value: T, items: List[T])
            def main(args: String[]): Int {
              val s: Simple[Int] = new Simple(1, [])
              return s.value() + s.items().size
            }
            """, "EmptyListCtorInferred.on");
        assertSuccess(1, result);
    }

    // resolves List[G[T]] for another generic record G
    @Test public void test3ResolvesListGTForAnotherGenericRecordG() {
        var result = run("""

            record Box[T](value: T)
            record Wrapper[T](value: T, items: List[Box[T]])
            def main(args: String[]): Int {
              val w: Wrapper[Int] = new Wrapper[Int](1, [])
              return w.value() + w.items().size
            }
            """, "EmptyListCtorNestedGeneric.on");
        assertSuccess(1, result);
    }

    // resolves a self-referential List[Tree[T]] component
    @Test public void test4ResolvesASelfReferentialListTreeTComponent() {
        var result = run("""

            record Tree[T](value: T, children: List[Tree[T]])
            def main(args: String[]): Int {
              val t: Tree[Int] = new Tree[Int](1, [])
              return t.value() + t.children().size
            }
            """, "EmptyListCtorSelfReferential.on");
        assertSuccess(1, result);
    }
    // an empty collection literal whose type parameter appears only inside the collection argument
    // The constructor's substitution-blind exact match (ConstructorFinder /
    // StandardParameterMatcher) special-cases an empty list/map literal to accept
    // ANY parameterization of the same raw collection type
    // (TypeRules.emptyCollectionLiteralAccepts), so it can match List[K]/Map[K, V]
    // against the eagerly-typed List[Object]/Map[Object, Object] even when K is
    // never pinned by another argument. That eager "match" used to short-circuit
    // the retyping fallback above (only triggered when nothing matched at all),
    // so the constructor's own substitution-validity guard then rejected the
    // still-Object-typed argument with a spurious not-found error, even though
    // `new Simple[String](1, [])` / `new Simple[String](1, [:])` are exactly the
    // shape the retyping fallback exists to handle.

    // resolves List[K] when no other argument pins K, with an explicit type argument
    @Test public void test5ResolvesListKWhenNoOtherArgumentPinsKWithAnExplicitTypeArgument() {
        var result = run("""

            record Simple[K](count: Int, entries: List[K])
            def main(args: String[]): Int {
              val s: Simple[String] = new Simple[String](1, [])
              return s.count() + s.entries().size
            }
            """, "EmptyListCtorSoleTypeParamExplicit.on");
        assertSuccess(1, result);
    }

    // resolves List[K] when no other argument pins K, with the type argument inferred
    @Test public void test6ResolvesListKWhenNoOtherArgumentPinsKWithTheTypeArgumentInferred() {
        var result = run("""

            record Simple[K](count: Int, entries: List[K])
            def main(args: String[]): Int {
              val s: Simple[String] = new Simple(1, [])
              return s.count() + s.entries().size
            }
            """, "EmptyListCtorSoleTypeParamInferred.on");
        assertSuccess(1, result);
    }

    // resolves Map[K, V] when no other argument pins K/V, with an explicit type argument
    @Test public void test7ResolvesMapKVWhenNoOtherArgumentPinsKVWithAnExplicitTypeArgument() {
        var result = run("""

            record Simple[K, V](count: Int, entries: Map[K, V])
            def main(args: String[]): Int {
              val s: Simple[String, Int] = new Simple[String, Int](1, [:])
              return s.count() + s.entries().size
            }
            """, "EmptyMapCtorSoleTypeParamExplicit.on");
        assertSuccess(1, result);
    }

    // resolves Map[K, V] when no other argument pins K/V, with the type argument inferred
    @Test public void test8ResolvesMapKVWhenNoOtherArgumentPinsKVWithTheTypeArgumentInferred() {
        var result = run("""

            record Simple[K, V](count: Int, entries: Map[K, V])
            def main(args: String[]): Int {
              val s: Simple[String, Int] = new Simple(1, [:])
              return s.count() + s.entries().size
            }
            """, "EmptyMapCtorSoleTypeParamInferred.on");
        assertSuccess(1, result);
    }

    // still reports a genuine constructor-not-found error for this shape
    @Test public void test9StillReportsAGenuineConstructorNotFoundErrorForThisShape() {
        var result = run("""

            record Simple[K](count: Int, entries: List[K])
            def main(args: String[]): Int {
              val s: Simple[String] = new Simple[String](1, [], "extra")
              return s.count()
            }
            """, "EmptyListCtorSoleTypeParamGenuineNotFound.on");
        assertFailure(-1, result);
    }
    // existing constructor resolution is preserved

    // still resolves a non-empty list argument
    @Test public void test10StillResolvesANonEmptyListArgument() {
        var result = run("""

            record Simple[T](value: T, items: List[T])
            def main(args: String[]): Int {
              val s: Simple[Int] = new Simple[Int](1, [7, 8])
              return s.value() + s.items().size
            }
            """, "NonEmptyListCtorPreserved.on");
        assertSuccess(3, result);
    }

    // still reports a genuine constructor-not-found error
    @Test public void test11StillReportsAGenuineConstructorNotFoundError() {
        var result = run("""

            record Simple[T](value: T, items: List[T])
            def main(args: String[]): Int {
              val s: Simple[Int] = new Simple[Int](1, [], "extra")
              return s.value()
            }
            """, "GenuineNotFoundPreserved.on");
        assertFailure(-1, result);
    }
}
