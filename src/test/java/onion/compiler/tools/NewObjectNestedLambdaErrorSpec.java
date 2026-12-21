package onion.compiler.tools;

import org.junit.Test;

/**
 * A type error inside a lambda must be reported when the lambda goes to a call that is itself
 * a constructor argument (`new K(call { ... })`). The constructor muted errors while typing its
 * arguments and kept the result, so the program compiled and then failed with a VerifyError,
 * or ran code that was never type-checked (#3178; the method-call shape was #3174).
 */
public class NewObjectNestedLambdaErrorSpec extends ShellTest {
    private static final String defs = """
            class K {
              val s: String
            public:
              def this(s: String) { this.s = s }
              def get(): String = s
            }
            record R(s: String)
            def call(f: (Int) -> String): String = f(1)
            """;
    // a type error in a lambda nested in a constructor argument (#3178)

    // is E0000 for new K(call { ... })
    @Test public void test1IsE0000ForNewKCall() {
        org.junit.Assert.assertEquals(java.util.List.of("E0000"), errorCodes(defs + "println(new K(call { x -> val n: Int = \"s\"; \"got \" + (n + 1) }).get())\n", "test.on", 10));
    }

    // is E0000 when assigned to a typed val
    @Test public void test2IsE0000WhenAssignedToATypedVal() {
        org.junit.Assert.assertEquals(java.util.List.of("E0000"), errorCodes(defs + "val k: K = new K(call { x -> val n: Int = \"s\"; \"y\" })\n", "test.on", 10));
    }

    // is E0000 for a record constructor
    @Test public void test3IsE0000ForARecordConstructor() {
        org.junit.Assert.assertEquals(java.util.List.of("E0000"), errorCodes(defs + "val r = new R(call { x -> val n: Int = \"s\"; \"y\" })\n", "test.on", 10));
    }

    // still compiles a correct lambda
    @Test public void test4StillCompilesACorrectLambda() {
        org.junit.Assert.assertTrue(errorCodes(defs + "val k = new K(call { x -> \"v\" + x })\nprintln(k.get())\n", "test.on", 10).isEmpty());
    }
}
