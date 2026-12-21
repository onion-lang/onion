package onion.compiler.tools;

import org.junit.Test;

public class NullCastSpec extends ShellTest {
    // Null cast handling

    // rejects null as Int at compile time
    @Test public void test1RejectsNullAsIntAtCompileTime() {
        var result = run("""

            class Main {
            public:
              static def main(args: String[]): Int {
                return null as Int
              }
            }
            """, "NullAsInt.on");
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
