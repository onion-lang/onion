package onion.compiler.tools;

import org.junit.Test;

/**
 * Safe indexing xs?[i]: yields null when the receiver is null, the element
 * otherwise. Works for arrays (primitive elements box) and collections
 * (routes through get()), and chains with ?. / ?:.
 */
public class SafeIndexingSpec extends ShellTest {
    // Safe indexing

    // yields null for a null list and the element otherwise
    @Test public void test1YieldsNullForANullListAndTheElementOtherwise() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): String {
                val none: List[String]? = null
                val xs: List[String]? = ["a", "b"]
                return "" + none?[0] + "," + xs?[1]
              }
            }
            """, "SafeIndexList.on");
        assertSuccess("null,b", result);
    }

    // yields null for a null array and boxes primitive elements
    @Test public void test2YieldsNullForANullArrayAndBoxesPrimitiveElements() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val none: Int[]? = null
                val arr: Int[] = new Int[3]
                arr[1] = 42
                val maybe: Int[]? = arr
                return "" + none?[0] + "," + maybe?[1]
              }
            }
            """, "SafeIndexArray.on");
        assertSuccess("null,42", result);
    }

    // chains with safe calls
    @Test public void test3ChainsWithSafeCalls() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val sarr: String[] = new String[1]
                sarr[0] = "deep"
                val maybe: String[]? = sarr
                val none: String[]? = null
                return "" + maybe?[0]?.length() + "," + none?[0]?.length()
              }
            }
            """, "SafeIndexChain.on");
        assertSuccess("4,null", result);
    }

    // rejects index assignment through a nullable receiver instead of crashing
    @Test public void test4RejectsIndexAssignmentThroughANullableReceiverInsteadOfCrashing() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val arr: Int[]? = new Int[3]
                arr[1] = 42
                return "no"
              }
            }
            """, "NullableIndexAssign.on");
        assertFailure(-1, result);
    }

    // rejects member assignment through a nullable receiver instead of crashing
    @Test public void test5RejectsMemberAssignmentThroughANullableReceiverInsteadOfCrashing() {
        var result = run("""

            class Box {
            public:
              var v: String
              def this { this.v = "" }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val b: Box? = new Box()
                b.v = "x"
                return "no"
              }
            }
            """, "NullableMemberAssign.on");
        assertFailure(-1, result);
    }
}
