package onion.compiler.tools;

import org.junit.Test;

/** `xs[i]++` and `xs[i]--` on a List or Map element behave as `xs[i] += 1` (#2587). */
public class ListIndexIncDecSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): Int {
            $body
              }
            }
            """.replace("$body", body), "None");
    }
    private static final String list = "    val ns: List[Int] = new ArrayList[Int]()\n    ns.add(1)\n    ns.add(10)\n";
    // ++ and -- on an indexed element

    // ns[0]++ adds one to a List[Int] element
    @Test public void test1Ns0AddsOneToAListIntElement() {
        assertSuccess(2, run(list + "    ns[0]++\n    return ns[0]"));
    }

    // ns[1]-- subtracts one
    @Test public void test2Ns1SubtractsOne() {
        assertSuccess(9, run(list + "    ns[1]--\n    return ns[1]"));
    }

    // the value of ns[0]++ is the old one
    @Test public void test3TheValueOfNs0IsTheOldOne() {
        assertSuccess(1, run(list + "    val old = ns[0]++\n    return old"));
    }

    // a Map counter works: counts[k]++
    @Test public void test4AMapCounterWorksCountsK() {
        var m = "    val m: Map[String, Int] = new HashMap[String, Int]()\n    m[\"a\"] = 4\n    m[\"a\"]++\n    return m[\"a\"]";
        assertSuccess(5, run(m));
    }

    // the index expression runs once
    @Test public void test5TheIndexExpressionRunsOnce() {
        var body = list + "    val c = new java.util.concurrent.atomic.AtomicInteger(0)\n    foreach i in 0..2 { ns[c.getAndIncrement() * 0]++ }\n    return ns[0] * 10 + c.get()";
        assertSuccess(43, run(body));
    }

    // an array element still works
    @Test public void test6AnArrayElementStillWorks() {
        assertSuccess(1, run("    val a: Int[] = new Int[2]\n    a[0]++\n    return a[0]"));
    }

    // a List[String] element is still rejected with E0001
    @Test public void test7AListStringElementIsStillRejectedWithE0001() {
        var r = run("    val ss: List[String] = new ArrayList[String]()\n    ss.add(\"x\")\n    ss[0]++\n    return 0");
        assertFailure(-1, r);
    }
}
