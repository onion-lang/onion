package onion.compiler.tools;

import org.junit.Test;

/**
 * A dotted, fully-qualified name may be used as a type argument in type
 * annotations (val/param/return/field) and in `new` with a constructor `()`.
 */
public class FullyQualifiedTypeArgumentSpec extends ShellTest {
    // fully-qualified type arguments

    // accepts an FQN type argument in a val annotation and new(...)
    @Test public void test1AcceptsAnFQNTypeArgumentInAValAnnotationAndNew() {
        var r = run("""
            def main(args: String[]): Int {
              val xs: java.util.List[java.lang.Integer] = new java.util.ArrayList[java.lang.Integer]()
              xs.add(5)
              return xs.get(0)
            }\
            """, "None");
        assertSuccess(5, r);
    }

    // accepts an FQN type argument in a parameter annotation
    @Test public void test2AcceptsAnFQNTypeArgumentInAParameterAnnotation() {
        var r = run("""
            def size(m: java.util.Map[java.lang.String, java.lang.Integer]): Int { return m.size() }
            def main(args: String[]): Int { return size(new java.util.HashMap[java.lang.String, java.lang.Integer]()) }\
            """, "None");
        assertSuccess(0, r);
    }

    // does not break array-size expressions with a field access
    @Test public void test3DoesNotBreakArraySizeExpressionsWithAFieldAccess() {
        var r = run("""
            class C { public: var size: Int
              def this(n: Int) { size = n } }
            def main(args: String[]): Int {
              val c = new C(3)
              val a = new Int[c.size]
              return a.length
            }\
            """, "None");
        assertSuccess(3, r);
    }
}
