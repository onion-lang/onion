package onion.compiler.tools;

import org.junit.Test;

// #3043: `k()` on a function-valued static field (a top-level val, or a
// `static var`) was E0005 inside a top-level `def` or `static def`.
public class StaticContextCallableValueSpec extends ShellTest {

    // calls a top-level function-valued val from a top-level def
    @Test public void test1CallsATopLevelFunctionValuedValFromATopLevelDef() {
        var src = """

            val k: () -> Int = () -> 5
            def h(): Int { return k() }
            def main(args: String[]): Int { return h() }
            """;
        assertSuccess(5, run(src, "None"));
    }

    // calls a static function-valued var from a static def
    @Test public void test2CallsAStaticFunctionValuedVarFromAStaticDef() {
        var src = """

            class C {
            public:
              static var g: (Int) -> Int = (x: Int) -> x + 1
              static def run(): Int = g(41)
            }
            def main(args: String[]): Int { return C::run() }
            """;
        assertSuccess(42, run(src, "None"));
    }

    // still rejects an instance function-valued field from a static def
    @Test public void test3StillRejectsAnInstanceFunctionValuedFieldFromAStaticDef() {
        var src = """

            class C {
            public:
              var g: (Int) -> Int = (x: Int) -> x + 1
              static def run(): Int = g(41)
            }
            def main(args: String[]): Int { return C::run() }
            """;
        assertFailure(-1, run(src, "None"));
    }
}
