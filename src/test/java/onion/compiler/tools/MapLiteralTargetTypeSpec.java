package onion.compiler.tools;

import org.junit.Test;

/**
 * A map literal target-types its key and value to the expected map type, like a
 * list literal: a nullable value type (`Map[String, String?]`) and a supertype key
 * or value (`Map[String, Shape]` with distinct record subtypes) are honored instead
 * of failing on the entries' widened join.
 */
public class MapLiteralTargetTypeSpec extends ShellTest {
    private static final String shapes = "sealed interface Shape\nrecord Circle(r: Int) conforms Shape\nrecord Square(s: Int) conforms Shape\n";

    // target-types mixed-subtype values to the expected value supertype
    @Test public void test1TargetTypesMixedSubtypeValuesToTheExpectedValueSupertype() {
        assertSuccess(2, run(shapes + "def main(args: String[]): Int { val m: Map[String, Shape] = [\"c\": new Circle(1), \"s\": new Square(2)]\n return m.size() }", "None"));
    }

    // target-types mixed-subtype keys to the expected key supertype
    @Test public void test2TargetTypesMixedSubtypeKeysToTheExpectedKeySupertype() {
        assertSuccess(2, run(shapes + "def main(args: String[]): Int { val m: Map[Shape, String] = [new Circle(1): \"c\", new Square(2): \"s\"]\n return m.size() }", "None"));
    }

    // adopts a nullable value type
    @Test public void test3AdoptsANullableValueType() {
        assertSuccess("n", run("def main(args: String[]): String { val m: Map[String, String?] = [\"a\": \"x\", \"b\": null]\n return m.get(\"b\") ?: \"n\" }", "None"));
    }

    // still infers a homogeneous map with no expected type
    @Test public void test4StillInfersAHomogeneousMapWithNoExpectedType() {
        assertSuccess(3, run("def main(args: String[]): Int { val m = [\"a\": 1, \"b\": 2]\n return m.get(\"a\") + m.get(\"b\") }", "None"));
    }

    // rejects a value that does not fit the expected value type
    @Test public void test5RejectsAValueThatDoesNotFitTheExpectedValueType() {
        assertFailure(-1, run("def main(args: String[]): void { val m: Map[String, Int] = [\"a\": \"x\"] }", "None"));
    }
}
