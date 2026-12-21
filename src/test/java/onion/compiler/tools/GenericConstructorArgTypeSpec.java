package onion.compiler.tools;

import org.junit.Test;

/**
 * A generic constructor checks its arguments under the type-argument
 * substitution (issue #263): `new Box[String](aStringBuilder)` is a type error,
 * not a compile-through that ClassCastExceptions at runtime. Valid calls
 * (matching, supertype, boxing, nested generics) still work.
 */
public class GenericConstructorArgTypeSpec extends ShellTest {
    private static final String box = "class Box[T] { val value: T\npublic: def this(v: T) { this.value = v }\n def get(): T = value }\n";

    // rejects an argument incompatible with the type argument
    @Test public void test1RejectsAnArgumentIncompatibleWithTheTypeArgument() {
        assertFailure(-1, run(box + "def main(args: String[]): void { val sb = new java.lang.StringBuilder()\n val b: Box[String] = new Box[String](sb) }", "None"));
    }

    // accepts a matching argument
    @Test public void test2AcceptsAMatchingArgument() {
        assertSuccess("HI", run(box + "def main(args: String[]): String { return new Box[String](\"hi\").get().toUpperCase() }", "None"));
    }

    // accepts a supertype type argument
    @Test public void test3AcceptsASupertypeTypeArgument() {
        assertSuccess(2, run(box + "def main(args: String[]): Int { val b = new Box[java.lang.CharSequence](new java.lang.StringBuilder(\"hi\"))\n return b.get().length() }", "None"));
    }

    // boxes a primitive argument for a wrapper type argument
    @Test public void test4BoxesAPrimitiveArgumentForAWrapperTypeArgument() {
        assertSuccess(100, run(box + "def main(args: String[]): Int { return new Box[Integer](99).get() + 1 }", "None"));
    }

    // accepts a nested generic argument
    @Test public void test5AcceptsANestedGenericArgument() {
        assertSuccess(2, run(box + "def main(args: String[]): Int { return new Box[List[String]]([\"a\", \"b\"]).get().size() }", "None"));
    }
}
