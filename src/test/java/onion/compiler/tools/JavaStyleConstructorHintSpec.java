package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style constructor declaration -- `public ClassName(...) { }`, named after the
 * class instead of using `def this`. `public`/`private`/`protected` are real keywords
 * (access-section markers), so the parser consumes the modifier and then trips on the
 * class name, expecting `:` -- never mentioning `def this`. Without a modifier the bare
 * `ClassName(...) { }` trips at the class-name identifier itself, expecting a member
 * declarator (`def`, `val`, `var`, ...).
 */
public class JavaStyleConstructorHintSpec extends ShellTest {
    // Java-style constructor declaration

    // hints at `def this` for `public ClassName(...) { }`
    @Test public void test1HintsAtDefThisForPublicClassName() {
        var msgs = messages("""

            class Point {
              val x: Int
              val y: Int
            public:
              public Point(x: Int, y: Int) {
                this.x = x
                this.y = y
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def this`, got: " + msgs, msgs.contains("def this"));
    }

    // hints at `def this` for a no-arg `private ClassName() { }`
    @Test public void test2HintsAtDefThisForANoArgPrivateClassName() {
        var msgs = messages("""

            class Point {
              val x: Int
            private:
              private Point() {
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def this`, got: " + msgs, msgs.contains("def this"));
    }

    // hints at `def this` for a bare `ClassName(...) { }` with no modifier
    @Test public void test3HintsAtDefThisForABareClassNameWithNoModifier() {
        var msgs = messages("""

            class Point {
              val x: Int
              val y: Int
            public:
              Point(x: Int, y: Int) {
                this.x = x
                this.y = y
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def this`, got: " + msgs, msgs.contains("def this"));
    }

    // does not fire for the correct `def this` form
    @Test public void test4DoesNotFireForTheCorrectDefThisForm() {
        var msgs = messages("""

            class Point {
              val x: Int
              val y: Int
            public:
              def this(x: Int, y: Int) {
                this.x = x
                this.y = y
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `def this` form, got: " + msgs, msgs.isEmpty());
    }
}
