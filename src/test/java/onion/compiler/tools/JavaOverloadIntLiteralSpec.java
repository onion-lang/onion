package onion.compiler.tools;

import org.junit.Test;

/** An int literal passed to an overloaded Java method takes the int overload, not char (#2425). */
public class JavaOverloadIntLiteralSpec extends ShellTest {
    // int literal against Java overloads

    // StringBuilder.append(75) appends the number, not a char
    @Test public void test1StringBuilderAppend75AppendsTheNumberNotAChar() {
        assertSuccess(4, run("""

            def main(args: String[]): Int {
              val sb = new StringBuilder()
              sb.append(75)
              sb.insert(0, 66)
              return if sb.toString() == "6675" { 4 } else { 0 }
            }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // PrintStream.println(75) prints the number, not K
    @Test public void test2PrintStreamPrintln75PrintsTheNumberNotK() {
        assertSuccess(5, run("""

            def main(args: String[]): Int {
              val bytes = new java.io.ByteArrayOutputStream()
              val out = new java.io.PrintStream(bytes)
              out.println(75)
              out.flush()
              return if bytes.toString().trim() == "75" { 5 } else { 0 }
            }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // prefers widening to Long over narrowing to Char for an Onion overload
    @Test public void test3PrefersWideningToLongOverNarrowingToCharForAnOnionOverload() {
        assertSuccess(2, run("""

            def g(c: Char): Int { return 1 }
            def g(l: Long): Int { return 2 }
            def main(args: String[]): Int { return g(65) }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // still narrows a literal when only a Byte overload exists
    @Test public void test4StillNarrowsALiteralWhenOnlyAByteOverloadExists() {
        assertSuccess(100, run("""

            def takesByte(b: Byte): Int { return b as Int }
            def main(args: String[]): Int { return takesByte(100) }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }
}
