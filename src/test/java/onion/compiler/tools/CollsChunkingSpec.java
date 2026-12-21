package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for the batching/windowing helpers added to `onion.Colls`: chunked,
 * windowed, and slice. These are registered as List extensions, so they chain
 * (`items.chunked(100).map { ... }`).
 */
public class CollsChunkingSpec extends ShellTest {
    private onion.tools.ShellOutcome runInt(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): Int {\n" + body + "\n  }\n}\n", "CollsChunking.on");
    }
    private onion.tools.ShellOutcome runStr(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): String {\n" + body + "\n  }\n}\n", "CollsChunkingStr.on");
    }
    // Colls chunking helpers

    // chunked batches a list, last batch may be smaller
    @Test public void test1ChunkedBatchesAListLastBatchMayBeSmaller() {
        assertSuccess(4, runInt("val xs = [1, 2, 3, 4, 5, 6, 7]\n" + "val batches = xs.chunked(3)\n" + "return batches.size() + (batches.get(2) as List).size()"));
        // 3 batches + last batch of size 1
    }

    // windowed produces sliding windows of the given size
    @Test public void test2WindowedProducesSlidingWindowsOfTheGivenSize() {
        assertSuccess(3, runInt("val xs = [1, 2, 3, 4, 5]\n" + "return xs.windowed(3).size()"));
    }

    // slice clamps its bounds
    @Test public void test3SliceClampsItsBounds() {
        assertSuccess("[2, 3, 4]|5", runStr("val xs = [1, 2, 3, 4, 5]\n" + "return xs.slice(1, 4).toString() + \"|\" + xs.slice(-2, 100).size().toString()"));
    }

    // chunked chains into map
    @Test public void test4ChunkedChainsIntoMap() {
        assertSuccess(4, runInt("val xs = [1, 2, 3, 4, 5, 6, 7]\n" + "return xs.chunked(2).map { b -> (b as List).size() }.size()"));
    }
}
