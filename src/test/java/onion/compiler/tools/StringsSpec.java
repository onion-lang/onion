package onion.compiler.tools;

import org.junit.Test;

public class StringsSpec extends ShellTest {
    // Strings library
    // split and join

    // splits string by delimiter
    @Test public void test1SplitsStringByDelimiter() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                val parts: List[String] = Strings::split("a,b,c", ",");
                return parts.size.toString();
              }
            }
            """, "None");
        assertSuccess("3", result);
    }

    // joins array with delimiter
    @Test public void test2JoinsArrayWithDelimiter() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                val parts: List[String] = ["x", "y", "z"];
                return Strings::join(parts, "-");
              }
            }
            """, "None");
        assertSuccess("x-y-z", result);
    }
    // transformation

    // trims whitespace
    @Test public void test3TrimsWhitespace() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::trim("  hello  ");
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }

    // converts to upper case
    @Test public void test4ConvertsToUpperCase() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::upper("hello");
              }
            }
            """, "None");
        assertSuccess("HELLO", result);
    }

    // converts to lower case
    @Test public void test5ConvertsToLowerCase() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::lower("HELLO");
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }

    // replaces substring
    @Test public void test6ReplacesSubstring() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::replace("hello world", "world", "onion");
              }
            }
            """, "None");
        assertSuccess("hello onion", result);
    }

    // replaces substring matching a regex
    @Test public void test7ReplacesSubstringMatchingARegex() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::replaceRegex("a1b22c333", "[0-9]+", "#");
              }
            }
            """, "None");
        assertSuccess("a#b#c#", result);
    }

    // reverses string
    @Test public void test8ReversesString() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::reverse("abc");
              }
            }
            """, "None");
        assertSuccess("cba", result);
    }
    // inspection

    // checks startsWith
    @Test public void test9ChecksStartsWith() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                if (Strings::startsWith("hello", "he")) {
                  return "yes";
                } else {
                  return "no";
                }
              }
            }
            """, "None");
        assertSuccess("yes", result);
    }

    // checks endsWith
    @Test public void test10ChecksEndsWith() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                if (Strings::endsWith("hello", "lo")) {
                  return "yes";
                } else {
                  return "no";
                }
              }
            }
            """, "None");
        assertSuccess("yes", result);
    }

    // checks contains
    @Test public void test11ChecksContains() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                if (Strings::contains("hello", "ell")) {
                  return "yes";
                } else {
                  return "no";
                }
              }
            }
            """, "None");
        assertSuccess("yes", result);
    }

    // checks isEmpty
    @Test public void test12ChecksIsEmpty() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                if (Strings::isEmpty("")) {
                  return "empty";
                } else {
                  return "not empty";
                }
              }
            }
            """, "None");
        assertSuccess("empty", result);
    }

    // checks isBlank
    @Test public void test13ChecksIsBlank() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                if (Strings::isBlank("   ")) {
                  return "blank";
                } else {
                  return "not blank";
                }
              }
            }
            """, "None");
        assertSuccess("blank", result);
    }
    // extraction

    // gets substring from start
    @Test public void test14GetsSubstringFromStart() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::substring("hello", 2);
              }
            }
            """, "None");
        assertSuccess("llo", result);
    }

    // gets substring with range
    @Test public void test15GetsSubstringWithRange() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::substring("hello", 1, 4);
              }
            }
            """, "None");
        assertSuccess("ell", result);
    }

    // finds indexOf
    @Test public void test16FindsIndexOf() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::indexOf("hello", "l").toString();
              }
            }
            """, "None");
        assertSuccess("2", result);
    }

    // finds lastIndexOf
    @Test public void test17FindsLastIndexOf() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::lastIndexOf("hello", "l").toString();
              }
            }
            """, "None");
        assertSuccess("3", result);
    }
    // padding

    // pads left with character
    @Test public void test18PadsLeftWithCharacter() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::padLeft("42", 5, '0');
              }
            }
            """, "None");
        assertSuccess("00042", result);
    }

    // pads right with character
    @Test public void test19PadsRightWithCharacter() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::padRight("hi", 5, '.');
              }
            }
            """, "None");
        assertSuccess("hi...", result);
    }

    // repeats string
    @Test public void test20RepeatsString() {
        var result = run("""

            import { onion.Strings; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Strings::repeat("ab", 3);
              }
            }
            """, "None");
        assertSuccess("ababab", result);
    }
}
