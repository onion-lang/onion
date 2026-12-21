package onion.compiler.tools;

import org.junit.Test;

/**
 * A re"..." literal (a java.util.regex.Pattern) works with the Regex:: helpers
 * via Pattern overloads, so the shape-first regex literals interop with the
 * regex library.
 */
public class RegexPatternInteropSpec extends ShellTest {
    // Regex:: Pattern overloads

    // matches with a re literal
    @Test public void test1MatchesWithAReLiteral() {
        assertSuccess(true, run("def main(args: String[]): Boolean { return Regex::matches(\"hello123\", re\"[a-z]+\\d+\") }", "None"));
    }

    // findFirst with a re literal
    @Test public void test2FindFirstWithAReLiteral() {
        assertSuccess("42", run("def main(args: String[]): String { return Regex::findFirst(\"xx 42 yy\", re\"\\d+\") }", "None"));
    }

    // replace and split with re literals
    @Test public void test3ReplaceAndSplitWithReLiterals() {
        assertSuccess("a#b#", run("def main(args: String[]): String { return Regex::replace(\"a1b2\", re\"\\d\", \"#\") }", "None"));
        assertSuccess(3, run("def main(args: String[]): Int { return Regex::split(\"a,b,c\", re\",\").size }", "None"));
    }

    // still accepts String patterns
    @Test public void test4StillAcceptsStringPatterns() {
        assertSuccess(true, run("def main(args: String[]): Boolean { return Regex::matches(\"abc\", \"[a-z]+\") }", "None"));
    }

    // groupsAll with a re literal
    @Test public void test5GroupsAllWithAReLiteral() {
        assertSuccess(2, run("def main(args: String[]): Int { return Regex::groupsAll(\"a1b2\", re\"([a-z])(\\d)\").size }", "None"));
    }
}
