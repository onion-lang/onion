package onion.compiler.tools;

import org.junit.Test;

/** One type spelled two ways is one extension receiver (#2294). */
public class ExtensionSpellingDuplicateSpec extends ShellTest {
    // two extension blocks for one type

    // List and java.util.List are a duplicate block
    @Test public void test1ListAndJavaUtilListAreADuplicateBlock() {
        var r = run("""
            extension List { def t(): String = "A" }
            extension java.util.List { def t(): String = "B" }
            def main(args: String[]): Int {
              val xs: List[Int] = [1, 2, 3]
              IO::println(xs.t())
              return 0
            }\
            """, "None");
        assertFailure(-1, r);
    }

    // distinct instantiations stay allowed
    @Test public void test2DistinctInstantiationsStayAllowed() {
        var r = run("""
            extension List[Int] { def t(): String = "I" }
            extension List[String] { def t(): String = "S" }
            def main(args: String[]): Int {
              val xs: List[Int] = [1]
              return if xs.t() == "I" { 7 } else { 0 }
            }\
            """, "None");
        assertSuccess(7, r);
    }
}
