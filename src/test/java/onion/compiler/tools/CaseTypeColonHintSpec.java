package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java/Scala-style type-pattern case, `case s: String:`. Onion's `select` uses `is`
 * for a type test (`case s is String:`); a colon after the binding name is never valid
 * there, so the parser consumes `s` as an ordinary value pattern and trips several
 * characters later, on the *second* colon that introduces the branch body -- never
 * mentioning `is`.
 */
public class CaseTypeColonHintSpec extends ShellTest {
    // Java/Scala-style type-pattern case

    // hints at `is` for `case s: String:`
    @Test public void test1HintsAtIsForCaseSString() {
        var msgs = messages("""

            class Sample {
            public:
              def describe(x: Object): String = {
                select x {
                case s: String:
                  return s
                else:
                  return "other"
                }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `is`, got: " + msgs, msgs.contains("is"));
        org.junit.Assert.assertTrue("expected the hint's example, got: " + msgs, msgs.contains("case s is String"));
    }

    // does not fire for the correct `case s is String:` form
    @Test public void test2DoesNotFireForTheCorrectCaseSIsStringForm() {
        var msgs = messages("""

            class Sample {
            public:
              def describe(x: Object): String = {
                select x {
                case s is String:
                  return s
                else:
                  return "other"
                }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `case s is String:` form, got: " + msgs, msgs.isEmpty());
    }
}
