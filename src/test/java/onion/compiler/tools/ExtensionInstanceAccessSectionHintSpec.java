package onion.compiler.tools;

import org.junit.Test;

/**
 * `extension`/`instance` bodies are a flat list of `def` members with no
 * `public:`/`private:`/`protected:` sections (unlike a class/record/enum body, which
 * has an `access_section()` alternative the parser falls back to instead). Writing
 * one anyway used to fail with the bare "Encountered \"private\", but expecting
 * \"def\"" message and no hint at all.
 */
public class ExtensionInstanceAccessSectionHintSpec extends ShellTest {
    // access sections inside `extension`/`instance` bodies

    // hints at the no-access-section rule for `private:` in an extension block
    @Test public void test1HintsAtTheNoAccessSectionRuleForPrivateInAnExtensionBlock() {
        var msgs = messages("""

            extension String {
            private:
              def helper(): String = this + "-helper"
            public:
              def greet(): String = this.helper() + "!"
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `extension`, got: " + msgs, msgs.contains("extension"));
    }

    // hints at the no-access-section rule for `public:` in an instance block
    @Test public void test2HintsAtTheNoAccessSectionRuleForPublicInAnInstanceBlock() {
        var msgs = messages("""

            interface Greeter {
              def greet(): String
            }
            instance Greeter {
            public:
              def greet(): String = "hi"
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected a hint mentioning `instance`, got: " + msgs, msgs.contains("instance"));
    }

    // does not fire for a correctly flat extension block
    @Test public void test3DoesNotFireForACorrectlyFlatExtensionBlock() {
        var msgs = messages("""

            extension String {
              def shout(): String = this.toUpperCase() + "!"
            }
            """, "test.on", 10, "\n");
        org.junit.Assert.assertTrue("expected no errors for a correctly flat extension block, got: " + msgs, msgs.isEmpty());
    }
}
