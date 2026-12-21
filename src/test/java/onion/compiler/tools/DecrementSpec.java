package onion.compiler.tools;

import org.junit.Test;

public class DecrementSpec extends ShellTest {
    // Decrement class

    // demonstrate decrement(--) feature
    @Test public void test1DemonstrateDecrementFeature() {
        var result = run("""

             class Decrement {
             public:
               static def main(args: String[]): Int {
                 var i = 10;
                 for ; i >= 0; i-- { }
                 return i;
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(-1, result);
    }
}
