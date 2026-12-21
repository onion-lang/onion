package onion.compiler.tools;

import org.junit.Test;

/**
 * A collection literal adopts the expected element type when every element fits
 * it, so `val xs: List[String?] = ["a", null]` builds a List[String?] instead of a
 * List[String] that then fails to assign. (Nullable-primitive lists like
 * List[Int?] and `as` casts between differing type arguments are still open.)
 */
public class CollectionLiteralTargetTypeSpec extends ShellTest {

    // builds a List[String?] from a literal containing null
    @Test public void test1BuildsAListStringFromALiteralContainingNull() {
        assertSuccess("n", run("def main(args: String[]): String { val xs: List[String?] = [\"a\", null]\n return xs[1] ?: \"n\" }", "None"));
    }

    // builds a List[String?] from all-non-null elements
    @Test public void test2BuildsAListStringFromAllNonNullElements() {
        assertSuccess("a", run("def main(args: String[]): String { val xs: List[String?] = [\"a\", \"b\"]\n return xs[0] ?: \"n\" }", "None"));
    }

    // still infers List[String] with no expected type
    @Test public void test3StillInfersListStringWithNoExpectedType() {
        assertSuccess(2, run("def main(args: String[]): Int { val xs = [\"a\", \"b\"]\n return xs.size() }", "None"));
    }

    // rejects an element that does not fit the expected element type
    @Test public void test4RejectsAnElementThatDoesNotFitTheExpectedElementType() {
        assertFailure(-1, run("def main(args: String[]): void { val xs: List[String?] = [\"a\", 1] }", "None"));
    }
}
