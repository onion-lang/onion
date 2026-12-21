package onion.compiler.tools;

import org.junit.Test;

/**
 * A trailing lambda's parameter list is never parenthesized (`{ k, v => ... }`,
 * not `{ (k, v) => ... }`) — that's valid only for the non-trailing `(x) -> body`
 * form. Writing parens in the trailing-block form is a common slip since both
 * forms are documented side by side; the parser should name the mistake instead
 * of just dumping the raw expected-token list at the `{`.
 */
public class TrailingLambdaParenHintSpec extends ShellTest {
    // trailing lambda with parenthesized params

    // hints at the unparenthesized form for a two-arg lambda
    @Test public void test1HintsAtTheUnparenthesizedFormForATwoArgLambda() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val m: Map[String, Int] = ["a": 1]
                val r = m.filter { (k, v) -> v > 0 }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint naming the unparenthesized form, got: " + msgs, msgs.contains("k, v ->"));
    }

    // hints at the unparenthesized form for a single-arg lambda
    @Test public void test2HintsAtTheUnparenthesizedFormForASingleArgLambda() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3]
                val r = xs.map { (x) -> x * 2 }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint naming the unparenthesized form, got: " + msgs, msgs.contains("x ->"));
    }

    // names the arrow when a trailing lambda still uses the old `=>`
    @Test public void test3NamesTheArrowWhenATrailingLambdaStillUsesTheOld() {
        // `=>` is no longer a token, so `{ x => ... }` fails at the `{` with an
        // expected-token dump that never mentions the arrow -- the one thing that is wrong.
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3].filter { x => x > 1 }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the arrow hint, got: " + msgs, msgs.contains("->"));
        org.junit.Assert.assertTrue("expected the hint to name the old arrow, got: " + msgs, msgs.contains("=>"));
    }

    // prefers the arrow hint over the paren hint when both mistakes are present
    @Test public void test4PrefersTheArrowHintOverTheParenHintWhenBothMistakesArePresent() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val xs = [1, 2, 3].map { (x) => x * 2 }
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the arrow hint first, got: " + msgs, msgs.contains("=>"));
    }

    // hints at the unparenthesized form for a bare (unqualified) call
    @Test public void test5HintsAtTheUnparenthesizedFormForABareUnqualifiedCall() {
        var msgs = messages("""

            class Main {
            public:
              static def once(f: Function1[Int, Int]): Int = f.call(1)
              static def main(args: String[]): Int {
                val r = once { (x) -> x + 1 }
                return r
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint naming the unparenthesized form, got: " + msgs, msgs.contains("x ->"));
    }

    // names the arrow when a bare call's trailing lambda uses the old `=>`
    @Test public void test6NamesTheArrowWhenABareCallSTrailingLambdaUsesTheOld() {
        var msgs = messages("""

            class Main {
            public:
              static def once(f: Function1[Int, Int]): Int = f.call(1)
              static def main(args: String[]): Int {
                val r = once { x => x + 1 }
                return r
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the arrow hint, got: " + msgs, msgs.contains("->"));
        org.junit.Assert.assertTrue("expected the hint to name the old arrow, got: " + msgs, msgs.contains("=>"));
    }

    // hints at the unparenthesized form for a parenless static call
    @Test public void test7HintsAtTheUnparenthesizedFormForAParenlessStaticCall() {
        var msgs = messages("""

            class Helper {
            public:
              static def twice(f: Function1[Int, Int]): Int = f.call(f.call(1))
            }
            class Main {
            public:
              static def main(args: String[]): Int {
                return Helper::twice { (x) -> x + 1 }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint naming the unparenthesized form, got: " + msgs, msgs.contains("x ->"));
    }

    // names the arrow when a parenless static call's trailing lambda uses the old `=>`
    @Test public void test8NamesTheArrowWhenAParenlessStaticCallSTrailingLambdaUsesTheOld() {
        var msgs = messages("""

            class Helper {
            public:
              static def twice(f: Function1[Int, Int]): Int = f.call(f.call(1))
            }
            class Main {
            public:
              static def main(args: String[]): Int {
                return Helper::twice { x => x + 1 }
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the arrow hint, got: " + msgs, msgs.contains("->"));
        org.junit.Assert.assertTrue("expected the hint to name the old arrow, got: " + msgs, msgs.contains("=>"));
    }

    // does not add the hint for an unrelated unexpected brace
    @Test public void test9DoesNotAddTheHintForAnUnrelatedUnexpectedBrace() {
        var msgs = messages("""

            class Main {
            public:
              static def main(args: String[]): Int {
                val x = 1 {
                return 0
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("did not expect the lambda hint here, got: " + msgs, msgs.contains("->"));
    }
}
