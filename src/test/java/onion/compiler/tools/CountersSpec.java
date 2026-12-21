package onion.compiler.tools;

import org.junit.Test;

public class CountersSpec extends ShellTest {
    // Counters class

    // creates a Counter using closure
    @Test public void test1CreatesACounterUsingClosure() {
        var result = run("""

             interface Counter {
               def count :Int
             }

             class Counters {
             public:
               static def counter(begin :Int, up :Int) :() -> JInteger =
                 () -> {
                   begin = begin + up
                   return new JInteger(begin);
                 }

               static def main(args: String[]): Int {
                 val c: () -> JInteger = counter(1, 10)
                 c.call().intValue()
                 c.call().intValue()
                 return c.call().intValue()
               }
            }
            """, "None");
        assertSuccess(31, result);
    }
}
