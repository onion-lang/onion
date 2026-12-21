package onion.compiler.tools;

import org.junit.Test;

/**
 * A Java-style annotated method, `@Override void method() { ... }`, that keeps Java's
 * `@Override` but drops `def` and puts the return type before the name -- the two
 * mistakes an actual Java override almost always brings together. Onion's annotations
 * are real syntax (`@Override def method(): void { ... }` is valid) and `annotations()`
 * consumes `@Override` without complaint, but the grammar right after it requires the
 * literal `def` token -- so when a Java-style declaration follows instead, the parser
 * trips right back on the `@Override` token itself, with an expected-token dump listing
 * `modifiers()`'s keywords (`abstract`, `final`, `internal`, `override`, ...) that never
 * mentions `def` -- even though the annotation itself is not the problem.
 */
public class JavaStyleAnnotatedMethodHintSpec extends ShellTest {
    // Java-style annotated method declaration

    // hints at `def` for `@Override void method() { ... }` on one line
    @Test public void test1HintsAtDefForOverrideVoidMethodOnOneLine() {
        var msgs = messages("""

            class Main {
            public:
              @Override void method() { IO::println("x") }
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning def, got: " + msgs, msgs.contains("def"));
        org.junit.Assert.assertTrue("expected the hint to name the annotation, got: " + msgs, msgs.contains("@Override"));
    }

    // hints at `def` for `@Override` on its own line above a Java-style method
    @Test public void test2HintsAtDefForOverrideOnItsOwnLineAboveAJavaStyleMethod() {
        var msgs = messages("""

            class Main {
            public:
              @Override
              void method() { IO::println("x") }
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning def, got: " + msgs, msgs.contains("def"));
        org.junit.Assert.assertTrue("expected the hint to name the annotation, got: " + msgs, msgs.contains("@Override"));
    }

    // names a different annotation correctly, `@Deprecated String getName() { ... }`
    @Test public void test3NamesADifferentAnnotationCorrectlyDeprecatedStringGetName() {
        var msgs = messages("""

            class Main {
            public:
              @Deprecated String getName() { return "x" }
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected the hint to name @Deprecated, got: " + msgs, msgs.contains("@Deprecated"));
    }

    // does not fire for a correctly-annotated method, `@Override def toString(): String { ... }`
    @Test public void test4DoesNotFireForACorrectlyAnnotatedMethodOverrideDefToStringString() {
        var msgs = messages("""

            class Main {
            public:
              @Override
              def toString(): String { return "x" }
              static def main(args: String[]): Int { return 0 }
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertFalse("correct code should not raise any error, got: " + msgs, msgs.contains("@Override"));
    }
}
