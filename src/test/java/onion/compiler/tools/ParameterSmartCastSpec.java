package onion.compiler.tools;

import org.junit.Test;

/**
 * Smart casts on parameters: a parameter that is never assigned in the
 * body behaves like a val, so `is` and null checks narrow it. Assigned
 * parameters stay mutable and are not narrowed.
 */
public class ParameterSmartCastSpec extends ShellTest {
    // Parameter smart casts

    // narrows a method parameter with is
    @Test public void test1NarrowsAMethodParameterWithIs() {
        var result = run("""

            class Test {
            public:
              static def describe(o: Object): String {
                if o is String {
                  return "len=" + o.length()
                }
                return "other"
              }
              static def main(args: String[]): String {
                return Test::describe("abcd") + "," + Test::describe(new Integer(1))
              }
            }
            """, "ParamIsNarrow.on");
        assertSuccess("len=4,other", result);
    }

    // narrows a nullable method parameter with a null check
    @Test public void test2NarrowsANullableMethodParameterWithANullCheck() {
        var result = run("""

            class Test {
            public:
              static def measure(s: String?): String {
                if s != null { return "n=" + s.length() }
                return "null"
              }
              static def main(args: String[]): String {
                return Test::measure("xyz") + "," + Test::measure(null)
              }
            }
            """, "ParamNullNarrow.on");
        assertSuccess("n=3,null", result);
    }

    // narrows lambda parameters
    @Test public void test3NarrowsLambdaParameters() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f = (s: String?) -> if s != null { "L" + s.length() } else { "nil" }
                return f.call("ab") + "," + f.call(null)
              }
            }
            """, "LambdaParamNarrow.on");
        assertSuccess("L2,nil", result);
    }

    // does not narrow a parameter that is assigned in the body
    @Test public void test4DoesNotNarrowAParameterThatIsAssignedInTheBody() {
        var result = run("""

            class Test {
            public:
              static def f(o: Object): String {
                if o is String {
                  o = "changed"
                  return "" + o.length()
                }
                return "x"
              }
              static def main(args: String[]): String { return "no" }
            }
            """, "ParamAssignedNoNarrow.on");
        assertFailure(-1, result);
    }

    // narrows the else branch of a negated is-check
    @Test public void test5NarrowsTheElseBranchOfANegatedIsCheck() {
        var result = run("""

            class Test {
            public:
              static def f(o: Object): String {
                if !(o is String) {
                  return "not-str"
                } else {
                  return "len" + o.length()
                }
              }
              static def main(args: String[]): String {
                return Test::f("abc") + "/" + Test::f(new Integer(1))
              }
            }
            """, "NegatedIsNarrow.on");
        assertSuccess("len3/not-str", result);
    }

    // narrows the else branch of a negated null check
    @Test public void test6NarrowsTheElseBranchOfANegatedNullCheck() {
        var result = run("""

            class Test {
            public:
              static def f(s: String?): String {
                if !(s != null) {
                  return "nil"
                } else {
                  return "n" + s.length()
                }
              }
              static def main(args: String[]): String {
                return Test::f("ab") + "/" + Test::f(null)
              }
            }
            """, "NegatedNullNarrow.on");
        assertSuccess("n2/nil", result);
    }

    // still allows assigning to parameters
    @Test public void test7StillAllowsAssigningToParameters() {
        var result = run("""

            class Test {
            public:
              static def countdown(n: Int): String {
                var r = ""
                while n > 0 {
                  r = r + n
                  n = n - 1
                }
                return r
              }
              static def main(args: String[]): String {
                return Test::countdown(3)
              }
            }
            """, "ParamStillAssignable.on");
        assertSuccess("321", result);
    }
}
