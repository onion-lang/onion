package onion.compiler.tools;

import org.junit.Test;

public class WrapperClassesSpec extends ShellTest {
    // JInteger

    // parses a string into an Int
    @Test public void test1ParsesAStringIntoAnInt() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val i: Int = JInteger::parseInt("42");
                return "" + i;
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // exposes MAX_VALUE and MIN_VALUE
    @Test public void test2ExposesMAXVALUEAndMINVALUE() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val max: Int = JInteger::MAX_VALUE;
                val min: Int = JInteger::MIN_VALUE;
                return max + "," + min;
              }
            }
            """, "None");
        assertSuccess("2147483647,-2147483648", result);
    }
    // JLong

    // parses a string into a Long
    @Test public void test3ParsesAStringIntoALong() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val l: Long = JLong::parseLong("1234567890");
                return "" + l;
              }
            }
            """, "None");
        assertSuccess("1234567890", result);
    }

    // converts a Long to a String
    @Test public void test4ConvertsALongToAString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s: String = JLong::toString(1234567890L);
                return s;
              }
            }
            """, "None");
        assertSuccess("1234567890", result);
    }
    // JDouble

    // parses a string into a Double
    @Test public void test5ParsesAStringIntoADouble() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val d: Double = JDouble::parseDouble("3.14");
                return "" + d;
              }
            }
            """, "None");
        assertSuccess("3.14", result);
    }

    // converts a Double to a String
    @Test public void test6ConvertsADoubleToAString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s: String = JDouble::toString(3.14);
                return s;
              }
            }
            """, "None");
        assertSuccess("3.14", result);
    }
    // JBoolean

    // parses a string into a Boolean
    @Test public void test7ParsesAStringIntoABoolean() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val b: Boolean = JBoolean::parseBoolean("true");
                return "" + b;
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // converts a Boolean to a String
    @Test public void test8ConvertsABooleanToAString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s: String = JBoolean::toString(true);
                return s;
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
}
