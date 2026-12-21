package onion.compiler.tools;

import org.junit.Test;

/**
 * Non-null assertion expr!!: strips one level of nullability, throwing
 * NullPointerException when the value is actually null.
 */
public class NotNullAssertionSpec extends ShellTest {
    // Non-null assertion !!

    // unwraps a nullable value and allows direct dereference
    @Test public void test1UnwrapsANullableValueAndAllowsDirectDereference() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val maybe: String? = "hello"
                return "" + maybe!!.length()
              }
            }
            """, "BangDeref.on");
        assertSuccess("5", result);
    }

    // throws NullPointerException when the value is null
    @Test public void test2ThrowsNullPointerExceptionWhenTheValueIsNull() {
        var result = run("""

            class Test {
            public:
              static def len(s: String?): Int { return s!!.length() }
              static def main(args: String[]): String {
                try {
                  return "" + Test::len(null)
                } catch e: NullPointerException {
                  return "NPE"
                }
              }
            }
            """, "BangThrows.on");
        assertSuccess("NPE", result);
    }

    // unwraps a nullable type variable inside a generic body
    @Test public void test3UnwrapsANullableTypeVariableInsideAGenericBody() {
        var result = run("""

            class Box[T] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def force(): String { return this.item!!.toString() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new Box[String?]("forced").force()
              }
            }
            """, "BangGeneric.on");
        assertSuccess("forced", result);
    }

    // assigns the unwrapped type
    @Test public void test4AssignsTheUnwrappedType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val maybe: String? = "typed"
                val sure: String = maybe!!
                return sure
              }
            }
            """, "BangAssign.on");
        assertSuccess("typed", result);
    }
}
