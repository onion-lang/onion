package onion.compiler.tools;

import org.junit.Test;

/** `n(x: Int?)` overrides an inherited `n(x: JInteger)`; both are a nullable Integer (#3179). */
public class NullableIntOverridesJIntegerSpec extends ShellTest {
    // an Int? parameter over a JInteger parameter

    // overrides, and a call through the base runs the override
    @Test public void test1OverridesAndACallThroughTheBaseRunsTheOverride() {
        var r = run("""
            class A { public: def this {} def n(x: JInteger): String = "A" }
            class C extends A { public: def this {} def n(x: Int?): String = "CC" }
            def main(args: String[]): Int {
              val a: A = new C
              return a.n(4).length()
            }\
            """, "None");
        assertSuccess(2, r);
    }
}
