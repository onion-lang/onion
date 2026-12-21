package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java/C#-style import alias written before the target, `Foo = java.lang.Long`,
 * instead of Onion's `java.lang.Long as Foo`. Import entries parse as a bare
 * qualified name with an optional trailing `as alias`, so the parser reads the
 * leading identifier as the start of that qualified name and trips on the `=`,
 * expecting `.` to continue it -- never mentioning `as`.
 */
public class JavaStyleImportAliasHintSpec extends ShellTest {
    // Java-style import alias

    // hints at `as` for `Foo = java.lang.Long;` inside an import block
    @Test public void test1HintsAtAsForFooJavaLangLongInsideAnImportBlock() {
        var msgs = messages("""

            import {
              Foo = java.lang.Long;
            }

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `java.lang.Long as Foo`, got: " + msgs, msgs.contains("java.lang.Long as Foo"));
    }

    // hints at `as` with no trailing semicolon
    @Test public void test2HintsAtAsWithNoTrailingSemicolon() {
        var msgs = messages("""

            import {
              JLong = java.lang.Long
            }

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `java.lang.Long as JLong`, got: " + msgs, msgs.contains("java.lang.Long as JLong"));
    }

    // does not fire for the correct `as` alias form
    @Test public void test3DoesNotFireForTheCorrectAsAliasForm() {
        var msgs = messages("""

            import {
              java.lang.Long as JLong;
            }

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `as` alias form, got: " + msgs, msgs.isEmpty());
    }

    // does not fire for an ordinary assignment statement
    @Test public void test4DoesNotFireForAnOrdinaryAssignmentStatement() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                var x: Int = 0
                x = 5
                return x
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for an ordinary assignment statement, got: " + msgs, msgs.isEmpty());
    }

    // does not fire for an unrelated `module foo = bar` mistake
    @Test public void test5DoesNotFireForAnUnrelatedModuleFooBarMistake() {
        // A malformed `module` declaration's expected-token set also lists `.` (among
        // `;`, a newline, ...), since `module` parses a dotted qualified name too -- but
        // as one option among several, never as the sole expected token the way an
        // import entry's does. This guards against matching on that broader set.
        var msgs = messages("""

            module foo = bar
            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("expected no import-alias hint for an unrelated `module` mistake, got: " + msgs, msgs.contains(" as "));
    }
}
