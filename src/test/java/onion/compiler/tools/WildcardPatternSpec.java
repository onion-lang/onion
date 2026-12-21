package onion.compiler.tools;

import org.junit.Test;

public class WildcardPatternSpec extends ShellTest {
    // Wildcard pattern matching

    // matches any value with wildcard pattern
    @Test public void test1MatchesAnyValueWithWildcardPattern() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x = 42;
                return select x {
                  case 1: "one"
                  case 2: "two"
                  case _: "other"
                };
              }
            }
            """, "None");
        assertSuccess("other", result);
    }

    // wildcard matches when no other pattern matches
    @Test public void test2WildcardMatchesWhenNoOtherPatternMatches() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s = "hello";
                return select s {
                  case "foo": "matched foo"
                  case "bar": "matched bar"
                  case _: "default"
                };
              }
            }
            """, "None");
        assertSuccess("default", result);
    }

    // wildcard as only pattern acts like else
    @Test public void test3WildcardAsOnlyPatternActsLikeElse() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x = 100;
                return select x {
                  case _: "always matches"
                };
              }
            }
            """, "None");
        assertSuccess("always matches", result);
    }

    // wildcard works with sealed interfaces
    @Test public void test4WildcardWorksWithSealedInterfaces() {
        var result = run("""

            sealed interface Result {}
            record Success(value: String) conforms Result;
            record Error(message: String) conforms Result;
            class Test {
            public:
              static def main(args: String[]): String {
                val r: Result = new Error("oops");
                return select r {
                  case s is Success: s.value()
                  case _: "not success"
                };
              }
            }
            """, "None");
        assertSuccess("not success", result);
    }

    // wildcard can be combined with other patterns using comma
    @Test public void test5WildcardCanBeCombinedWithOtherPatternsUsingComma() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x = 5;
                return select x {
                  case 1, 2, 3: "small"
                  case 4, _: "four or more"
                };
              }
            }
            """, "None");
        assertSuccess("four or more", result);
    }
}
