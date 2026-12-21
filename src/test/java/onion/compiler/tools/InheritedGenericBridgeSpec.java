package onion.compiler.tools;

import org.junit.Test;

/** An inherited generic `n(x: T)` from `B[JInteger]` implements an interface's
 *  `n(x: JInteger)` (#3182). */
public class InheritedGenericBridgeSpec extends ShellTest {
    // an interface slot filled by an inherited generic method

    // runs the inherited method instead of throwing AbstractMethodError
    @Test public void test1RunsTheInheritedMethodInsteadOfThrowingAbstractMethodError() {
        var r = run("""
            class B[T] { public: def this {} def n(x: T): String = "gen " + x }
            interface I { def n(x: JInteger): String }
            class C extends B[JInteger] conforms I {
            public:
              def this {}
            }
            def main(args: String[]): Int {
              val i: I = new C
              return i.n(4).length()
            }\
            """, "None");
        assertSuccess(5, r);
    }
}
