package onion.compiler.tools;

import org.junit.Test;

public class StringInterpolationSpec extends ShellTest {
    // string interpolation

    // should interpolate simple expressions
    @Test public void test1ShouldInterpolateSimpleExpressions() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String = "The sum of #{5} and #{10} is #{5 + 10}"
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("The sum of 5 and 10 is 15", result);
    }

    // should interpolate variables in methods
    @Test public void test2ShouldInterpolateVariablesInMethods() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 5
                val y: Int = 10
                return "The sum of #{x} and #{y} is #{x + y}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("The sum of 5 and 10 is 15", result);
    }

    // should handle empty strings between interpolations
    @Test public void test3ShouldHandleEmptyStringsBetweenInterpolations() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a: Int = 1
                val b: Int = 2
                return "#{a}#{b}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("12", result);
    }

    // should handle string interpolation with no expressions
    @Test public void test4ShouldHandleStringInterpolationWithNoExpressions() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String = "No interpolation here"
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("No interpolation here", result);
    }

    // should handle multiple interpolations
    @Test public void test5ShouldHandleMultipleInterpolations() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a: Int = 1
                val b: Int = 2
                val c: Int = 3
                return "a=#{a}, b=#{b}, c=#{c}, sum=#{a+b+c}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("a=1, b=2, c=3, sum=6", result);
    }

    // renders null as 'null' in interpolation
    @Test public void test6RendersNullAsNullInInterpolation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "value: #{null}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("value: null", result);
    }

    // concatenates null like Java (\"x\" + null == \"xnull\")
    @Test public void test7ConcatenatesNullLikeJavaXNullXnull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "x" + null
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("xnull", result);
    }

    // supports string literals inside interpolation
    @Test public void test8SupportsStringLiteralsInsideInterpolation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["k": "vee"]
                return "value: #{m.get("k")}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("value: vee", result);
    }

    // supports nested braces and strings inside interpolation
    @Test public void test9SupportsNestedBracesAndStringsInsideInterpolation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "outer #{ ["a": 41].get("a") as Integer + 1 } end"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("outer 42 end", result);
    }

    // supports braces nested two levels deep inside interpolation (#1952)
    @Test public void test10SupportsBracesNestedTwoLevelsDeepInsideInterpolation1952() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a: Boolean = true
                val b: Boolean = false
                return "r: #{if a { if b { "both" } else { "only a" } } else { "none" }}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("r: only a", result);
    }

    // leaves bare hash characters alone
    @Test public void test11LeavesBareHashCharactersAlone() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return "issue #124 and #tag"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("issue #124 and #tag", result);
    }
    // #2816: a StringBuilder part matched AbstractStringBuilder's package-private
    // append(AbstractStringBuilder), whose result the next append could not take (VerifyError)

    // interpolates a StringBuilder part (#2816)
    @Test public void test12InterpolatesAStringBuilderPart2816() {
        var result = run("""

            class Test {
            public:
              static def f(s: StringBuilder): String = "[#{s}]"
              static def main(args: String[]): String {
                val sb = new StringBuilder("hi")
                val buf = new StringBuffer("buf")
                return f(sb) + "#{sb}" + " #{buf}|#{sb}#{sb}"
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("[hi]hi buf|hihi", result);
    }
    // #2818: the same package-private overload, reached by an explicit call

    // appends one StringBuilder to another with append (#2818)
    @Test public void test13AppendsOneStringBuilderToAnotherWithAppend2818() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a = new StringBuilder("x")
                val b = new StringBuilder("y")
                a.append(b).append(b)
                return a.toString()
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("xyy", result);
    }
}
