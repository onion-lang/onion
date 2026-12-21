package onion.compiler.tools;

import org.junit.Test;

/** An untyped lambda picks the Onion function type over a SAM interface for a constructor,
 *  as it does for a method (#3092). */
public class CtorLambdaFunctionOverloadSpec extends ShellTest {
    // constructor overloaded on Function1 and java.util.function.Function

    // takes the Onion function type for an untyped lambda
    @Test public void test1TakesTheOnionFunctionTypeForAnUntypedLambda() {
        var r = run("""
            import { java.util.function.Function }
            class A {
            public:
              val tag: Int
              def this(f: onion.Function1[String, String]) { this.tag = 1 }
              def this(f: Function[String, String]) { this.tag = 2 }
            }
            def main(args: String[]): Int {
              return new A((s) -> s + "!").tag
            }\
            """, "None");
        assertSuccess(1, r);
    }
}
