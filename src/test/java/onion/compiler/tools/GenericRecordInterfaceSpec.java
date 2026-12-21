package onion.compiler.tools;

import org.junit.Test;

/**
 * A generic record may implement a generic interface parameterized by the
 * record's own type variable (`record Foo[T](v: T) conforms Bar[T]`). The record's
 * type parameters must be in scope while its supertypes are resolved — a
 * generic class already worked, but a generic record used to fail with E0003
 * ("type Bar[T] not found") because its supertype clause was resolved outside
 * the type-parameter scope.
 */
public class GenericRecordInterfaceSpec extends ShellTest {
    // a generic record implements a generic interface

    // resolves the generic supertype and dispatches through it
    @Test public void test1ResolvesTheGenericSupertypeAndDispatchesThroughIt() {
        var result = run("""

             interface Bar[T] {
               def get(): T
             }
             record Foo[T](v: T) conforms Bar[T] {
             public:
               def get(): T = v()
             }
             static def main(args: String[]): String {
               val b: Bar[String] = new Foo[String]("hi")
               return b.get()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hi", result);
    }

    // still allows a generic record to implement a non-generic interface
    @Test public void test2StillAllowsAGenericRecordToImplementANonGenericInterface() {
        var result = run("""

             interface Named { def label(): String }
             record Foo[T](v: T) conforms Named {
             public:
               def label(): String = "foo"
             }
             static def main(args: String[]): String {
               return (new Foo[String]("x")).label()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("foo", result);
    }
}
