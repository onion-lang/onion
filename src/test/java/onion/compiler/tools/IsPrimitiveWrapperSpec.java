package onion.compiler.tools;

import org.junit.Test;

public class IsPrimitiveWrapperSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            class IsPrim {
            public:
              static def main(args: String[]): String {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    // `is` against a primitive type name

    // checks the wrapper class of an Object value
    @Test public void test1ChecksTheWrapperClassOfAnObjectValue() {
        var r = run("""
                val a: Object = 1L
                val b: Object = 2
                val c: Object = 1.5
                val d: Object = true
                val e: Object = "s"
                return "" + (a is Long) + (a is Int) + (b is Int) + (c is Double) + (d is Boolean) + (e is Long)\
            """);
        assertSuccess("truefalsetruetruetruefalse", r);
    }

    // is true for a primitive-typed operand of the same type
    @Test public void test2IsTrueForAPrimitiveTypedOperandOfTheSameType() {
        var r = run("""
                val n: Int = 3
                return "" + (n is Int) + (n is Long)\
            """);
        assertSuccess("truefalse", r);
    }
    // `case n is Long:` type pattern (#2721)

    // matches the wrapper and binds the unboxed value
    @Test public void test3MatchesTheWrapperAndBindsTheUnboxedValue() {
        var r = run("""
                val o: Object = 5L
                val p: Object = 2
                val q: Number = 2.5
                val a = select o { case n is Long: "long " + (n + 1L); else: "other" }
                val b = select p { case n is Long: "long"; case i is Int: "int " + (i * 2); else: "other" }
                val c = select q { case d is Double: "double " + (d + 0.5); else: "other" }
                val e = select "s" as Object { case n is Long: "long"; else: "other" }
                return a + "," + b + "," + c + "," + e\
            """);
        assertSuccess("long 6,int 4,double 3.0,other", r);
    }
}
