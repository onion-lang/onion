package onion.compiler.tools;

import org.junit.Test;

/**
 * `==` on a statically-nullable receiver is null-safe value equality (via
 * java.util.Objects.equals), matching Kotlin: both-null is equal, one-null is not,
 * otherwise structural equals. Previously a nullable receiver fell back to reference
 * comparison, so `fromJson(s) == expected` was surprisingly false without a null-check.
 */
public class NullableEqualitySpec extends ShellTest {
    // == on nullable receivers

    // does value equality without a null-check
    @Test public void test1DoesValueEqualityWithoutANullCheck() {
        var result = run("""

            record R(a: String, b: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val x = new R("ko", 3)
                val y = R::fromJson(R::toJson(x))
                if y == x { return "equal" } else { return "not" }
              }
            }
            """, "None");
        assertSuccess("equal", result);
    }

    // treats one-null as not equal
    @Test public void test2TreatsOneNullAsNotEqual() {
        var result = run("""

            record R(a: String, b: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val x = new R("ko", 3)
                val bad = R::fromJson("garbage")
                if bad == x { return "equal" } else { return "not" }
              }
            }
            """, "None");
        assertSuccess("not", result);
    }

    // treats both-null as equal
    @Test public void test3TreatsBothNullAsEqual() {
        var result = run("""

            record R(a: String, b: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = R::fromJson("bad-one")
                val q = R::fromJson("bad-two")
                if p == q { return "equal" } else { return "not" }
              }
            }
            """, "None");
        assertSuccess("equal", result);
    }

    // nullable != reflects value (in)equality
    @Test public void test4NullableReflectsValueInEquality() {
        var result = run("""

            record R(a: String, b: Int) derive!(Json)
            class Test {
            public:
              static def main(args: String[]): String {
                val x = new R("ko", 3)
                val y = R::fromJson(R::toJson(x))
                val bad = R::fromJson("garbage")
                val eqY = if y != x { "Y-ne" } else { "Y-eq" }
                val eqB = if bad != x { "B-ne" } else { "B-eq" }
                return eqY + "," + eqB
              }
            }
            """, "None");
        assertSuccess("Y-eq,B-ne", result);
    }

    // works for a nullable String operand
    @Test public void test5WorksForANullableStringOperand() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val v: String? = "value"
                if v == "value" { return "equal" } else { return "not" }
              }
            }
            """, "None");
        assertSuccess("equal", result);
    }
}
