package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style field or local-variable declaration -- `String name;` or
 * `String name = "x";` -- that puts the type before the name instead of using
 * `val`/`var`. As a class member the parser trips on the type identifier itself,
 * expecting a member declarator; as a local statement the type is read as a bare
 * expression and the parser trips on the name that follows. Neither mentions
 * `val`/`var`.
 */
public class JavaStyleFieldHintSpec extends ShellTest {
    // Java-style field/local declaration

    // hints at `val`/`var` for a field declared `String name;`
    @Test public void test1HintsAtValVarForAFieldDeclaredStringName() {
        var msgs = messages("""

            class Point {
              String name;
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `var name: String`, got: " + msgs, msgs.contains("var name: String"));
    }

    // hints at `val`/`var` for a local declared `String x = \"a\";`
    @Test public void test2HintsAtValVarForALocalDeclaredStringXA() {
        var msgs = messages("""

            def main: void {
              String x = "a"
              IO::println(x)
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `var x: String`, got: " + msgs, msgs.contains("var x: String"));
    }

    // hints at `val`/`var` for a bracketed generic type, `List[String] items;`
    @Test public void test3HintsAtValVarForABracketedGenericTypeListStringItems() {
        var msgs = messages("""

            class Box {
              List[String] items;
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `var items: List[String]`, got: " + msgs, msgs.contains("var items: List[String]"));
    }

    // does not fire for the correct `var name: String` field form
    @Test public void test4DoesNotFireForTheCorrectVarNameStringFieldForm() {
        var msgs = messages("""

            class Point {
              var name: String
            public:
              def this(n: String) { name = n }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for the correct `var name: String` form, got: " + msgs, msgs.isEmpty());
    }

    // does not fire for an ordinary constructor call statement
    @Test public void test5DoesNotFireForAnOrdinaryConstructorCallStatement() {
        var msgs = messages("""

            class Point {
              val x: Int
            public:
              def this(x: Int) { this.x = x }
            }
            class Main {
            public:
              static def main(args: String[]): void {
                val p: Point = new Point(3)
                IO::println(p)
              }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for an ordinary `new Point(3)` call, got: " + msgs, msgs.isEmpty());
    }
}
