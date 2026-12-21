package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #277: an explicit `this.field` / `self.field` read of a `val` nullable
 * field is smart-cast after a null check, just like the bare field name.
 * A `var` field is never narrowed (it could change between check and use).
 */
public class ExplicitThisFieldSmartCastSpec extends ShellTest {
    // explicit this.field smart cast

    // narrows this.field in the then-branch of a null check
    @Test public void test1NarrowsThisFieldInTheThenBranchOfANullCheck() {
        var r = run("""

            class C {
              val name: String?
            public:
              def this(n: String?) { this.name = n }
              def show(): String {
                if this.name != null { return this.name.toUpperCase() } else { return "none" }
              }
            }
            def main(args: String[]): String { return new C("hi").show() + "/" + new C(null).show() }
            """, "None");
        assertSuccess("HI/none", r);
    }

    // narrows self.field the same way
    @Test public void test2NarrowsSelfFieldTheSameWay() {
        var r = run("""

            class C {
              val name: String?
            public:
              def this(n: String?) { this.name = n }
              def show(): String {
                if this.name != null { return this.name.toUpperCase() } else { return "none" }
              }
            }
            def main(args: String[]): String { return new C("yo").show() }
            """, "None");
        assertSuccess("YO", r);
    }

    // narrows this.field in the else-branch of an == null check
    @Test public void test3NarrowsThisFieldInTheElseBranchOfAnNullCheck() {
        var r = run("""

            class C {
              val name: String?
            public:
              def this(n: String?) { this.name = n }
              def show(): String {
                if this.name == null { return "none" } else { return this.name.toUpperCase() }
              }
            }
            def main(args: String[]): String { return new C("eq").show() + "/" + new C(null).show() }
            """, "None");
        assertSuccess("EQ/none", r);
    }

    // narrows two this.fields joined by &&
    @Test public void test4NarrowsTwoThisFieldsJoinedBy() {
        var r = run("""

            class C {
              val a: String?
              val b: String?
            public:
              def this(x: String?, y: String?) { this.a = x; this.b = y }
              def show(): String {
                if this.a != null && this.b != null { return this.a.toUpperCase() + this.b.toUpperCase() }
                else { return "none" }
              }
            }
            def main(args: String[]): String { return new C("x","y").show() + "/" + new C("x",null).show() }
            """, "None");
        assertSuccess("XY/none", r);
    }

    // does NOT narrow an explicit this.var field
    @Test public void test5DoesNOTNarrowAnExplicitThisVarField() {
        var r = run("""

            class C {
              var name: String?
            public:
              def this(n: String?) { this.name = n }
              def show(): String {
                if this.name != null { return this.name.toUpperCase() } else { return "none" }
              }
            }
            """, "None");
        assertFailure(-1, r);
    }
}
