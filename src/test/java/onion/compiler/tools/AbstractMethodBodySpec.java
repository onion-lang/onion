package onion.compiler.tools;

import org.junit.Test;

/**
 * An explicitly `abstract` method with a body is rejected (E0072): the body would
 * be dropped at codegen (silently ignored). An interface DEFAULT method (a body
 * with no `abstract` keyword) and a bodiless abstract method are unaffected.
 */
public class AbstractMethodBodySpec extends ShellTest {

    // rejects an abstract method that has a body
    @Test public void test1RejectsAnAbstractMethodThatHasABody() {
        var result = run("""

             abstract class B {
             public:
               abstract def foo(): Int { return 99 }
             }
             class I extends B { public: override def foo(): Int = 1 }
             static def main(args: String[]): Int { return new I().foo() }
            \s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
    }

    // reports the E0072 code specifically (not just a generic failure)
    @Test public void test2ReportsTheE0072CodeSpecificallyNotJustAGenericFailure() {
        org.junit.Assert.assertTrue(errorCodes("""

            abstract class B {
            public:
              abstract def foo(): Int { return 99 }
            }
            class I extends B { public: override def foo(): Int = 1 }
            """, "test.on", 10).contains("E0072"));
    }

    // allows a bodiless abstract method
    @Test public void test3AllowsABodilessAbstractMethod() {
        var result = run("""

             abstract class B {
             public:
               abstract def foo(): Int
             }
             class I extends B { public: override def foo(): Int = 7 }
             static def main(args: String[]): Int { return new I().foo() }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess(7, result);
    }

    // allows an interface default method (body, no abstract keyword)
    @Test public void test4AllowsAnInterfaceDefaultMethodBodyNoAbstractKeyword() {
        var result = run("""

             interface Greeter {
               def greet(): String { return "hi" }
             }
             class G conforms Greeter { }
             static def main(args: String[]): String { return (new G() as Greeter).greet() }
            \s\s\s\s\s\s\
            """, "None");
        assertSuccess("hi", result);
    }
}
