package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style try-with-resources declaration, `try (Res r = new Res()) { ... }`,
 * that puts the type before the name instead of using `val`/`var`. Onion's
 * resource clause is `"(" resource_list() ")"` where each resource starts with
 * `val`/`var`, and that whole clause is only attempted with a 2-token lookahead
 * (`"(" ("val"|"var")`) -- when the second token is a type name instead, the
 * lookahead fails, the optional resource clause is skipped entirely, and the
 * parser trips on the `(` itself, expecting the `{` of a resourceless `try`
 * block. The expected-token dump never mentions `val`/`var`.
 */
public class JavaStyleTryResourceHintSpec extends ShellTest {
    // Java-style try-with-resources declaration

    // hints at `val`/`var` for `try (Res r = ...) { ... }`
    @Test public void test1HintsAtValVarForTryResR() {
        var msgs = messages("""

            class Res {
            public:
              def this { }
              def close: void { }
            }
            class Main {
            public:
              static def main(args: String[]): void {
                try (Res r = new Res()) {
                  IO::println("using")
                }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `val r: Res`, got: " + msgs, msgs.contains("val r: Res"));
    }

    // does not fire for the correct `try (val r = ...) { ... }` form
    @Test public void test2DoesNotFireForTheCorrectTryValRForm() {
        var msgs = messages("""

            import { java.lang.AutoCloseable }
            class Res conforms AutoCloseable {
            public:
              def this { }
              def close: void { }
            }
            class Main {
            public:
              static def main(args: String[]): void {
                try (val r = new Res()) {
                  IO::println("using")
                }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `try (val r = ...)` form, got: " + msgs, msgs.isEmpty());
    }
}
