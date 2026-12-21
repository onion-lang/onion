package onion.compiler.tools;

import org.junit.Test;

/**
 * Constructor default parameter values: omitted positional arguments fill
 * from declared defaults, alone or combined with named arguments.
 */
public class ConstructorDefaultArgsSpec extends ShellTest {
    // Constructor default arguments

    // fills all defaults for new C()
    @Test public void test1FillsAllDefaultsForNewC() {
        var result = run("""

            class Conf {
              val host: String
              val port: Int
            public:
              def this(host: String = "localhost", port: Int = 8080) {
                this.host = host
                this.port = port
              }
              def show(): String { return this.host + ":" + this.port }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new Conf().show()
              }
            }
            """, "CtorAllDefaults.on");
        assertSuccess("localhost:8080", result);
    }

    // combines named arguments with defaults
    @Test public void test2CombinesNamedArgumentsWithDefaults() {
        var result = run("""

            class Conf {
              val host: String
              val port: Int
            public:
              def this(host: String = "localhost", port: Int = 8080) {
                this.host = host
                this.port = port
              }
              def show(): String { return this.host + ":" + this.port }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new Conf(port = 9090).show() + "/" + new Conf("h").show()
              }
            }
            """, "CtorNamedDefaults.on");
        assertSuccess("localhost:9090/h:8080", result);
    }

    // still rejects missing required arguments
    @Test public void test3StillRejectsMissingRequiredArguments() {
        var result = run("""

            class C {
              val a: Int
              val b: Int
            public:
              def this(a: Int, b: Int = 2) { this.a = a; this.b = b }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val c = new C()
                return "no"
              }
            }
            """, "CtorMissingRequired.on");
        assertFailure(-1, result);
    }
}
