package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style `class A implements I { ... }` declaration. `implements` is not
 * a keyword in Onion (interfaces are named with `conforms`) -- it lexes as a
 * plain identifier, so `class Person` alone (with no `extends`/`conforms`/`{`)
 * is already a complete, body-less class declaration, and `implements Greeter`
 * is read as the start of a *new* top-level statement: a bare reference to the
 * identifier `implements`, followed by `Greeter`, where only a statement
 * terminator is valid. The parser trips several tokens past the actual
 * mistake and the expected-token dump never mentions `conforms`.
 */
public class JavaStyleImplementsHintSpec extends ShellTest {
    // Java-style `implements` declaration

    // hints at `conforms` for `class Person implements Greeter { ... }`
    @Test public void test1HintsAtConformsForClassPersonImplementsGreeter() {
        var msgs = messages("""

            interface Greeter { def greet(): String }
            class Person implements Greeter {
            public:
              def this {}
              def greet(): String = "hi"
            }
            class Test {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `class Person conforms Greeter`, got: " + msgs, msgs.contains("class Person conforms Greeter"));
    }

    // hints at `conforms` when combined with `extends`
    @Test public void test2HintsAtConformsWhenCombinedWithExtends() {
        var msgs = messages("""

            interface Greeter { def greet(): String }
            class Animal { public: def this {} }
            class Dog extends Animal implements Greeter {
            public:
              def this {}
              def greet(): String = "woof"
            }
            class Test {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `conforms Greeter`, got: " + msgs, msgs.contains("conforms Greeter"));
    }

    // hints with multiple interfaces, `implements A, B`
    @Test public void test3HintsWithMultipleInterfacesImplementsAB() {
        var msgs = messages("""

            interface Greeter { def greet(): String }
            interface Named { def name(): String }
            class Person implements Greeter, Named {
            public:
              def this {}
              def greet(): String = "hi"
              def name(): String = "p"
            }
            class Test {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `conforms Greeter, Named`, got: " + msgs, msgs.contains("conforms Greeter, Named"));
    }

    // does not fire for the correct `conforms` form
    @Test public void test4DoesNotFireForTheCorrectConformsForm() {
        var msgs = messages("""

            interface Greeter { def greet(): String }
            class Person conforms Greeter {
            public:
              def this {}
              def greet(): String = "hi"
            }
            class Test {
            public:
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `conforms` form, got: " + msgs, msgs.isEmpty());
    }
}
