package onion.compiler.tools;

import org.junit.Test;

public class AssertSpec extends ShellTest {
    // Assert module
    // equals

    // passes for equal strings
    @Test public void test1PassesForEqualStrings() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                Assert::equals("hello", "hello");
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // passes for equal integers
    @Test public void test2PassesForEqualIntegers() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                Assert::equals(42, 42);
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // names both types when unequal values print the same (#3634)
    @Test public void test3NamesBothTypesWhenUnequalValuesPrintTheSame3634() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val total: Long = 6L
                try { Assert::equals(6, total) } catch e: AssertionError { return e.getMessage() }
                return "no error"
              }
            }
            """, "None");
        assertSuccess("Expected <6> (Integer) but was <6> (Long)", result);
    }

    // keeps the plain message when the values print differently (#3634)
    @Test public void test4KeepsThePlainMessageWhenTheValuesPrintDifferently3634() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                try { Assert::equals(3, 2) } catch e: AssertionError { return e.getMessage() }
                return "no error"
              }
            }
            """, "None");
        assertSuccess("Expected <3> but was <2>", result);
    }

    // throws for unequal values
    @Test public void test5ThrowsForUnequalValues() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::equals("a", "b");
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }

    // passes for both null
    @Test public void test6PassesForBothNull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val a: String = null;
                val b: String = null;
                Assert::equals(a, b);
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }
    // notEquals

    // passes for different values
    @Test public void test7PassesForDifferentValues() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                Assert::notEquals("a", "b");
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // throws for equal values
    @Test public void test8ThrowsForEqualValues() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::notEquals("same", "same");
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }
    // notNull

    // passes for non-null value
    @Test public void test9PassesForNonNullValue() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                Assert::notNull("value");
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // throws for null value
    @Test public void test10ThrowsForNullValue() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  val x: String = null;
                  Assert::notNull(x);
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }
    // isNull

    // passes for null value
    @Test public void test11PassesForNullValue() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x: String = null;
                Assert::isNull(x);
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // throws for non-null value
    @Test public void test12ThrowsForNonNullValue() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::isNull("not null");
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }
    // isTrue

    // passes for true condition
    @Test public void test13PassesForTrueCondition() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                Assert::isTrue(1 < 2);
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // throws for false condition
    @Test public void test14ThrowsForFalseCondition() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::isTrue(1 > 2);
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }
    // isFalse

    // passes for false condition
    @Test public void test15PassesForFalseCondition() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                Assert::isFalse(1 > 2);
                return "passed";
              }
            }
            """, "None");
        assertSuccess("passed", result);
    }

    // throws for true condition
    @Test public void test16ThrowsForTrueCondition() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::isFalse(1 < 2);
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }
    // fail

    // always throws
    @Test public void test17AlwaysThrows() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::fail("intentional failure");
                  return "no error";
                } catch e: AssertionError {
                  return "caught";
                }
              }
            }
            """, "None");
        assertSuccess("caught", result);
    }
    // custom messages

    // uses custom message in equals
    @Test public void test18UsesCustomMessageInEquals() {
        var result = run("""

            import { java.lang.AssertionError; }
            class Test {
            public:
              static def main(args: String[]): String {
                try {
                  Assert::equals("a", "b", "custom message");
                  return "no error";
                } catch e: AssertionError {
                  return e.getMessage();
                }
              }
            }
            """, "None");
        assertSuccess("custom message", result);
    }
}
