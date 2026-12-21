package onion.compiler.tools;

import org.junit.Test;

public class TerminatorSpec extends ShellTest {
    // Newlines as statement terminators

    // local variable declaration
    @Test public void test1LocalVariableDeclaration() {
        var result = run("""

             class LocalVar {
             public:
               static def main(args: String[]): Int {
                 val i = 10
                 val j =
                   20
                 return 0;
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(0, result);
    }

    // return statement
    @Test public void test2ReturnStatement() {
        var result = run("""

             class ReturnStatement {
             public:
               static def main(args: String[]): Int {
                 return 20
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess(20, result);
    }
}
