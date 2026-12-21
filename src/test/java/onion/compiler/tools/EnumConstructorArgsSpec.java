package onion.compiler.tools;

import org.junit.Test;

/**
 * Data-carrying enums: enum Planet(mass: Double) { MERCURY(3.3) } declares
 * record-style parameters that become final fields with accessors; constants
 * pass constructor arguments. values()/valueOf() return real results (they
 * used to be null stubs).
 */
public class EnumConstructorArgsSpec extends ShellTest {
    // Enums with constructor arguments

    // exposes constant data through accessors
    @Test public void test1ExposesConstantDataThroughAccessors() {
        var result = run("""

            enum Planet(mass: Double) {
              MERCURY(3.3),
              EARTH(5.97)
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + Planet::EARTH.mass() + "," + Planet::MERCURY.mass()
              }
            }
            """, "EnumData.on");
        assertSuccess("5.97,3.3", result);
    }

    // supports multiple parameters of mixed types
    @Test public void test2SupportsMultipleParametersOfMixedTypes() {
        var result = run("""

            enum Http(code: Int, reason: String) {
              OK(200, "OK"),
              NOT_FOUND(404, "Not Found")
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val nf = Http::NOT_FOUND
                return "" + nf.code() + " " + nf.reason()
              }
            }
            """, "EnumMixed.on");
        assertSuccess("404 Not Found", result);
    }

    // rejects argument count mismatches
    @Test public void test3RejectsArgumentCountMismatches() {
        var result = run("""

            enum Planet(mass: Double) {
              MERCURY(3.3, 9.9)
            }
            class Test {
            public:
              static def main(args: String[]): String { return "no" }
            }
            """, "EnumArity.on");
        assertFailure(-1, result);
    }
    // Enum values() and valueOf()

    // values() returns all constants in declaration order
    @Test public void test4ValuesReturnsAllConstantsInDeclarationOrder() {
        var result = run("""

            enum Color { RED, GREEN, BLUE }
            class Test {
            public:
              static def main(args: String[]): String {
                var r = ""
                foreach c: Color in Color::values() {
                  r = r + c.ordinal() + ":" + c.name() + ";"
                }
                return r
              }
            }
            """, "EnumValues.on");
        assertSuccess("0:RED;1:GREEN;2:BLUE;", result);
    }

    // valueOf(String) resolves constants and works with data enums
    @Test public void test5ValueOfStringResolvesConstantsAndWorksWithDataEnums() {
        var result = run("""

            enum Planet(mass: Double) {
              MERCURY(3.3),
              EARTH(5.97)
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + Planet::valueOf("EARTH").mass()
              }
            }
            """, "EnumValueOf.on");
        assertSuccess("5.97", result);
    }
}
