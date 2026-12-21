package onion.compiler.tools;

import org.junit.Test;

public class GenericsBridgeSpec extends ShellTest {
    // Generics bridge methods

    // dispatches through a generic superclass reference
    @Test public void test1DispatchesThroughAGenericSuperclassReference() {
        var result = run("""

            class Base[T extends Object] {
            public:
              def get(x: T): T {
                return x
              }
            }

            class Sub extends Base[String] {
            public:
              def get(x: String): String {
                return x + "!"
              }

              static def main(args: String[]): String {
                val b: Base[String] = new Sub
                return b.get("a")
              }
            }
            """, "Bridge.on");
        assertSuccess("a!", result);
    }

    // substitutes extends-clause type arguments for inherited members
    @Test public void test2SubstitutesExtendsClauseTypeArgumentsForInheritedMembers() {
        var result = run("""

            class Box[T extends Object] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def get(): T { return this.item }
            }

            class StringBox(s: String) extends Box[String](s) {
            public:
              def shout(): String { return this.get().toUpperCase() }

              static def main(args: String[]): String {
                return new StringBox("hi").shout()
              }
            }
            """, "InheritedSubstitution.on");
        assertSuccess("HI", result);
    }
}
