package onion.compiler.tools;

import org.junit.Test;

public class OverrideCheckSpec extends ShellTest {
    // override keyword target checking (issue #268)

    // rejects an override method that overrides nothing
    @Test public void test1RejectsAnOverrideMethodThatOverridesNothing() {
        var result = run("""

            class Base {
            public:
              def foo(): Int { return 1 }
            }
            class Derived extends Base {
            public:
              override def bar(): Int { return 2 }
            }
            class Main {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            \s\s\s\s\s\s\s\s\
            """, "OverrideNothing.on");
        assertFailure(-1, result);
    }

    // rejects an override method whose arity does not match any base method
    @Test public void test2RejectsAnOverrideMethodWhoseArityDoesNotMatchAnyBaseMethod() {
        var result = run("""

            class Base {
            public:
              def foo(x: Int): Int { return x }
            }
            class Derived extends Base {
            public:
              override def foo(): Int { return 0 }
            }
            class Main {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            \s\s\s\s\s\s\s\s\
            """, "OverrideWrongArity.on");
        assertFailure(-1, result);
    }

    // accepts a real override of a base class method
    @Test public void test3AcceptsARealOverrideOfABaseClassMethod() {
        var result = run("""

            class Base {
            public:
              def foo(): Int { return 1 }
            }
            class Derived extends Base {
            public:
              override def foo(): Int { return 2 }
            }
            class Main {
            public:
              static def main(args: String[]): Int { return new Derived().foo() }
            }
            \s\s\s\s\s\s\s\s\
            """, "OverrideBase.on");
        assertSuccess(2, result);
    }

    // accepts a real override of an interface method
    @Test public void test4AcceptsARealOverrideOfAnInterfaceMethod() {
        var result = run("""

            interface Greeter {
              def greet(): String
            }
            class Hello conforms Greeter {
            public:
              override def greet(): String { return "hi" }
            }
            class Main {
            public:
              static def main(args: String[]): String { return (new Hello() as Greeter).greet() }
            }
            \s\s\s\s\s\s\s\s\
            """, "OverrideInterface.on");
        assertSuccess("hi", result);
    }

    // accepts an override of a generic interface method specialized to a primitive
    @Test public void test5AcceptsAnOverrideOfAGenericInterfaceMethodSpecializedToAPrimitive() {
        var result = run("""

            interface Box[T] {
              def get(): T
            }
            class IntBox conforms Box[Int] {
            public:
              override def get(): Int { return 42 }
            }
            class Main {
            public:
              static def main(args: String[]): Int { return (new IntBox() as Box[Int]).get() }
            }
            \s\s\s\s\s\s\s\s\
            """, "OverrideGeneric.on");
        assertSuccess(42, result);
    }

    // accepts an override of java.lang.Object.toString
    @Test public void test6AcceptsAnOverrideOfJavaLangObjectToString() {
        var result = run("""

            class Thing {
            public:
              override def toString(): String { return "thing" }
            }
            class Main {
            public:
              static def main(args: String[]): String { return new Thing().toString() }
            }
            \s\s\s\s\s\s\s\s\
            """, "OverrideToString.on");
        assertSuccess("thing", result);
    }
}
