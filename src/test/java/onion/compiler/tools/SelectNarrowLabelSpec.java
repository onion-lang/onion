package onion.compiler.tools;

import org.junit.Test;

/**
 * A `select` over a byte/short/char scrutinee accepts int case labels (compared by
 * value, like Java's switch), narrowing the label to the scrutinee type. Char
 * scrutinees still accept char literals; incompatible label types are rejected.
 */
public class SelectNarrowLabelSpec extends ShellTest {

    // matches int labels against a Char scrutinee
    @Test public void test1MatchesIntLabelsAgainstACharScrutinee() {
        assertSuccess("B", run("def main(args: String[]): String { val c: Char = 66\n return select c { case 65: \"A\"\n case 66: \"B\"\n else: \"?\" } }", "None"));
    }

    // matches int labels against a Byte scrutinee
    @Test public void test2MatchesIntLabelsAgainstAByteScrutinee() {
        assertSuccess("two", run("def main(args: String[]): String { val b: Byte = 2\n return select b { case 1: \"one\"\n case 2: \"two\"\n else: \"?\" } }", "None"));
    }

    // matches int labels against a Short scrutinee
    @Test public void test3MatchesIntLabelsAgainstAShortScrutinee() {
        assertSuccess("hundred", run("def main(args: String[]): String { val s: Short = 100\n return select s { case 100: \"hundred\"\n else: \"?\" } }", "None"));
    }

    // still accepts char literals for a Char scrutinee
    @Test public void test4StillAcceptsCharLiteralsForACharScrutinee() {
        assertSuccess("b", run("def main(args: String[]): String { val c: Char = 66\n return select c { case 'A': \"a\"\n case 'B': \"b\"\n else: \"?\" } }", "None"));
    }

    // still rejects an incompatible label type
    @Test public void test5StillRejectsAnIncompatibleLabelType() {
        assertFailure(-1, run("def main(args: String[]): void { val b: Byte = 2\n val r = select b { case \"x\": \"bad\" } }", "None"));
    }

    // rejects an int label that does not fit a Byte scrutinee
    @Test public void test6RejectsAnIntLabelThatDoesNotFitAByteScrutinee() {
        assertFailure(-1, run("def main(args: String[]): void { val b: Byte = 44B\n val r = select b { case 300: \"bad\"\n else: \"ok\" } }", "None"));
    }

    // rejects an int label that does not fit a Short scrutinee
    @Test public void test7RejectsAnIntLabelThatDoesNotFitAShortScrutinee() {
        assertFailure(-1, run("def main(args: String[]): void { val s: Short = 4464S\n val r = select s { case 70000: \"bad\"\n else: \"ok\" } }", "None"));
    }

    // rejects a negative int label for a Char scrutinee
    @Test public void test8RejectsANegativeIntLabelForACharScrutinee() {
        assertFailure(-1, run("def main(args: String[]): void { val c: Char = 65\n val r = select c { case -1: \"bad\"\n else: \"ok\" } }", "None"));
    }

    // still accepts labels at the edges of the type
    @Test public void test9StillAcceptsLabelsAtTheEdgesOfTheType() {
        assertSuccess("edge", run("def main(args: String[]): String { val b: Byte = -128B\n return select b { case 127: \"hi\"\n case -128: \"edge\"\n else: \"?\" } }", "None"));
    }

    // never matches a computed label that does not fit a Byte scrutinee
    @Test public void test10NeverMatchesAComputedLabelThatDoesNotFitAByteScrutinee() {
        assertSuccess("other", run("def main(args: String[]): String { val c: Byte = 44B\n return select c { case 0x12C - 0: \"BAD\"\n else: \"other\" } }", "None"));
        assertSuccess("other", run("def main(args: String[]): String { val c: Byte = 44B\n return select c { case 150 + 150: \"BAD\"\n else: \"other\" } }", "None"));
    }

    // never matches a variable label that does not fit a Short or Char scrutinee
    @Test public void test11NeverMatchesAVariableLabelThatDoesNotFitAShortOrCharScrutinee() {
        assertSuccess("other", run("def main(args: String[]): String { val s: Short = 4464S\n val k = 70000\n return select s { case k: \"BAD\"\n else: \"other\" } }", "None"));
        assertSuccess("other", run("def main(args: String[]): String { val c: Char = 65535\n val k = -1\n return select c { case k: \"BAD\"\n else: \"other\" } }", "None"));
    }

    // still matches a computed label that fits
    @Test public void test12StillMatchesAComputedLabelThatFits() {
        assertSuccess("hit", run("def main(args: String[]): String { val c: Byte = -2B\n val k = 2\n return select c { case 0 - k: \"hit\"\n else: \"other\" } }", "None"));
    }
}
