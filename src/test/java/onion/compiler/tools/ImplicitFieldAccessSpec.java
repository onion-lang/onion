package onion.compiler.tools;

import org.junit.Test;

/**
 * Implicit field access (#162): a bare name with no local binding resolves to
 * a field of the current class -- this.<name> for an instance field, the
 * static field directly for a static one -- so `this.`/`Class::` qualification
 * is optional. Local variables still shadow fields.
 */
public class ImplicitFieldAccessSpec extends ShellTest {
    // implicit field access

    // reads an instance field without this.
    @Test public void test1ReadsAnInstanceFieldWithoutThis() {
        var result = run("""

            class Circle {
              val r: Double
            public:
              def this(radius: Double) { this.r = radius }
              def area(): Double = r * r
              static def main(args: String[]): String = new Circle(2.0).area().toString()
            }
            """, "None");
        assertSuccess("4.0", result);
    }

    // reads a static field without Class::
    @Test public void test2ReadsAStaticFieldWithoutClass() {
        var result = run("""

            class C {
              static val n: Int = 42
            public:
              static def get(): Int = n
              static def main(args: String[]): Int = get()
            }
            """, "None");
        assertSuccess(42, result);
    }

    // assigns an instance field without this.
    @Test public void test3AssignsAnInstanceFieldWithoutThis() {
        var result = run("""

            class Counter {
              var count: Int
            public:
              def this() { this.count = 0 }
              def inc(): void { count = count + 1 }
              def value(): Int = count
              static def main(args: String[]): Int {
                val c = new Counter()
                c.inc()
                c.inc()
                c.inc()
                return c.value()
              }
            }
            """, "None");
        assertSuccess(3, result);
    }

    // lets a local variable shadow a field of the same name
    @Test public void test4LetsALocalVariableShadowAFieldOfTheSameName() {
        var result = run("""

            class S {
              val x: Int
            public:
              def this() { this.x = 100 }
              def f(): Int { val x = 5; return x }
              static def main(args: String[]): Int = new S().f()
            }
            """, "None");
        assertSuccess(5, result);
    }

    // still rejects an instance field referenced from a static method
    @Test public void test5StillRejectsAnInstanceFieldReferencedFromAStaticMethod() {
        var result = run("""

            class C {
              val r: Int
            public:
              def this() { this.r = 1 }
              static def bad(): Int = r
              static def main(args: String[]): Int = bad()
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
