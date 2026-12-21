package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Scala-style `case class` declaration hint (`SyntaxHintClassifier`'s
 * `CaseClassDeclaration` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that match -- see DataClassDeclarationHintI18nSpec for the same pattern.
 */
public class CaseClassDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.case_class_declaration";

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

    // fires for a Scala-style `case class` declaration and drops val/var from the record hint
    @Test public void test3FiresForAScalaStyleCaseClassDeclarationAndDropsValVarFromTheRecordHint() {
        String src = """

            case class Point(val x: Int, val y: Int)
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The substituted name and component list are literal source text (with
        // `val`/`var` stripped), identical in both bundles, so this assertion
        // holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `record Point(x: Int, y: Int)` example, got: " + msgs, msgs.contains("record Point(x: Int, y: Int)"));
    }
}
