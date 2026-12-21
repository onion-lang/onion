package onion.compiler.tools;

import org.junit.Test;

public class GenericsInterfaceBridgeSpec extends ShellTest {
    // Generics interface bridge methods

    // dispatches through a generic interface reference
    @Test public void test1DispatchesThroughAGenericInterfaceReference() {
        var result = run("""

            interface I[T extends Object] {
              def get(x: T): T
            }

            class Impl conforms I[String] {
            public:
              def get(x: String): String {
                return x + "!"
              }

              static def main(args: String[]): String {
                val i: I[String] = new Impl
                return i.get("a")
              }
            }
            """, "InterfaceBridge.on");
        assertSuccess("a!", result);
    }

    // bridges a `T?` parameter implemented as `String?` (#2719)
    @Test public void test2BridgesATParameterImplementedAsString2719() {
        var result = run("""

            interface I[T] {
              def g(x: T?): String
            }

            class Impl conforms I[String] {
            public:
              def g(x: String?): String {
                return "got " + x
              }

              static def main(args: String[]): String {
                val i: I[String] = new Impl
                return i.g("a")
              }
            }
            """, "NullableBridge.on");
        assertSuccess("got a", result);
    }
}
