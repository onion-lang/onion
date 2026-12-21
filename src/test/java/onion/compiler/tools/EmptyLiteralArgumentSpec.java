package onion.compiler.tools;

import org.junit.Test;

/**
 * An empty collection literal (`[]` / `[:]`) is target-typed at argument position,
 * so `foo([])` binds `[]` to the parameter's element type instead of failing
 * overload resolution (it defaulted to `List[Object]`, which no longer matches
 * `List[String]` under type-argument invariance).
 */
public class EmptyLiteralArgumentSpec extends ShellTest {
    // empty literal across call kinds

    // top-level function
    @Test public void test1TopLevelFunction() {
        assertSuccess(0, run("def size(xs: List[String]): Int = xs.size()\ndef main(args: String[]): Int { return size([]) }", "None"));
    }

    // instance method
    @Test public void test2InstanceMethod() {
        assertSuccess(0, run("""

            class C { public: def this {} def take(xs: List[String]): Int = xs.size() }
            def main(args: String[]): Int { return new C().take([]) }
            """, "None"));
    }

    // static method and constructor
    @Test public void test3StaticMethodAndConstructor() {
        assertSuccess(0, run("""

            class Box {
              val xs: List[Int]
            public:
              def this(items: List[Int]) { xs = items }
              static def count(ys: List[Int]): Int = ys.size()
              def n(): Int = xs.size()
            }
            def main(args: String[]): Int { return Box::count([]) + new Box([]).n() }
            """, "None"));
    }

    // empty map literal
    @Test public void test4EmptyMapLiteral() {
        assertSuccess(0, run("def keys(m: Map[String, Int]): Int = m.size()\ndef main(args: String[]): Int { return keys([:]) }", "None"));
    }

    // multiple empty arguments, and target typing is applied
    @Test public void test5MultipleEmptyArgumentsAndTargetTypingIsApplied() {
        assertSuccess(0, run("def both(a: List[String], b: List[Int]): Int = a.size() + b.size()\ndef main(args: String[]): Int { return both([], []) }", "None"));
        assertSuccess("none", run("def firstOr(xs: List[String], d: String): String { if xs.size() > 0 { return xs.get(0) } else { return d } }\ndef main(args: String[]): String { return firstOr([], \"none\") }", "None"));
    }

    // a non-empty literal with the wrong element type still fails
    @Test public void test6ANonEmptyLiteralWithTheWrongElementTypeStillFails() {
        assertFailure(-1, run("def size(xs: List[String]): Int = xs.size()\ndef main(args: String[]): Int { return size([1, 2]) }", "None"));
    }

    // an empty literal does not match a non-collection parameter
    @Test public void test7AnEmptyLiteralDoesNotMatchANonCollectionParameter() {
        assertFailure(-1, run("def g(x: String): Int = x.length()\ndef main(args: String[]): Int { return g([]) }", "None"));
    }
}
