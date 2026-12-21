package onion.compiler.tools;

import org.junit.Test;

/**
 * A list literal of distinct subtypes adopts the expected element type when every
 * element fits it, so `val es: List[Event] = [new Click(..), new Key(..)]` builds a
 * List[Event] instead of a List of the elements' widened join (Object), which then
 * failed to assign. Extends the reference-type target-typing to the subtype case.
 */
public class MixedSubtypeListLiteralSpec extends ShellTest {
    private static final String decls = "sealed interface Event\nrecord Click(x: Int, y: Int) conforms Event\nrecord Key(code: Int) conforms Event\n";

    // builds a List[Event] from mixed record subtypes
    @Test public void test1BuildsAListEventFromMixedRecordSubtypes() {
        assertSuccess(3, run(decls + "def main(args: String[]): Int { val es: List[Event] = [new Click(1, 2), new Key(3), new Click(4, 5)]\n return es.size() }", "None"));
    }

    // still infers a homogeneous element type with no expected type
    @Test public void test2StillInfersAHomogeneousElementTypeWithNoExpectedType() {
        assertSuccess(3, run("def main(args: String[]): Int { val xs = [1, 2, 3]\n return xs.size() }", "None"));
    }

    // still adopts a nullable reference element type
    @Test public void test3StillAdoptsANullableReferenceElementType() {
        assertSuccess("n", run("def main(args: String[]): String { val xs: List[String?] = [\"a\", null]\n return xs.get(1) ?: \"n\" }", "None"));
    }

    // rejects an element that does not fit the expected element type
    @Test public void test4RejectsAnElementThatDoesNotFitTheExpectedElementType() {
        assertFailure(-1, run("def main(args: String[]): void { val xs: List[String?] = [\"a\", 1] }", "None"));
    }
}
