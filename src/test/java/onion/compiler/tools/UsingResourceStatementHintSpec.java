package onion.compiler.tools;

import org.junit.Test;

/**
 * A C#/Python-style `using` resource statement, `using r = new Res() { ... }`.
 * Onion has no `using` keyword, so it parses as a bare identifier-reference
 * statement followed by a stray `r`, and the raw expected-token dump never
 * mentions `try`. The diagnostic now recognizes a leading `using name = expr`
 * line and points at the correct `try (val name = expr) { ... }` form.
 */
public class UsingResourceStatementHintSpec extends ShellTest {
    // C#/Python-style `using` resource statement

    // hints at `try (val ...)` for `using r = new Res() { ... }`
    @Test public void test1HintsAtTryValForUsingRNewRes() {
        var msgs = messages("""

            class Res {
            public:
              def this { }
              def close: void { }
            }
            class Main {
            public:
              static def main(args: String[]): void {
                using r = new Res() {
                  IO::println("using")
                }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `try (val r = new Res())`, got: " + msgs, msgs.contains("try (val r = new Res())"));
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
