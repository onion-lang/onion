package onion.compiler.tools;

import org.junit.Test;

/**
 * An immutable (`val`) nullable field is smart-cast after a null check, like a
 * local. A `var` field is not (it could be reassigned between check and use).
 */
public class FieldSmartCastSpec extends ShellTest {
    // field smart cast

    // narrows a val instance field after a null check
    @Test public void test1NarrowsAValInstanceFieldAfterANullCheck() {
        var r = run("""

            class C {
              val name: String?
            public:
              def this(n: String?) { name = n }
              def show(): Int { if name != null { return name.length() } else { return -1 } }
            }
            def main(args: String[]): Int { return new C("hello").show() - new C(null).show() }
            """, "None");
        assertSuccess(6, r);
        // 5 - (-1)
    }

    // narrows a static val field
    @Test public void test2NarrowsAStaticValField() {
        var r = run("""

            class C {
            public:
              static val TAG: String? = "tag"
              static def len(): Int { if TAG != null { return TAG.length() } else { return -1 } }
            }
            def main(args: String[]): Int { return C::len() }
            """, "None");
        assertSuccess(3, r);
    }

    // does NOT narrow a var field
    @Test public void test3DoesNOTNarrowAVarField() {
        var r = run("""

            class C {
              var name: String?
            public:
              def this(n: String?) { name = n }
              def show(): Int { if name != null { return name.length() } else { return -1 } }
            }
            """, "None");
        assertFailure(-1, r);
    }
}
