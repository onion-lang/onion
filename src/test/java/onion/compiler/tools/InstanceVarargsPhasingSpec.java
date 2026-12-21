package onion.compiler.tools;

import org.junit.Test;

/**
 * #2859: an instance call takes a fixed-arity overload over a varargs one, as Java does.
 * Varargs are only considered when no fixed-arity overload applies, so `pb.command()` is the
 * zero-argument getter, not `command(String...)`.
 */
public class InstanceVarargsPhasingSpec extends ShellTest {
    // instance calls and varargs overloads (#2859)

    // picks ProcessBuilder.command() over command(String...) with no argument
    @Test public void test1PicksProcessBuilderCommandOverCommandStringWithNoArgument() {
        var result = run("""

            import { java.util.* }
            class Test {
            public:
              static def main(args: String[]): Int {
                val l: List[String] = new ArrayList[String]()
                l.add("echo")
                val pb = new java.lang.ProcessBuilder(l)
                val c: List[String] = pb.command()
                return c.size() + new java.lang.ProcessBuilder("echo", "x").command().size() * 10
              }
            }
            """, "PbCommand.on");
        assertSuccess(21, result);
    }

    // picks an Onion getter m() over m(xs: String...)
    @Test public void test2PicksAnOnionGetterMOverMXsString() {
        var result = run("""

            class V {
            public:
              def m(): String = "getter"
              def m(xs: String...): V = this
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val v = new V
                val s: String = v.m()
                return s
              }
            }
            """, "GetterOverVarargs.on");
        assertSuccess("getter", result);
    }

    // picks m(Object) over m(String...) for one argument, as Java does
    @Test public void test3PicksMObjectOverMStringForOneArgumentAsJavaDoes() {
        var result = run("""

            class V {
            public:
              def m(o: Object): String = "object"
              def m(xs: String...): String = "varargs"
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new V().m("a")
              }
            }
            """, "ObjectOverVarargs.on");
        assertSuccess("object", result);
    }

    // still calls the varargs overload when no fixed-arity one applies
    @Test public void test4StillCallsTheVarargsOverloadWhenNoFixedArityOneApplies() {
        var result = run("""

            class V {
            public:
              def m(): String = "getter"
              def m(xs: String...): String = "varargs" + xs.length
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val v = new V
                return v.m("a", "b") + "," + v.m("a")
              }
            }
            """, "VarargsStillWorks.on");
        assertSuccess("varargs2,varargs1", result);
    }
}
