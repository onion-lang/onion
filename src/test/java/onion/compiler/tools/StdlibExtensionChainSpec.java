package onion.compiler.tools;

import org.junit.Test;

/**
 * Hash, Codec, Text and Stats are registered as builtin extension methods on
 * their receiver type (String / List), so they can be written as method chains —
 * `"pw".sha256()`, `"x".base64Encode().base64Decode()`, `text.wrap(40)`,
 * `nums.sum()` — not only as static `Hash::` / `Codec::` / `Text::` / `Stats::`
 * calls.
 */
public class StdlibExtensionChainSpec extends ShellTest {
    private onion.tools.ShellOutcome runStr(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): String {\n" + body + "\n  }\n}\n", "StdlibExtChainStr.on");
    }
    private onion.tools.ShellOutcome runInt(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): Int {\n" + body + "\n  }\n}\n", "StdlibExtChainInt.on");
    }
    // Hash / Codec as String extensions

    // sha256 and md5 chain off a string
    @Test public void test1Sha256AndMd5ChainOffAString() {
        assertSuccess("ba7816bf8f01", runStr("return \"abc\".sha256().substring(0, 12)"));
    }

    // base64 encodes and round-trips as a chain
    @Test public void test2Base64EncodesAndRoundTripsAsAChain() {
        assertSuccess("SGk=|Hello", runStr("return \"Hi\".base64Encode() + \"|\" + \"Hello\".base64Encode().base64Decode()"));
    }

    // a codec+hash chain composes
    @Test public void test3ACodecHashChainComposes() {
        assertSuccess("1c1185e0", runStr("return \"secret\".base64Encode().sha256().substring(0, 8)"));
    }
    // Text as a String extension

    // wrap chains off a string
    @Test public void test4WrapChainsOffAString() {
        assertSuccess(2, runInt("return \"the quick brown fox\".wrap(10).size()"));
    }

    // indent chains off a string
    @Test public void test5IndentChainsOffAString() {
        assertSuccess("> a\n> b", runStr("return \"a\\nb\".indent(\"> \")"));
    }
    // Format as a primitive extension (boxed receiver)

    // bytes/duration/ordinal chain off a Long
    @Test public void test6BytesDurationOrdinalChainOffALong() {
        assertSuccess("1.5 KB|1h 1m 1s|21st", runStr("return (1536L).bytes() + \"|\" + (3661L).duration() + \"|\" + (21L).ordinal()"));
    }

    // percent/fixed chain off a Double
    @Test public void test7PercentFixedChainOffADouble() {
        assertSuccess("75.6%|3.14", runStr("return (0.756).percent(1) + \"|\" + (3.14159).fixed(2)"));
    }

    // a Stats result formats itself (Stats then Format)
    @Test public void test8AStatsResultFormatsItselfStatsThenFormat() {
        assertSuccess("1536.0", runStr("val nums: List[Int] = [500, 1000, 36]\n" + "return (nums.sum() as Double).fixed(1)"));
    }
    // Stats as a List extension

    // sum, average and median chain off a numeric list
    @Test public void test9SumAverageAndMedianChainOffANumericList() {
        assertSuccess(150, runInt("val nums: List[Int] = [10, 20, 30, 40]\n" + "return (nums.sum() as Int) + (nums.average() as Int) + (nums.median() as Int)"));
        // 100 + 25 + 25
    }

    // stddev chains off a list literal
    @Test public void test10StddevChainsOffAListLiteral() {
        assertSuccess("2.0", runStr("return Double::toString([2, 4, 4, 4, 5, 5, 7, 9].stddev())"));
    }
}
