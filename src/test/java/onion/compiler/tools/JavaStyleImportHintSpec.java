package onion.compiler.tools;

import org.junit.Test;

/**
 * Onion's `import` decl always wraps its targets in braces (`import { java.util.List }`),
 * unlike the Java/C#-style `import java.util.List;` form. `import` is a real keyword, so
 * the parser consumes it and then trips on the identifier that follows, expecting `{` --
 * the generic "block expected" fallback fires instead of anything mentioning braced imports.
 */
public class JavaStyleImportHintSpec extends ShellTest {
    // Java-style import statement

    // hints at the braced form for `import java.util.List;`
    @Test public void test1HintsAtTheBracedFormForImportJavaUtilList() {
        var msgs = messages("""

            import java.util.List;

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning the braced form, got: " + msgs, msgs.contains("import { java.util.List }"));
    }

    // hints for a wildcard import with no trailing semicolon
    @Test public void test2HintsForAWildcardImportWithNoTrailingSemicolon() {
        var msgs = messages("""

            import java.util.*

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning the braced form, got: " + msgs, msgs.contains("import { java.util.List }"));
    }

    // does not fire for the correct braced import
    @Test public void test3DoesNotFireForTheCorrectBracedImport() {
        var msgs = messages("""

            import {
              java.util.List
            }

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for a correctly braced import, got: " + msgs, msgs.isEmpty());
    }
}
