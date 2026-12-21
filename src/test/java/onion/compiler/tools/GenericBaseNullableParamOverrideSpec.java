package onion.compiler.tools;

import org.junit.Test;

/** `override def f(k: Int, ...)` over a generic base's `f(k: Int?, ...)` is E0068, as for a
 *  non-generic base, and an unmarked own `f(k: Int, ...)` stays an overload (#3229). */
public class GenericBaseNullableParamOverrideSpec extends ShellTest {
    private static final String base = """
            class Base[T] {
            public:
              def this {}
              def f(k: Int?, t: T): String = "Base"
            }
            """;
    // an own Int parameter over a generic base's Int? parameter

    // is rejected when marked override
    @Test public void test1IsRejectedWhenMarkedOverride() {
        var r = run(base + """
            class Up extends Base[String] {
            public:
              def this {}
              override def f(k: Int, t: String): String = "Up"
            }
            def main(args: String[]): Int { return 0 }\
            """, "None");
        assertFailure(-1, r);
    }

    // runs the base method for a null through the base when not marked override
    @Test public void test2RunsTheBaseMethodForANullThroughTheBaseWhenNotMarkedOverride() {
        var r = run(base + """
            class Up extends Base[String] {
            public:
              def this {}
              def f(k: Int, t: String): String = "Up"
            }
            def main(args: String[]): Int {
              val b: Base[String] = new Up()
              return b.f(null, "x").length()
            }\
            """, "None");
        assertSuccess(4, r);
    }
}
