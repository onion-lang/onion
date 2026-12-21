package onion.compiler.tools;

import org.junit.Test;

/**
 * A JS/TS-style `const x = 1` variable declaration. `const` is a reserved
 * keyword token (`K_CONST`) that no production ever references, so it can
 * only reach the parser as this mistake. It trips the parser immediately --
 * at statement position `const` fits no production -- with an expected-token
 * dump that never mentions `val`/`var`.
 */
public class JsStyleConstHintSpec extends ShellTest {
    // JS-style `const` declaration

    // hints at `val`/`var` for a top-level `const x: Int = 5`
    @Test public void test1HintsAtValVarForATopLevelConstXInt5() {
        var msgs = messages("""

            const x: Int = 5
            IO::println(x)
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `val name: Type = value`, got: " + msgs, msgs.contains("val name: Type = value"));
    }

    // hints at `val`/`var` for a `const` declaration inside a method body
    @Test public void test2HintsAtValVarForAConstDeclarationInsideAMethodBody() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                const x: Int = 5
                IO::println(x)
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `val name: Type = value`, got: " + msgs, msgs.contains("val name: Type = value"));
    }

    // does not fire for the correct `val` form
    @Test public void test3DoesNotFireForTheCorrectValForm() {
        var msgs = messages("""

            val x: Int = 5
            IO::println(x)
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `val` form, got: " + msgs, msgs.isEmpty());
    }
}
