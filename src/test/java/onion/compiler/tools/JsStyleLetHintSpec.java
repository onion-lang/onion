package onion.compiler.tools;

import org.junit.Test;

/**
 * A JS/TS/Swift/Rust/Kotlin-style `let x = 1` variable declaration. `let`
 * is not a keyword at all in Onion -- it lexes as a plain identifier -- so
 * `let x = 1` is read as a bare identifier-reference statement (`let`)
 * immediately followed by another identifier (`x`), and the parser trips on
 * the name one token past the actual mistake.
 */
public class JsStyleLetHintSpec extends ShellTest {
    // JS-style `let` declaration

    // hints at `val`/`var` for a top-level `let x: Int = 5`
    @Test public void test1HintsAtValVarForATopLevelLetXInt5() {
        var msgs = messages("""

            let x: Int = 5
            IO::println(x)
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `val name: Type = value`, got: " + msgs, msgs.contains("val name: Type = value"));
    }

    // hints at `val`/`var` for a `let` declaration inside a method body
    @Test public void test2HintsAtValVarForALetDeclarationInsideAMethodBody() {
        var msgs = messages("""

            class Test {
            public:
              static def main(args: String[]): Int {
                let x: Int = 5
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

    // does not fire for a call to a function literally named `let`
    @Test public void test4DoesNotFireForACallToAFunctionLiterallyNamedLet() {
        var msgs = messages("""

            def let(x: Int): Int = x
            IO::println(let(5))
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for a call to a function named `let`, got: " + msgs, msgs.isEmpty());
    }
}
