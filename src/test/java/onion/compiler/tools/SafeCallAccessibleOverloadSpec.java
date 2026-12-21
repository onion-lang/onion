package onion.compiler.tools;

import org.junit.Test;

/** `a?.append(b)` resolves among accessible overloads, as `a.append(b)` does (#2981). */
public class SafeCallAccessibleOverloadSpec extends ShellTest {
    // a safe call whose most specific overload is not accessible

    // takes the public overload
    @Test public void test1TakesThePublicOverload() {
        var r = run("""
            def main(args: String[]): Int {
              val a: StringBuilder? = new StringBuilder("x")
              val b = new StringBuilder("y")
              a?.append(b)
              return a!!.length()
            }\
            """, "None");
        assertSuccess(2, r);
    }
}
