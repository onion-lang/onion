package onion.compiler.tools;

import org.junit.Test;

/**
 * Stage 1 of type classes: `trait` parses (for now) as an interface — it erases
 * to a JVM interface. Instances, [T: C] constraints, and dictionary passing are
 * layered on in later stages.
 */
public class TraitParsingSpec extends ShellTest {
    // trait declarations

    // parse and behave as a generic interface a class can implement
    @Test public void test1ParseAndBehaveAsAGenericInterfaceAClassCanImplement() {
        var r = run("""

            trait Numeric[T] {
              def zero(): T
              def plus(a: T, b: T): T
            }
            class IntNum conforms Numeric[Integer] {
            public:
              def this {}
              def zero(): Integer = 0
              def plus(a: Integer, b: Integer): Integer { return a + b }
            }
            def main(args: String[]): Int {
              val n: Numeric[Integer] = new IntNum()
              return n.plus(n.zero(), 5)
            }
            """, "None");
        assertSuccess(5, r);
    }

    // supports default methods on a trait
    @Test public void test2SupportsDefaultMethodsOnATrait() {
        var r = run("""

            trait Greeter {
              def name(): String
              def greet(): String { return "Hi " + name() }
            }
            class P conforms Greeter { public: def this {}
              def name(): String { return "Ann" } }
            def main(args: String[]): String { return new P().greet() }
            """, "None");
        assertSuccess("Hi Ann", r);
    }

    // still allows `trait` as a backtick-escaped identifier
    @Test public void test3StillAllowsTraitAsABacktickEscapedIdentifier() {
        assertSuccess(42, run("def main(args: String[]): Int { val `trait` = 42\n return `trait` }", "None"));
    }
}
