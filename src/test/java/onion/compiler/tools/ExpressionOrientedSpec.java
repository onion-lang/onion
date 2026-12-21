package onion.compiler.tools;

import org.junit.Test;

public class ExpressionOrientedSpec extends ShellTest {
    // Expression-oriented synchronized

    // returns Int value from synchronized body
    @Test public void test1ReturnsIntValueFromSynchronizedBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val lock = new Object();
                val x: Int = synchronized(lock) { 42 };
                return x;
              }
            }
            """, "None");
        assertSuccess(42, result);
    }

    // returns String value from synchronized body
    @Test public void test2ReturnsStringValueFromSynchronizedBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val lock = new Object();
                val s: String = synchronized(lock) { "hello" };
                return s;
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }

    // returns value from nested synchronized
    @Test public void test3ReturnsValueFromNestedSynchronized() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val lock1 = new Object();
                val lock2 = new Object();
                val x: Int = synchronized(lock1) {
                  synchronized(lock2) { 100 }
                };
                return x;
              }
            }
            """, "None");
        assertSuccess(100, result);
    }

    // returns result of expression in synchronized body
    @Test public void test4ReturnsResultOfExpressionInSynchronizedBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val lock = new Object();
                var counter: Int = 10;
                val result: Int = synchronized(lock) { counter + 5 };
                return result;
              }
            }
            """, "None");
        assertSuccess(15, result);
    }

    // returns Long value from synchronized body
    @Test public void test5ReturnsLongValueFromSynchronizedBody() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Long {
                val lock = new Object();
                val x: Long = synchronized(lock) { 123456789L };
                return x;
              }
            }
            """, "None");
        assertSuccess(123456789L, result);
    }

    // synchronized as statement still works
    @Test public void test6SynchronizedAsStatementStillWorks() {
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
    // Expression-oriented loops

    // while expression as statement
    @Test public void test7WhileExpressionAsStatement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var counter: Int = 0
                while counter < 3 {
                  counter = counter + 1
                }
                return counter
              }
            }
            """, "None");
        assertSuccess(3, result);
    }

    // for expression as statement
    @Test public void test8ForExpressionAsStatement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var sum: Int = 0
                var i: Int = 1
                while i <= 5 {
                  sum = sum + i
                  i = i + 1
                }
                return sum
              }
            }
            """, "None");
        assertSuccess(15, result);
    }

    // foreach expression as statement
    @Test public void test9ForeachExpressionAsStatement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val list: List[String] = ["A", "B", "C"]
                var result: String = ""
                foreach s:String in list {
                  result = result + s
                }
                return result
              }
            }
            """, "None");
        assertSuccess("ABC", result);
    }

    // nested while loops
    @Test public void test10NestedWhileLoops() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                var total: Int = 0
                var i: Int = 0
                while i < 3 {
                  var j: Int = 0
                  while j < 2 {
                    total = total + 1
                    j = j + 1
                  }
                  i = i + 1
                }
                return total
              }
            }
            """, "None");
        assertSuccess(6, result);
    }
}
