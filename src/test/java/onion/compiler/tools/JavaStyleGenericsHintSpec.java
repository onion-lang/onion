package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java/C++-style generic type with angle brackets, `List<String>`, in a type-annotation
 * position (a `val`/`var` declaration, a parameter type, ...). Onion's generics use square
 * brackets (`List[String]`) -- `<` and `>` are only comparison operators, never valid in a
 * type -- so the parser accepts the bare type name and then trips on the `<`, expecting the
 * declaration to end (`=`, `;`, newline, ...), never mentioning `[`.
 */
public class JavaStyleGenericsHintSpec extends ShellTest {
    // Java-style generic angle brackets

    // hints at `[...]` for a `var` declaration's type
    @Test public void test1HintsAtForAVarDeclarationSType() {
        var msgs = messages("""

            class Main {
              static def main(args: String[]): void {
                var xs: List<String> = null
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `List[String]`, got: " + msgs, msgs.contains("List[String]"));
    }

    // hints at `[...]` for a `val` declaration's type
    @Test public void test2HintsAtForAValDeclarationSType() {
        var msgs = messages("""

            class Main {
              static def main(args: String[]): void {
                val b: Box<String> = null
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `Box[String]`, got: " + msgs, msgs.contains("Box[String]"));
    }

    // hints at `[...]` for a parameter's type
    @Test public void test3HintsAtForAParameterSType() {
        var msgs = messages("""

            class Main {
              static def foo(x: List<String>): void { }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `List[String]`, got: " + msgs, msgs.contains("List[String]"));
    }

    // does not fire for the correct `List[String]` form
    @Test public void test4DoesNotFireForTheCorrectListStringForm() {
        var msgs = messages("""

            class Main {
              static def main(args: String[]): void {
                var xs: List[String] = null
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `List[String]` form, got: " + msgs, msgs.isEmpty());
    }
}
