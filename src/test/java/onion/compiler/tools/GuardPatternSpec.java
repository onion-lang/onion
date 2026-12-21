package onion.compiler.tools;

import org.junit.Test;

public class GuardPatternSpec extends ShellTest {
    // Guard pattern matching

    // works with destructuring pattern and guard
    @Test public void test1WorksWithDestructuringPatternAndGuard() {
        var result = run("""

            record Box(value: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val b = new Box(10);
                return select b {
                  case Box(v) when v > 5: "big: " + v
                  case Box(v): "small: " + v
                };
              }
            }
            """, "None");
        assertSuccess("big: 10", result);
    }

    // small box falls to second case
    @Test public void test2SmallBoxFallsToSecondCase() {
        var result = run("""

            record Box(value: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val b = new Box(3);
                return select b {
                  case Box(v) when v > 5: "big: " + v
                  case Box(v): "small: " + v
                };
              }
            }
            """, "None");
        assertSuccess("small: 3", result);
    }

    // guard with type pattern on sealed interface
    @Test public void test3GuardWithTypePatternOnSealedInterface() {
        var result = run("""

            sealed interface Number {}
            record Positive(value: Int) conforms Number;
            record Negative(value: Int) conforms Number;
            record Zero() conforms Number;
            class Test {
            public:
              static def main(args: String[]): String {
                val n: Number = new Positive(5);
                return select n {
                  case p is Positive when p.value() > 10: "big positive"
                  case p is Positive: "positive"
                  case n is Negative: "negative"
                  case z is Zero: "zero"
                };
              }
            }
            """, "None");
        assertSuccess("positive", result);
    }

    // guard matches first matching case
    @Test public void test4GuardMatchesFirstMatchingCase() {
        var result = run("""

            sealed interface Number {}
            record Positive(value: Int) conforms Number;
            record Negative(value: Int) conforms Number;
            record Zero() conforms Number;
            class Test {
            public:
              static def main(args: String[]): String {
                val n: Number = new Positive(15);
                return select n {
                  case p is Positive when p.value() > 10: "big positive"
                  case p is Positive: "positive"
                  case n is Negative: "negative"
                  case z is Zero: "zero"
                };
              }
            }
            """, "None");
        assertSuccess("big positive", result);
    }

    // guard with simple expression pattern
    @Test public void test5GuardWithSimpleExpressionPattern() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = "hello";
                return select s {
                  case _ when s.length() > 3: "long"
                  case _: "short"
                };
              }
            }
            """, "None");
        assertSuccess("long", result);
    }

    // guard can reference outer variables
    @Test public void test6GuardCanReferenceOuterVariables() {
        var result = run("""

            record Box(value: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val threshold = 5;
                val b = new Box(3);
                return select b {
                  case Box(v) when v > threshold: "above"
                  case _: "below"
                };
              }
            }
            """, "None");
        assertSuccess("below", result);
    }
}
