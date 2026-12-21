package onion.compiler.tools;

import org.junit.Test;

/** Tests for the onion.Args command-line parsing stdlib. */
public class ArgsSpec extends ShellTest {
    // Args

    // parses flags, options and positionals
    @Test public void test1ParsesFlagsOptionsAndPositionals() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.flag("verbose") + ":" + o.option("output", "default.txt") +
                  ":" + o.intOption("n", 1) + ":" + o.positional()
              }
            }
            """, "ArgsBasic.on", "--verbose", "--output=out.txt", "--n", "5", "a.on", "b.on");
        assertSuccess("true:out.txt:5:[a.on, b.on]", result);
    }

    // handles short flags and the -- separator
    @Test public void test2HandlesShortFlagsAndTheSeparator() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.flag("v") + ":" + o.flag("x") + ":" + o.positional()
              }
            }
            """, "ArgsShort.on", "-vx", "--", "--not-a-flag");
        assertSuccess("true:true:[--not-a-flag]", result);
    }

    // accepts a negative number as a --name value instead of misreading it as a new flag
    @Test public void test3AcceptsANegativeNumberAsANameValueInsteadOfMisreadingItAsANewFlag() {
        // --count -5 used to leave "count" as a bare flag (no value) and split "-5" into
        // single-character short flags "5", silently losing the negative value.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.option("count") + ":" + o.intOption("count", -999) + ":" + o.flag("5")
              }
            }
            """, "ArgsNegativeValue.on", "--count", "-5");
        assertSuccess("-5:-5:false", result);
    }

    // rejects a non-integer --name value instead of silently using the default (#2881)
    @Test public void test4RejectsANonIntegerNameValueInsteadOfSilentlyUsingTheDefault2881() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                try {
                  return "" + o.intOption("count", 3)
                } catch e: IllegalArgumentException {
                  return e.getMessage()
                }
              }
            }
            """, "ArgsBadInt.on", "--count", "abc");
        assertSuccess("invalid value for --count: 'abc' (expected Int)", result);
    }

    // rejects a bare --name with no value instead of using the default (#3081)
    @Test public void test5RejectsABareNameWithNoValueInsteadOfUsingTheDefault3081() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                try {
                  return "" + o.intOption("count", 3)
                } catch e: IllegalArgumentException {
                  return e.getMessage()
                }
              }
            }
            """, "ArgsBareInt.on", "--count");
        assertSuccess("missing value for --count (expected Int)", result);
    }

    // still uses the default when the option is absent (#2881)
    @Test public void test6StillUsesTheDefaultWhenTheOptionIsAbsent2881() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return "" + o.intOption("count", 3)
              }
            }
            """, "ArgsAbsentInt.on");
        assertSuccess("3", result);
    }

    // keeps a bare negative number as a positional, not a short flag (#3536)
    @Test public void test7KeepsABareNegativeNumberAsAPositionalNotAShortFlag3536() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.flag("v") + ":" + o.flag("3") + ":" + o.positional()
              }
            }
            """, "ArgsNegativePositional.on", "-v", "-3", "file.txt", "-2.5");
        assertSuccess("true:false:[-3, file.txt, -2.5]", result);
    }

    // accepts a negative decimal as a --name value
    @Test public void test8AcceptsANegativeDecimalAsANameValue() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.option("threshold")
              }
            }
            """, "ArgsNegativeDecimalValue.on", "--threshold", "-3.14");
        assertSuccess("-3.14", result);
    }

    // does not alias a short flag to a long flag's name
    @Test public void test9DoesNotAliasAShortFlagToALongFlagSName() {
        // Args.java's class Javadoc used to read "--verbose / -v style" next to the
        // flag("verbose") example, which reads as though -v sets flag("verbose").
        // It doesn't: a short flag is registered under its own single-character
        // name, independently of any long flag with a similar-sounding name.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.flag("verbose") + ":" + o.flag("v")
              }
            }
            """, "ArgsShortNotLongAlias.on", "-v");
        assertSuccess("false:true", result);
    }

    // gives the value of --flag value back to positional() when only flag() asks (#2878)
    @Test public void test10GivesTheValueOfFlagValueBackToPositionalWhenOnlyFlagAsks2878() {
        var src = """

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.flag("verbose") + ":" + o.positional()
              }
            }
            """;
        assertSuccess("true:[a.txt, b.txt]", run(src, "ArgsLazyFlag.on", "--verbose", "a.txt", "b.txt"));
        assertSuccess("true:[x, a.txt]", run(src, "ArgsLazyFlag2.on", "x", "--verbose", "a.txt"));
    }

    // keeps --name value as an option when the script asks option() (#2878)
    @Test public void test11KeepsNameValueAsAnOptionWhenTheScriptAsksOption2878() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                return o.flag("out") + ":" + o.option("out", "none") + ":" + o.positional()
              }
            }
            """, "ArgsLazyOption.on", "--out", "o.txt", "a.txt");
        assertSuccess("true:o.txt:[a.txt]", result);
    }

    // toString shows the reading positional() gives, not the unresolved one (#3034)
    @Test public void test12ToStringShowsTheReadingPositionalGivesNotTheUnresolvedOne3034() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val o = Args::parse(args)
                val before = o.toString()
                o.flag("verbose")
                return before + "|" + o.toString()
              }
            }
            """, "ArgsToString.on", "--verbose", "a.txt", "b.txt");
        assertSuccess("Args(options={verbose=a.txt}, flags=[], positional=[b.txt])|" + "Args(options={}, flags=[verbose], positional=[a.txt, b.txt])", result);
    }
}
