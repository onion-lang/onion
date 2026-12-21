package onion.compiler.tools;

import org.junit.Test;

public class IncrementSpec extends ShellTest {
    // Increment class

    // demonstrate increment(++) feature
    @Test public void test1DemonstrateIncrementFeature() {
        var result = run("""

             class Increment {
             public:
               static def main(args: String[]): Int {
                 var i = 0;
                 for ; i < 10; i++ { }
                 return i;
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(10, result);
    }
}
