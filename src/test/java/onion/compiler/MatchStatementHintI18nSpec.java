package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * A Rust/Scala/OCaml-style `match` expression (`ControlFlowSyntaxHints`'s
 * `LeadingMatchStatement` case) must resolve through the bilingual
 * `error.parsing.hint.*` bundle in both locales, like every other hint in
 * that family -- see SwitchStatementHintI18nSpec for the same pattern. Onion
 * has no `match` expression; `select` covers the same ground, so a bare
 * `match value { ... }` previously had no dedicated diagnostic pointing at it.
 */
public class MatchStatementHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.match_not_supported";

    // resolves the key in the English bundle
    @Test public void test1ResolvesTheKeyInTheEnglishBundle() {
        assertTrue(EN.getString(KEY).contains("Hint:"));
    }

    // resolves the key in the Japanese bundle with actual Japanese text
    @Test public void test2ResolvesTheKeyInTheJapaneseBundleWithActualJapaneseText() {
        String text = JA.getString(KEY);
        assertTrue("expected a Japanese hint, got: " + text, text.contains("ヒント"));
        assertFalse("hint leaked untranslated English, got: " + text, text.contains("Hint:"));
        assertNotEquals(EN.getString(KEY), text);
    }

    // fires for a Rust/Scala/OCaml-style `match` expression
    @Test public void test3FiresForARustScalaOCamlStyleMatchExpression() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x: Int = 1
                match x {
                  case 1:
                    IO::println("one")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The hint text is identical in both bundles' relevant markers, so this
        // assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's `select` suggestion, got: " + msgs, msgs.contains("select"));
    }

    // fires for a Scala-style postfix `expr match { ... }` expression
    @Test public void test4FiresForAScalaStylePostfixExprMatchExpression() {
        String src = """

            class Main {
            public:
              static def main(args: String[]): void {
                val x: Int = 1
                x match {
                  case 1:
                    IO::println("one")
                }
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint's `select` suggestion, got: " + msgs, msgs.contains("select"));
    }
}
