package onion.compiler.tools;

import org.junit.Test;

/**
 * A no-closure extension call on an array receiver (e.g. `arr.toList()`) resolves
 * through the extension registry, just like the closure-taking `arr.map { ... }`
 * path already did. Regression test for the array case of
 * selectApplicableExtensionMethod. This makes `Strings::split(...)` /
 * `Strings::words(...)` results flow into the collection pipeline via `.toList()`.
 */
public class ArrayExtensionNoClosureSpec extends ShellTest {
    private onion.tools.ShellOutcome runInt(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): Int {\n" + body + "\n  }\n}\n", "ArrayExtNoClosure.on");
    }
    // no-closure extension calls on arrays

    // arr.toList() converts a String[] to a List
    @Test public void test1ArrToListConvertsAStringToAList() {
        assertSuccess(3, runInt("val a = Strings::split(\"a,b,c\", \",\")\n" + "return a.toList().size()"));
    }

    // a split result flows into the collection pipeline via toList
    @Test public void test2ASplitResultFlowsIntoTheCollectionPipelineViaToList() {
        assertSuccess(3, runInt("val freq = Strings::words(\"the fox the dog the\").toList().countBy((w: String) -> w)\n" + "return freq.get(\"the\") as Int"));
    }

    // closure array extensions still work alongside no-closure ones
    @Test public void test3ClosureArrayExtensionsStillWorkAlongsideNoClosureOnes() {
        assertSuccess(8, runInt("val a = Strings::split(\"1,2,3,4\", \",\")\n" + "return a.map { s -> (s as String).length() }.size() + a.toList().size()"));
    }
}
