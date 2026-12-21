package onion.compiler.tools;

import org.junit.Test;

// #3278: a named argument to a `[T: Trait]` method failed to infer `T` (E0000 "type Int is
// expected, but type T is used"), because the defaulted dictionary slot was read as evidence.
public class TypeClassNamedArgumentInferenceSpec extends ShellTest {
    private onion.tools.ShellOutcome run(String script) {
        return run(script, "None");
    }

    private static final String prelude = """
            trait Num[T] {
              def zero(): T
              def plus(a: T, b: T): T
            }
            instance Num[Int] {
              def zero(): Int = 0
              def plus(a: Int, b: Int): Int = a + b
            }
            """;
    // Named arguments to a type-class constrained method

    // infers T for an instance method
    @Test public void test1InfersTForAnInstanceMethod() {
        assertSuccess(3, run(prelude + """
            class Agg {
            public:
              def this { }
              def total[T: Num](xs: List[T]): T {
                var acc: T = Num[T]::zero()
                foreach x: T in xs { acc = Num[T]::plus(acc, x) }
                return acc
              }
            }
            def main(args: String[]): Int { val a = new Agg(); return a.total(xs = [1, 2]) }
            """));
    }

    // infers T for a static method
    @Test public void test2InfersTForAStaticMethod() {
        assertSuccess(3, run(prelude + """
            class Agg {
            public:
              static def total[T: Num](xs: List[T]): T {
                var acc: T = Num[T]::zero()
                foreach x: T in xs { acc = Num[T]::plus(acc, x) }
                return acc
              }
            }
            def main(args: String[]): Int { return Agg::total(xs = [1, 2]) }
            """));
    }

    // forwards the caller's dictionary when it passes its own T by name
    @Test public void test3ForwardsTheCallerSDictionaryWhenItPassesItsOwnTByName() {
        assertSuccess(3, run(prelude + """
            class Agg {
            public:
              def this { }
              def total[T: Num](xs: List[T]): T {
                var acc: T = Num[T]::zero()
                foreach x: T in xs { acc = Num[T]::plus(acc, x) }
                return acc
              }
              def total2[T: Num](xs: List[T]): T = total(xs = xs)
            }
            def main(args: String[]): Int { val a = new Agg(); return a.total2([1, 2]) }
            """));
    }
}
