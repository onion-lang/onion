package onion.compiler.tools;

import org.junit.Test;

/** `null` never fills a primitive method parameter, so it picks the overload it can (#2876),
  * as `new K(null)` does. A lone primitive overload still resolves, then reports E0000. */
public class MethodNullPrimitiveOverloadSpec extends ShellTest {
    private static final String cls = """

            class K {
            public:
              def this { }
              def f(n: Int): String = "I"
              def f(s: String?): String = "S"
              static def g(n: Int): String = "I"
              static def g(s: String?): String = "S"
            }
            \s\s\s\s\
            """;
    // null against an Int overload and a String? overload

    // instance call picks the String? overload
    @Test public void test1InstanceCallPicksTheStringOverload() {
        var src = cls + "\ndef main(args: String[]): Int { IO::println(new K().f(null)); return 0 }\n";
        assertSuccess(0, run(src, "None"));
    }

    // static call picks the String? overload
    @Test public void test2StaticCallPicksTheStringOverload() {
        var src = cls + "\ndef main(args: String[]): Int { IO::println(K::g(null)); return 0 }\n";
        assertSuccess(0, run(src, "None"));
    }

    // a lone Int overload is still a compile error
    @Test public void test3ALoneIntOverloadIsStillACompileError() {
        var src = """

            class L {
            public:
              def this { }
              def f(n: Int): String = "I"
            }
            def main(args: String[]): Int { IO::println(new L().f(null)); return 0 }
            \s\s\s\s\s\s\s\s\
            """;
        assertFailure(-1, run(src, "None"));
    }

    // an Int argument still takes the Int overload
    @Test public void test4AnIntArgumentStillTakesTheIntOverload() {
        var src = cls + "\ndef main(args: String[]): Int { IO::println(new K().f(1)); return 0 }\n";
        assertSuccess(0, run(src, "None"));
    }
}
