package onion.compiler.tools;

import org.junit.Test;

/**
 * The |> pipeline operator injects the left value as the first argument of
 * the call on the right: e |> f is f(e), e |> f(a) is f(e, a), and a newline
 * before |> continues the pipeline (one stage per line).
 */
public class PipelineOperatorSpec extends ShellTest {
    // |> pipeline

    // pipes into a bare function name and chains
    @Test public void test1PipesIntoABareFunctionNameAndChains() {
        var result = run("""

            def double(x: Int): Int = x * 2
            IO::println(5 |> double |> double)
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // injects as the first argument of a call with arguments
    @Test public void test2InjectsAsTheFirstArgumentOfACallWithArguments() {
        var result = run("""

            class Test {
            public:
              static def add(x: Int, y: Int): Int = x + y
              static def main(args: String[]): Int = 5 |> add(3)
            }
            """, "None");
        assertSuccess(8, result);
    }

    // continues across newlines (one stage per line)
    @Test public void test3ContinuesAcrossNewlinesOneStagePerLine() {
        var result = run("""

            class Test {
            public:
              static def trimmed(s: String): String = s.trim()
              static def exclaim(s: String): String = s + "!"
              static def main(args: String[]): String {
                return "  hi  "
                  |> trimmed
                  |> exclaim
              }
            }
            """, "None");
        assertSuccess("hi!", result);
    }

    // mixes with method chains and keeps | and || intact
    @Test public void test4MixesWithMethodChainsAndKeepsAndIntact() {
        var result = run("""

            class Test {
            public:
              static def size(xs: List[Integer]): Int = xs.size
              static def main(args: String[]): Int {
                val bits = 5 | 2
                val n = [3, 1, 4].filter { x -> x > 1 } |> size
                return bits + n
              }
            }
            """, "None");
        assertSuccess(9, result);
    }
}
