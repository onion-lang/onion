package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A homogeneous (data-carrying) enum's constants need a literal `,` between them;
 * writing them one per line, as every other brace-delimited list in Onion allows,
 * is a plain syntax error with no hint that a comma is the fix (issue #2096). The
 * hint must resolve through the bilingual `error.parsing.hint.*` bundle in both
 * locales, like every other hint in `SyntaxHintClassifier`'s match -- see
 * CompanionObjectDeclarationHintI18nSpec for the same pattern.
 */
public class EnumConstantMissingCommaHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.enum_constant_missing_comma";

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

    // fires for a data-carrying enum's constants written one per line
    @Test public void test3FiresForADataCarryingEnumSConstantsWrittenOnePerLine() {
        String src = """

            enum Planet(mass: Double) {
              MERCURY(3.3)
              VENUS(4.87)
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint names the offending constant inside a literal `, VENUS(` snippet,
        // identical in both bundles, so this assertion holds regardless of locale.
        assertTrue("expected the enum-constant-missing-comma hint, got: " + msgs, msgs.contains(", VENUS("));
    }
}
