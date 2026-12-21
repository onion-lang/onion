package onion.compiler;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The Java/Kotlin/C#/Go-style `package` declaration hint (`SyntaxHintClassifier`'s
 * `PackageDeclaration` case) must resolve through the bilingual `error.parsing.hint.*`
 * bundle in both locales, like every other hint in that match -- see
 * OldForInHintI18nSpec for the motivating regression.
 */
public class PackageDeclarationHintI18nSpec extends HintTest {
    private static final String KEY = "error.parsing.hint.package_declaration";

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

    // fires for a Java/Kotlin/C#-style dotted `package` declaration
    @Test public void test3FiresForAJavaKotlinCStyleDottedPackageDeclaration() {
        String src = """

            package com.example.app;

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        // The example module declaration shown in the hint is literal code, identical in
        // both bundles, so this assertion holds regardless of the JVM's default locale.
        assertTrue("expected the hint's example module declaration, got: " + msgs, msgs.contains("module com.example.app;"));
    }

    // fires for a Go-style bare `package main` declaration
    @Test public void test4FiresForAGoStyleBarePackageMainDeclaration() {
        String src = """

            package main

            class Main {
            public:
              static def main(args: String[]): Int {
                return 0
              }
            }
            """;
        String msgs = messages(src, "test.on", 10, "\n");
        assertTrue("expected the hint's example module declaration, got: " + msgs, msgs.contains("module main;"));
    }
}
