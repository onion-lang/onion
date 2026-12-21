package onion.compiler.tools;

import org.junit.Test;

public class FieldPostfixValueSpec extends ShellTest {
    // postfix ++/-- on an instance field

    // yields the old value, as for a local, a static field and an array element
    @Test public void test1YieldsTheOldValueAsForALocalAStaticFieldAndAnArrayElement() {
        var result = run("""

             class K {
             public:
               var n: Int
               def this { n = 5 }
               def next: Int { return n++ }
               def prev: Int { return this.n-- }
               static def main(args: String[]): Int {
                 val k = new K()
                 val a = k.n++        // 5, n = 6
                 val b = k.n--        // 6, n = 5
                 val c = k.next()     // 5, n = 6
                 val d = k.prev()     // 6, n = 5
                 return a * 10000 + b * 1000 + c * 100 + d * 10 + k.n
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(56565, result);
    }

    // evaluates the receiver once and keeps the long type
    @Test public void test2EvaluatesTheReceiverOnceAndKeepsTheLongType() {
        var result = run("""

             class C {
             public:
               var v: Long
               def this { v = 7L }
             }
             class T {
             public:
               static var made: Int
               static def mk(c: C): C { made++; return c }
               static def main(args: String[]): Int {
                 val c = new C()
                 val old: Long = mk(c).v++
                 return (old as Int) * 100 + (c.v as Int) * 10 + made
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(781, result);
    }
}
