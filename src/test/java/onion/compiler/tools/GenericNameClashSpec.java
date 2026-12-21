package onion.compiler.tools;

import org.junit.Test;

/** `n(Object)` beside `n(String)` in a `G[String]` is javac's name clash, not a silent wrong dispatch (#2681). */
public class GenericNameClashSpec extends ShellTest {
    // a method with the erasure of an inherited generic method

    // is rejected when a sibling is the real override
    @Test public void test1IsRejectedWhenASiblingIsTheRealOverride() {
        var r = run("""
            interface G[T] { def n(x: T): Int }
            class C conforms G[String] {
            public:
              def this {}
              def n(x: Object): Int = 1
              def n(x: String): Int = 2
            }
            def main(args: String[]): Int { val g: G[String] = new C; return g.n("a") }\
            """, "None");
        assertFailure(-1, r);
    }

    // is fine on its own: it is then the override
    @Test public void test2IsFineOnItsOwnItIsThenTheOverride() {
        var r = run("""
            interface G[T] { def n(x: T): Int }
            class C conforms G[Object] {
            public:
              def this {}
              def n(x: Object): Int = 1
              def n(x: String): Int = 2
            }
            def main(args: String[]): Int { val g: G[Object] = new C; return g.n("a") }\
            """, "None");
        assertSuccess(1, r);
    }
}
