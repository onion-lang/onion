package onion.compiler.tools;

import org.junit.Test;

/** `-c` and `+c` on a Char are Ints, as in Java (#2318). */
public class CharUnaryMinusSpec extends ShellTest {
    // unary operators on Char

    // negates to an Int that can be boxed
    @Test public void test1NegatesToAnIntThatCanBeBoxed() {
        var r = run("""
            def main(args: String[]): Int {
              val c: Char = 'a'
              val o: Object = -c
              val s = "x" + -c
              if s == "x-97" { return (o as Int) }
              return 0
            }\
            """, "None");
        assertSuccess(-97, r);
    }

    // keeps +c an Int
    @Test public void test2KeepsCAnInt() {
        var r = run("""
            def main(args: String[]): Int {
              val c: Char = 'a'
              val i: Int = +c
              return i
            }\
            """, "None");
        assertSuccess(97, r);
    }
}
