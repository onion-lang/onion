package onion.compiler.tools;

import org.junit.Test;

/**
 * Operator overloading (+,-,*,/,%) must resolve the convention method
 * (plus/minus/times/div/rem) when it is defined via an `extension` block, not
 * only when it is a class member. Since a record has no body block, an
 * extension is the only way to overload its operators (issue #264). Previously
 * the operator path missed extensions and `a + b` silently fell back to String
 * concatenation.
 */
public class OperatorExtensionMethodSpec extends ShellTest {
    // Operator overloading via extension methods

    // resolves + to an extension plus() on a record (issue #264)
    @Test public void test1ResolvesToAnExtensionPlusOnARecordIssue264() {
        var result = run("""

            record Vec(x: Int, y: Int)
            extension Vec {
              def plus(o: Vec): Vec { return new Vec(this.x() + o.x(), this.y() + o.y()) }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Vec(1, 2)
                val b = new Vec(3, 4)
                val d = a + b
                return d.x() + "," + d.y()
              }
            }
            """, "OpExtPlus.on");
        assertSuccess("4,6", result);
    }

    // resolves -, * to extension methods too
    @Test public void test2ResolvesToExtensionMethodsToo() {
        var result = run("""

            record Vec(x: Int, y: Int)
            extension Vec {
              def minus(o: Vec): Vec { return new Vec(this.x() - o.x(), this.y() - o.y()) }
              def times(k: Int): Vec { return new Vec(this.x() * k, this.y() * k) }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Vec(5, 7)
                val b = new Vec(1, 2)
                val c = a - b
                val e = a * 3
                return c.x() + "," + c.y() + ";" + e.x() + "," + e.y()
              }
            }
            """, "OpExtMinusTimes.on");
        assertSuccess("4,5;15,21", result);
    }

    // still uses String concatenation for + when the record has no plus and a String is involved
    @Test public void test3StillUsesStringConcatenationForWhenTheRecordHasNoPlusAndAStringIsInvolved() {
        var result = run("""

            record Vec(x: Int, y: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Vec(1, 2)
                return "v=" + a.x()
              }
            }
            """, "OpExtConcat.on");
        assertSuccess("v=1", result);
    }

    // prefers a class member plus over falling back (extension does not shadow members)
    @Test public void test4PrefersAClassMemberPlusOverFallingBackExtensionDoesNotShadowMembers() {
        var result = run("""

            class Vec {
              val x: Int
            public:
              def this(x: Int) { this.x = x }
              def plus(o: Vec): Vec { return new Vec(this.x + o.x) }
              def show(): String { return "v" + this.x }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Vec(2)
                val b = new Vec(3)
                return (a + b).show()
              }
            }
            """, "OpExtMember.on");
        assertSuccess("v5", result);
    }
}
