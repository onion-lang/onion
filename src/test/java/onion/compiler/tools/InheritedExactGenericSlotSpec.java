package onion.compiler.tools;

import org.junit.Test;

/** An inherited `n(x: JInteger)` implements a generic interface's `n(x: T)` at `G[JInteger]` (#3216). */
public class InheritedExactGenericSlotSpec extends ShellTest {
    // a generic interface slot with no own method

    // is run by the inherited exact method
    @Test public void test1IsRunByTheInheritedExactMethod() {
        var r = run("""
            interface G[T] { def n(x: T): JInteger }
            class Base { public: def this {} def n(x: JInteger): JInteger = 2 }
            class D extends Base conforms G[JInteger] { public: def this {} }
            def main(args: String[]): Int {
              val g: G[JInteger] = new D
              return g.n(4)
            }\
            """, "None");
        assertSuccess(2, r);
    }
}
