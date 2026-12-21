package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style method declaration -- `public void method() { }` -- with the return type
 * before the name instead of using `def`. `public`/`private`/`protected` are access-*section*
 * markers that only ever appear as `public:`, immediately followed by a colon; the parser
 * consumes the modifier and then trips on the return-type identifier that follows, expecting
 * `:` -- never mentioning `def` or the return type's actual position after the method name.
 */
public class JavaStyleMethodHintSpec extends ShellTest {
    // Java-style method declaration

    // hints at `def` for `public void method() { }` with no preceding section
    @Test public void test1HintsAtDefForPublicVoidMethodWithNoPrecedingSection() {
        var msgs = messages("""

            class Point {
              val x: Int
              public void method() {
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def`, got: " + msgs, msgs.contains("def"));
    }

    // hints at `def` for `private String getName() { }` inside a `public:` section
    @Test public void test2HintsAtDefForPrivateStringGetNameInsideAPublicSection() {
        var msgs = messages("""

            class Point {
              val name: String
            public:
              private String getName() {
                return name
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def`, got: " + msgs, msgs.contains("def"));
    }

    // does not fire for the correct `def` form
    @Test public void test3DoesNotFireForTheCorrectDefForm() {
        var msgs = messages("""

            class Point {
              val x: Int
            public:
              def method(): void {
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `def` form, got: " + msgs, msgs.isEmpty());
    }

    // hints at `def` for `void greet(name: String) { }` with no access modifier at all
    @Test public void test4HintsAtDefForVoidGreetNameStringWithNoAccessModifierAtAll() {
        var msgs = messages("""

            class Greeter {
            public:
              def this { }
              void greet(name: String) {
                IO::println(name)
              }
            }
            """, "test.on", 10, "\n");
        // "def" alone is too weak here: the raw member-declarator expected-token
        // dump for this shape ("abstract", "def", "final", ...) already contains
        // the literal word, so a hint-specific phrase is required to prove the
        // hint actually fired rather than trivially matching that dump. The hint
        // message is bilingual, but its `def method(): void { ... }` code example
        // is a literal, locale-invariant substring in both bundles.
        org.junit.Assert.assertTrue("expected the java-style-method hint, got: " + msgs, msgs.contains("def method(): void { ... }"));
    }

    // does not fire for the single-identifier Java-style constructor mistake
    @Test public void test5DoesNotFireForTheSingleIdentifierJavaStyleConstructorMistake() {
        var msgs = messages("""

            class Point {
              val x: Int
            public:
              public Point(x: Int) {
                this.x = x
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the constructor hint, got: " + msgs, msgs.contains("def this"));
    }
}
