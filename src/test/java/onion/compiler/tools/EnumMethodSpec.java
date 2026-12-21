package onion.compiler.tools;

import org.junit.Test;

/**
 * Enum members: access sections after the constant list declare instance
 * and static methods on the enum class.
 */
public class EnumMethodSpec extends ShellTest {
    // Enum methods

    // declares instance methods using constant data
    @Test public void test1DeclaresInstanceMethodsUsingConstantData() {
        var result = run("""

            enum Planet(mass: Double) {
              MERCURY(3.3),
              EARTH(5.97)
            public:
              def heavierThan(other: Planet): Boolean {
                return this.mass() > other.mass()
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + Planet::EARTH.heavierThan(Planet::MERCURY) + "," +
                       Planet::MERCURY.heavierThan(Planet::EARTH)
              }
            }
            """, "EnumInstanceMethod.on");
        assertSuccess("true,false", result);
    }

    // reports E0042 for non-exhaustive enum select without else
    @Test public void test2ReportsE0042ForNonExhaustiveEnumSelectWithoutElse() {
        var result = run("""

            enum Color { RED, GREEN, BLUE }
            class Test {
            public:
              static def label(c: Color): String {
                select c {
                case Color::RED: return "warm"
                }
              }
              static def main(args: String[]): String { return "no" }
            }
            """, "EnumNonExhaustive.on");
        assertFailure(-1, result);
    }

    // accepts an exhaustive enum select without else
    @Test public void test3AcceptsAnExhaustiveEnumSelectWithoutElse() {
        var result = run("""

            enum Color { RED, GREEN, BLUE }
            class Test {
            public:
              static def label(c: Color): String {
                select c {
                case Color::RED: return "warm"
                case Color::GREEN, Color::BLUE: return "cool"
                }
              }
              static def main(args: String[]): String {
                return Test::label(Color::RED) + "/" + Test::label(Color::BLUE)
              }
            }
            """, "EnumExhaustive.on");
        assertSuccess("warm/cool", result);
    }

    // supports expression-bodied and static methods
    @Test public void test4SupportsExpressionBodiedAndStaticMethods() {
        var result = run("""

            enum Color {
              RED, GREEN
            public:
              def tag(): String = "<" + this.name() + ">"
              static def count(): Int { return Color::values().length }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return Color::RED.tag() + Color::count()
              }
            }
            """, "EnumStaticMethod.on");
        assertSuccess("<RED>2", result);
    }
}
