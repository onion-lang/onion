package onion.compiler.tools;

import org.junit.Test;

public class SynchronizedSpec extends ShellTest {
    // Synchronized statement

    // synchronizes on object reference
    @Test public void test1SynchronizesOnObjectReference() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val lock = new Object();
                var counter: Int = 0;
                synchronized(lock) {
                  counter = counter + 1;
                }
                return counter;
              }
            }
            """, "None");
        assertSuccess(1, result);
    }

    // synchronizes on this
    @Test public void test2SynchronizesOnThis() {
        var result = run("""

            class Counter {
              var value: Int = 0;
            public:
              def increment(): Int {
                synchronized(this) {
                  this.value = this.value + 1;
                }
                return this.value;
              }
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                val c = new Counter();
                c.increment();
                c.increment();
                return c.increment();
              }
            }
            """, "None");
        assertSuccess(3, result);
    }

    // synchronizes on string literal
    @Test public void test3SynchronizesOnStringLiteral() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                var result: String = "";
                synchronized("lock") {
                  result = "synchronized";
                }
                return result;
              }
            }
            """, "None");
        assertSuccess("synchronized", result);
    }

    // rejects primitive type as lock
    @Test public void test4RejectsPrimitiveTypeAsLock() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                synchronized(123) {
                  return 1;
                }
              }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
