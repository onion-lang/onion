package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The destructuring `for (a, b) in coll` mistake hint (`SyntaxHintClassifier`'s
 * `ForEachDestructureMistake`/`ForEachDestructureWrappedMistake` cases -- `for`
 * doesn't destructure or iterate, that's `foreach`'s job) must resolve through
 * the bilingual `error.parsing.hint.*` bundle in both locales, like every
 * other hint in that match -- see GuardElseHintI18nSpec for the same pattern.
 */
public class ForEachDestructureHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.for_each_destructure";

    // resolves in the English bundle
    @Test public void test1ResolvesInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("Hint:"));
    }

    // resolves in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected a Japanese hint, got: " + text, text.contains("ヒント"));
        assertFalse("hint leaked untranslated English, got: " + text, text.contains("Hint:"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a `for (key, value) in entries { ... }` destructuring mistake
    @Test public void test3FiresForAForKeyValueInEntriesDestructuringMistake() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val entries: Map = ["a": 1, "b": 2]
                for (key, value) in entries {
                  IO::println(key)
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted variable/collection text is literal source text,
        // identical in both bundles, so this assertion holds regardless of the
        // JVM's default locale.
        assertTrue("expected the hint's `foreach` example, got: " + msgs, msgs.contains("foreach (key, value) in entries"));
    }
}
