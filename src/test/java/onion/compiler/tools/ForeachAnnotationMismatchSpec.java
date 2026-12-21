package onion.compiler.tools;

import org.junit.Test;

public class ForeachAnnotationMismatchSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String body) {
        return run("""

            class Test {
            public:
              static def main(args: String[]): Int {
            $body
                return 0
              }
            }
            """.replace("$body", body), "None");
    }
    // an annotated foreach variable must relate to the element type (#2946)

    // rejects Int over String[] at compile time
    @Test public void test1RejectsIntOverStringAtCompileTime() {
        assertFailure(-1, run("    val xs: String[] = new String[2]\n    foreach a: Int in xs { IO::println(a) }"));
    }

    // rejects Int over List[String] at compile time
    @Test public void test2RejectsIntOverListStringAtCompileTime() {
        assertFailure(-1, run("    val xs: List[String] = [\"a\", \"b\"]\n    foreach a: Int in xs { IO::println(a) }"));
    }

    // still accepts boxing (Int over List[Int])
    @Test public void test3StillAcceptsBoxingIntOverListInt() {
        assertSuccess(0, run("""
                val boxed: List[Int] = [1, 2]
                foreach b: Int in boxed { IO::println(b) }\
            """));
    }

    // still accepts a checked narrowing (String over List[Object])
    @Test public void test4StillAcceptsACheckedNarrowingStringOverListObject() {
        assertSuccess(0, run("""
                val objs: List[Object] = ["x"]
                foreach s: String in objs { IO::println(s) }\
            """));
    }
    // The annotation follows the relation `as` uses: unbox then widen, and a cast
    // between an interface and a non-final class, both still compile.

    // still accepts a widening over a range (Long over 1..3)
    @Test public void test5StillAcceptsAWideningOverARangeLongOver13() {
        assertSuccess(0, run("    foreach i: Long in 1..3 { IO::println(i) }"));
    }

    // still accepts a widening over boxed elements (Double over List[Int])
    @Test public void test6StillAcceptsAWideningOverBoxedElementsDoubleOverListInt() {
        assertSuccess(0, run("""
                val ints: List[Int] = [1, 2]
                foreach d: Double in ints { IO::println(d) }\
            """));
    }

    // still accepts an interface over a non-final class (Runnable over List[Base])
    @Test public void test7StillAcceptsAnInterfaceOverANonFinalClassRunnableOverListBase() {
        var result = run("""

            class Base { public: def this {} }
            class Sub extends Base conforms Runnable { public: def this {} def run(): void { IO::println("run") } }
            class Test {
            public:
              static def main(args: String[]): Int {
                val lb: List[Base] = [new Sub()]
                foreach r: Runnable in lb { r.run() }
                val lr: List[Runnable] = [new Sub()]
                foreach b: Base in lr { IO::println("base") }
                return 0
              }
            }
            """, "None");
        assertSuccess(0, result);
    }

    // rejects a final class with an unrelated element type (String over List[Int])
    @Test public void test8RejectsAFinalClassWithAnUnrelatedElementTypeStringOverListInt() {
        assertFailure(-1, run("    val ints: List[Int] = [1]\n    foreach s: String in ints { IO::println(s) }"));
    }
}
