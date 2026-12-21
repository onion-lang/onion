package onion.compiler.tools;

import org.junit.Test;

/**
 * `Rand::choice`/`shuffle`/`sample` take a `List`, and a list of primitives
 * works: an `Int` boxes into the element type, so `[1, 2, 3]` is a
 * `List[Integer]` the generic signature accepts.
 *
 * This replaces the primitive-array overloads (`int[]`, `long[]`, `double[]`,
 * `boolean[]`), which existed only because a primitive array is not
 * assignment-compatible with the generic `T[]` on the JVM. With the stdlib
 * exposing lists, one generic signature covers every element type.
 */
public class RandPrimitiveListSpec extends ShellTest {

    // shuffles a list of Int into a list of the same size
    @Test public void test1ShufflesAListOfIntIntoAListOfTheSameSize() {
        var result = run("""

             static def main(args: String[]): Int {
               return Rand::shuffle([1, 2, 3]).size
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }

    // picks an element from a list of Int
    @Test public void test2PicksAnElementFromAListOfInt() {
        var result = run("""

             static def main(args: String[]): Int {
               return Rand::choice([7, 7, 7])
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(7, result);
    }

    // samples n elements from a list of Double
    @Test public void test3SamplesNElementsFromAListOfDouble() {
        var result = run("""

             static def main(args: String[]): Int {
               return Rand::sample([1.5, 2.5, 3.5, 4.5], 2).size
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }

    // shuffles a list of Long
    @Test public void test4ShufflesAListOfLong() {
        var result = run("""

             static def main(args: String[]): Int {
               return Rand::shuffle([1L, 2L]).size
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(2, result);
    }

    // picks from a list of Boolean
    @Test public void test5PicksFromAListOfBoolean() {
        var result = run("""

             static def main(args: String[]): Boolean {
               return Rand::choice([true, true])
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(true, result);
    }

    // shuffles a list of String
    @Test public void test6ShufflesAListOfString() {
        var result = run("""

             static def main(args: String[]): Int {
               return Rand::shuffle(["a", "b", "c"]).size
             }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(3, result);
    }
}
