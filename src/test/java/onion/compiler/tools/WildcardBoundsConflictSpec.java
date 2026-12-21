package onion.compiler.tools;

import org.junit.Test;

/**
 * A generic method applies only if some `U` satisfies all its limits (#2431): a call whose
 * `? super U` and `? extends U` arguments leave no `U` that fits both does not select it, so
 * another overload is chosen or the call is E0005, as in Java. `Collections::copy(x: List[T], o: List[Object])` inside `G[T]` used to
 * compile, then throw a ClassCastException when `x[0]` was read back (#2431).
 */
public class WildcardBoundsConflictSpec extends ShellTest {
    // Collections::copy over a type-variable list

    // rejects a List[Object] source for a List[T] destination (the issue's repro)
    @Test public void test1RejectsAListObjectSourceForAListTDestinationTheIssueSRepro() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def f(o: List[Object], x: List[T]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertEquals(java.util.List.of("E0005"), errorCodes(src, "test.on", 10));
    }

    // still accepts a source that is a T
    @Test public void test2StillAcceptsASourceThatIsAT() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def f(o: List[T], x: List[T]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertTrue(errorCodes(src, "test.on", 10).isEmpty());
    }

    // still accepts a List[Object] destination for a List[T] source
    @Test public void test3StillAcceptsAListObjectDestinationForAListTSource() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def f(o: List[T], x: List[Object]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertTrue(errorCodes(src, "test.on", 10).isEmpty());
    }

    // rejects a List[Object] source for a List[T?] destination
    @Test public void test4RejectsAListObjectSourceForAListTDestination() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def c(o: List[Object], x: List[T?]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertEquals(java.util.List.of("E0005"), errorCodes(src, "test.on", 10));
    }

    // still accepts a List[T] or List[T?] source for a List[T?] destination
    @Test public void test5StillAcceptsAListTOrListTSourceForAListTDestination() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def a(o: List[T], x: List[T?]): void { Collections::copy(x, o) }
              def b(o: List[T?], x: List[T?]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertTrue(errorCodes(src, "test.on", 10).isEmpty());
    }

    // rejects a List[ArrayList[Object]] source for a List[List[T]] destination (nested)
    @Test public void test6RejectsAListArrayListObjectSourceForAListListTDestinationNested() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def f(o: List[ArrayList[Object]], x: List[List[T]]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertEquals(java.util.List.of("E0005"), errorCodes(src, "test.on", 10));
    }

    // falls back to another overload when the generic one has no U (third block, repro 2)
    @Test public void test7FallsBackToAnotherOverloadWhenTheGenericOneHasNoUThirdBlockRepro2() {
        var result = run("""
            import { java.util.* }
            class H {
            public:
              static def mv[U](dst: List[? super U], src: List[? extends U]): String = "generic"
              static def mv(dst: Object, src: Object): String = "obj"
            }
            class G[T] {
            public:
              def b(x: List[T], o: List[Object]): String = H::mv(x, o)
            }
            class Test {
            public:
              static def main(args: String[]): String = new G[String]().b(new ArrayList[String](), new ArrayList[Object]())
            }
            """, "None");
        assertSuccess("obj", result);
    }

    // reads a wildcard limit as its bound: max over a List[String?] with a lambda (third block, repro 1)
    @Test public void test8ReadsAWildcardLimitAsItsBoundMaxOverAListStringWithALambdaThirdBlockRepro1() {
        var result = run("""
            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val xs: List[String?] = ["b", "a", null]
                val m: String? = Collections::max(xs, (a, b) -> (a ?: "").compareTo(b ?: ""))
                return m ?: "none"
              }
            }
            """, "None");
        assertSuccess("b", result);
    }

    // still accepts a List[List[T]] source for a List[List[T]] destination (nested)
    @Test public void test9StillAcceptsAListListTSourceForAListListTDestinationNested() {
        var src = """
            import { java.util.* }
            class G[T] {
            public:
              def f(o: List[List[T]], x: List[List[T]]): void { Collections::copy(x, o) }
            }
            """;
        org.junit.Assert.assertTrue(errorCodes(src, "test.on", 10).isEmpty());
    }
}
