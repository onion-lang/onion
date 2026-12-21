package onion.compiler.tools;

import org.junit.Test;

/**
 * A JS/TS-style `constructor(...) { }` method, named after the JavaScript/TypeScript
 * convention instead of using `def this`. `constructor` is an ordinary identifier in
 * Onion (not a reserved word), so the parser trips right at it, expecting a member
 * declarator (`def`, `val`, `var`, ...) -- the generic dump never mentions `def this`.
 */
public class JsStyleConstructorHintSpec extends ShellTest {
    // JS/TS-style constructor method

    // hints at `def this` for `constructor(...) { }`
    @Test public void test1HintsAtDefThisForConstructor() {
        var msgs = messages("""

            class Point {
              val x: Int
              val y: Int
            public:
              constructor(x: Int, y: Int) {
                this.x = x
                this.y = y
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def this`, got: " + msgs, msgs.contains("def this"));
    }

    // hints at `def this` for a no-arg `constructor() { }`
    @Test public void test2HintsAtDefThisForANoArgConstructor() {
        var msgs = messages("""

            class Point {
              val x: Int
            private:
              constructor() {
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `def this`, got: " + msgs, msgs.contains("def this"));
    }

    // does not fire for the correct `def this` form
    @Test public void test3DoesNotFireForTheCorrectDefThisForm() {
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

    // does not fire for a method that merely calls something named `constructor`
    @Test public void test4DoesNotFireForAMethodThatMerelyCallsSomethingNamedConstructor() {
        var msgs = messages("""

            class Point {
            public:
              def this() {
                val constructor = 1
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("unexpected constructor hint, got: " + msgs, msgs.contains("def this(...) { ... }`, not `constructor"));
    }
}
