package onion.compiler.tools;

import org.junit.Test;

public class ImportSpec extends ShellTest {
    // Import a class

    // import java.util.*
    @Test public void test1ImportJavaUtil() {
        var result = run("""

             import {
               java.util.*
             }
             class Increment {
             public:
               static def main(args: String[]): Int {
                 val xs: ArrayList[Integer] = new ArrayList[Integer]()
                 xs.add(new Integer(2))
                 return (xs.get(0) as Integer).intValue()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }
}
