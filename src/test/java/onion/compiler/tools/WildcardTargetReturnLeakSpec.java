package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression test for issue #1972: a lambda whose declared type carries an
 * unrelated wildcard type argument (`Function1[Int, ?]`) corrupted generic
 * type-parameter inference for a nested generic call in its body. The
 * wildcard's collapsed bound (`Object`) was unified against the already-
 * inferred, concrete type parameter from the nested call's own argument
 * (e.g. `Int`), producing a bogus E0000 ("type Int is expected, but type
 * Object is used") that named neither `?` nor `Object` in a way a reader
 * could connect back to the actual cause.
 */
public class WildcardTargetReturnLeakSpec extends ShellTest {
    // a wildcarded target type's irrelevant return slot

    // does not corrupt a nested generic call's own type-parameter inference (Int)
    @Test public void test1DoesNotCorruptANestedGenericCallSOwnTypeParameterInferenceInt() {
        var result = run("""

            def withT[T](body: Function0[T]): T = body.call()
            class Test {
            public:
              static def main(args: String[]): String {
                val f: Function1[Int, ?] = (v) -> withT { -> v * 2 }
                return "reached"
              }
            }
            """, "WildcardTargetReturnLeakInt.on");
        assertSuccess("reached", result);
    }

    // does not corrupt a nested generic call's own type-parameter inference (Boolean)
    @Test public void test2DoesNotCorruptANestedGenericCallSOwnTypeParameterInferenceBoolean() {
        var result = run("""

            def withT[T](body: Function0[T]): T = body.call()
            class Test {
            public:
              static def main(args: String[]): String {
                val f: Function1[Int, ?] = (v) -> withT { -> v > 0 }
                return "reached"
              }
            }
            """, "WildcardTargetReturnLeakBoolean.on");
        assertSuccess("reached", result);
    }
}
