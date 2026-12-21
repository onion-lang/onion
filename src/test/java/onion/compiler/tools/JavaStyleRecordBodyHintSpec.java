package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style record body, `record Point { int x; int y; }`, that puts the
 * components inside a brace body instead of Onion's parenthesized component
 * list. The parser accepts `record Name` and then requires either `[` (type
 * parameters) or `(` (the component list) -- it trips on the `{` with an
 * expected-token dump that never mentions the parenthesized form.
 */
public class JavaStyleRecordBodyHintSpec extends ShellTest {
    // Java-style record body

    // hints at the parenthesized component list for `record Point { ... }`
    @Test public void test1HintsAtTheParenthesizedComponentListForRecordPoint() {
        var msgs = messages("""

            record Point {
              int x
              int y
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `record Point(`, got: " + msgs, msgs.contains("record Point("));
    }

    // hints for a generic record, `record Box[T] { ... }`
    @Test public void test2HintsForAGenericRecordRecordBoxT() {
        var msgs = messages("""

            record Box[T] {
              T value
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `record Box(`, got: " + msgs, msgs.contains("record Box("));
    }

    // does not fire for the correct `record Point(x: Int, y: Int)` form
    @Test public void test3DoesNotFireForTheCorrectRecordPointXIntYIntForm() {
        var msgs = messages("""

            record Point(x: Int, y: Int)
            class Main {
            public:
              static def main(args: String[]): void {
                val p: Point = new Point(1, 2)
                IO::println(p.x())
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `record Point(x: Int, y: Int)` form, got: " + msgs, msgs.isEmpty());
    }

    // does not fire for a record with a correct parenthesized list followed by a method body
    @Test public void test4DoesNotFireForARecordWithACorrectParenthesizedListFollowedByAMethodBody() {
        var msgs = messages("""

            record Point(x: Int, y: Int) {
            public:
              def sum: Int = x + y
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for a record with a correct trailing body, got: " + msgs, msgs.isEmpty());
    }
}
