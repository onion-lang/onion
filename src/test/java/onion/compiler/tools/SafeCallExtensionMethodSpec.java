package onion.compiler.tools;

import org.junit.Test;

public class SafeCallExtensionMethodSpec extends ShellTest {
    // Safe call (?.) on extension methods

    // calls extension method on nullable String and returns result when non-null
    @Test public void test1CallsExtensionMethodOnNullableStringAndReturnsResultWhenNonNull() {
        var result = run("""

            extension String {
              def shout(): String = this.toUpperCase() + "!"
            }

            class Main {
            public:
              static def getStr(flag: Boolean): String? {
                if flag { return "hello" }
                return null
              }

              static def main(args: String[]): String {
                val opt: String? = getStr(true)
                return "" + opt?.shout()
              }
            }
            """, "None");
        assertSuccess("HELLO!", result);
    }

    // calls extension method on nullable String and returns null when null
    @Test public void test2CallsExtensionMethodOnNullableStringAndReturnsNullWhenNull() {
        var result = run("""

            extension String {
              def shout(): String = this.toUpperCase() + "!"
            }

            class Main {
            public:
              static def getStr(flag: Boolean): String? {
                if flag { return "hello" }
                return null
              }

              static def main(args: String[]): String {
                val opt: String? = getStr(false)
                return "" + opt?.shout()
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls extension method on nullable Int and returns result when non-null
    @Test public void test3CallsExtensionMethodOnNullableIntAndReturnsResultWhenNonNull() {
        var result = run("""

            extension Int {
              def double(): Int = this * 2
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Int? {
                if flag { return 21 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Int? = getOpt(true)
                return "" + opt?.double()
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // calls extension method on nullable Int and returns null when null
    @Test public void test4CallsExtensionMethodOnNullableIntAndReturnsNullWhenNull() {
        var result = run("""

            extension Int {
              def double(): Int = this * 2
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Int? {
                if flag { return 21 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Int? = getOpt(false)
                return "" + opt?.double()
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable String and returns result when non-null
    @Test public void test5CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableStringAndReturnsR() {
        var result = run("""

            extension String {
              def shout: String = this.toUpperCase() + "!"
            }

            class Main {
            public:
              static def getStr(flag: Boolean): String? {
                if flag { return "hello" }
                return null
              }

              static def main(args: String[]): String {
                val opt: String? = getStr(true)
                return "" + opt?.shout
              }
            }
            """, "None");
        assertSuccess("HELLO!", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable String and returns null when null
    @Test public void test6CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableStringAndReturnsN() {
        var result = run("""

            extension String {
              def shout: String = this.toUpperCase() + "!"
            }

            class Main {
            public:
              static def getStr(flag: Boolean): String? {
                if flag { return "hello" }
                return null
              }

              static def main(args: String[]): String {
                val opt: String? = getStr(false)
                return "" + opt?.shout
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Int and returns result when non-null
    @Test public void test7CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableIntAndReturnsResu() {
        var result = run("""

            extension Int {
              def tripled: Int = this * 3
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Int? {
                if flag { return 7 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Int? = getOpt(true)
                return "" + opt?.tripled
              }
            }
            """, "None");
        assertSuccess("21", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Int and returns null when null
    @Test public void test8CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableIntAndReturnsNull() {
        var result = run("""

            extension Int {
              def tripled: Int = this * 3
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Int? {
                if flag { return 7 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Int? = getOpt(false)
                return "" + opt?.tripled
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Double and returns result when non-null
    @Test public void test9CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableDoubleAndReturnsR() {
        var result = run("""

            extension Double {
              def halved: Double = this / 2.0
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Double? {
                if flag { return 9.0 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Double? = getOpt(true)
                return "" + opt?.halved
              }
            }
            """, "None");
        assertSuccess("4.5", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Double and returns null when null
    @Test public void test10CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableDoubleAndReturnsN() {
        var result = run("""

            extension Double {
              def halved: Double = this / 2.0
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Double? {
                if flag { return 9.0 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Double? = getOpt(false)
                return "" + opt?.halved
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Boolean and returns result when non-null
    @Test public void test11CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableBooleanAndReturns() {
        var result = run("""

            extension Boolean {
              def negated: Boolean = !this
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Boolean? {
                if flag { return true }
                return null
              }

              static def main(args: String[]): String {
                val opt: Boolean? = getOpt(true)
                return "" + opt?.negated
              }
            }
            """, "None");
        assertSuccess("false", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Boolean and returns null when null
    @Test public void test12CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableBooleanAndReturns() {
        var result = run("""

            extension Boolean {
              def negated: Boolean = !this
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Boolean? {
                if flag { return true }
                return null
              }

              static def main(args: String[]): String {
                val opt: Boolean? = getOpt(false)
                return "" + opt?.negated
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Long and returns result when non-null
    @Test public void test13CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableLongAndReturnsRes() {
        var result = run("""

            extension Long {
              def doubled: Long = this * 2L
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Long? {
                if flag { return 21L }
                return null
              }

              static def main(args: String[]): String {
                val opt: Long? = getOpt(true)
                return "" + opt?.doubled
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // calls a zero-arg extension method accessed property-style (no parens) on a nullable Long and returns null when null
    @Test public void test14CallsAZeroArgExtensionMethodAccessedPropertyStyleNoParensOnANullableLongAndReturnsNul() {
        var result = run("""

            extension Long {
              def doubled: Long = this * 2L
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Long? {
                if flag { return 21L }
                return null
              }

              static def main(args: String[]): String {
                val opt: Long? = getOpt(false)
                return "" + opt?.doubled
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // calls a one-arg extension method via safe call (parens) on a nullable Int and returns result when non-null
    @Test public void test15CallsAOneArgExtensionMethodViaSafeCallParensOnANullableIntAndReturnsResultWhenNonNull() {
        var result = run("""

            extension Int {
              def plusN(n: Int): Int = this + n
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Int? {
                if flag { return 10 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Int? = getOpt(true)
                return "" + opt?.plusN(5)
              }
            }
            """, "None");
        assertSuccess("15", result);
    }

    // calls a one-arg extension method via safe call (parens) on a nullable Int and returns null when null
    @Test public void test16CallsAOneArgExtensionMethodViaSafeCallParensOnANullableIntAndReturnsNullWhenNull() {
        var result = run("""

            extension Int {
              def plusN(n: Int): Int = this + n
            }

            class Main {
            public:
              static def getOpt(flag: Boolean): Int? {
                if flag { return 10 }
                return null
              }

              static def main(args: String[]): String {
                val opt: Int? = getOpt(false)
                return "" + opt?.plusN(5)
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // chains a record-accessor safe call into a property-style extension safe-nav on a nullable Int component
    @Test public void test17ChainsARecordAccessorSafeCallIntoAPropertyStyleExtensionSafeNavOnANullableIntComponen() {
        var result = run("""

            record Box(v: Int?)

            extension Int {
              def half: Int? {
                if this % 2 == 0 { return this / 2 }
                return null
              }
            }

            class Main {
            public:
              static def getBox(flag: Boolean): Box? {
                if flag { return new Box(8) }
                return null
              }

              static def main(args: String[]): String {
                val present: Box? = getBox(true)
                val absent: Box? = getBox(false)
                return "" + present?.v()?.half + "," + absent?.v()?.half
              }
            }
            """, "None");
        assertSuccess("4,null", result);
    }
}
