package onion.compiler.tools;

import org.junit.Test;

/**
 * A number read out of a JSON/YAML document must not wrap or truncate into a different,
 * plausible number: `3000000000` for an `Int` and `2.9` for an `Int` are defects, and
 * `derive!(Json)` fails the same way it fails on a wrong-typed key (#2381).
 */
public class DocumentNumberRangeSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            record N(i: Int, s: Short, b: Byte) {
              shape doc = json
              shape y = yaml
            }
            record D(i: Int, s: Short) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): Int {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    // a json shape

    // rejects an Int out of range
    @Test public void test1RejectsAnIntOutOfRange() {
        assertSuccess(1, run("    if N::doc().parse(\"{\\\"i\\\":3000000000,\\\"s\\\":1,\\\"b\\\":1}\").isBad() { return 1 } else { return 0 }"));
    }

    // rejects a fraction for an Int
    @Test public void test2RejectsAFractionForAnInt() {
        assertSuccess(1, run("    if N::doc().parse(\"{\\\"i\\\":2.9,\\\"s\\\":1,\\\"b\\\":1}\").isBad() { return 1 } else { return 0 }"));
    }

    // rejects a Byte out of range
    @Test public void test3RejectsAByteOutOfRange() {
        assertSuccess(1, run("    if N::doc().parse(\"{\\\"i\\\":1,\\\"s\\\":1,\\\"b\\\":300}\").isBad() { return 1 } else { return 0 }"));
    }

    // still reads values in range, and a whole number written 3.0
    @Test public void test4StillReadsValuesInRangeAndAWholeNumberWritten30() {
        assertSuccess(1, run("    if N::doc().parse(\"{\\\"i\\\":-5,\\\"s\\\":32767,\\\"b\\\":-128}\").isBad() { return 0 } else { return 1 }"));
        assertSuccess(1, run("    if N::doc().parse(\"{\\\"i\\\":3.0,\\\"s\\\":1,\\\"b\\\":1}\").isBad() { return 0 } else { return 1 }"));
    }
    // a yaml shape

    // rejects an Int out of range
    @Test public void test5RejectsAnIntOutOfRange() {
        assertSuccess(1, run("    if N::y().parse(\"i: 3000000000\\ns: 1\\nb: 1\").isBad() { return 1 } else { return 0 }"));
    }
    // derive!(Json)

    // fails on an out-of-range Short instead of wrapping it
    @Test public void test6FailsOnAnOutOfRangeShortInsteadOfWrappingIt() {
        assertSuccess(1, run("    if D::fromJson(\"{\\\"i\\\":1,\\\"s\\\":70000}\") == null { return 1 } else { return 0 }"));
    }

    // fails on an out-of-range Int
    @Test public void test7FailsOnAnOutOfRangeInt() {
        assertSuccess(1, run("    if D::fromJson(\"{\\\"i\\\":3000000000,\\\"s\\\":1}\") == null { return 1 } else { return 0 }"));
    }

    // reads values in range
    @Test public void test8ReadsValuesInRange() {
        assertSuccess(7, run("    val d = D::fromJson(\"{\\\"i\\\":3,\\\"s\\\":4}\")!!\n    return d.i() + d.s()"));
    }
}
