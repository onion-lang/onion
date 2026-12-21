package onion.compiler.tools;

import org.junit.Test;

/** A subclass that fixes a generic superclass's type parameter inherits the superclass's
  * implementation of a generic interface method; E0037 must not ask for a redundant override. */
public class InheritedGenericImplementationSpec extends ShellTest {

    // accepts a subclass that inherits an interface method implemented by a generic superclass
    @Test public void test1AcceptsASubclassThatInheritsAnInterfaceMethodImplementedByAGenericSuperclass() {
        var result = run("""

            interface Foo[T] {
              def apply(x: T): T
            }
            class Base[T] conforms Foo[T] {
            public:
              def apply(x: T): T = x
            }
            class Concrete extends Base[String] {
            }
            static def main(args: String[]): void {
              val c: Concrete = new Concrete()
              IO::println(c.apply("hi"))
            }
            \s\s\s\s\s\s\
            """, "None");
        org.junit.Assert.assertTrue(result.succeeded());
    }

    // still reports E0037 when the superclass implementation has a different parameter type
    @Test public void test2StillReportsE0037WhenTheSuperclassImplementationHasADifferentParameterType() {
        var result = run("""

            interface Foo[T] {
              def apply(x: T): T
            }
            class Base[T] {
            public:
              def apply(x: T): T = x
            }
            class Concrete extends Base[Int] conforms Foo[String] {
            }
            static def main(args: String[]): void { }
            \s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
    }
}
