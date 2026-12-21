package onion.compiler.tools;

import org.junit.Test;

/**
 * A generic method whose parameter contains a nullable type parameter (`List[T?]`)
 * now infers T from the argument (issue #254). Previously `unify` had no case for a
 * NullableType formal, so `T?` bound nothing and T defaulted to Object, rejecting an
 * otherwise-matching `List[String?]` argument.
 */
public class NullableTypeParamInferenceSpec extends ShellTest {

    // infers T from a List[T?] argument and finds the first non-null
    @Test public void test1InfersTFromAListTArgumentAndFindsTheFirstNonNull() {
        assertSuccess("hit", run("def firstNonNull[T](xs: List[T?]): T? { foreach x: T? in xs { if x != null { return x } }\n return null }\ndef main(args: String[]): String { val a: List[String?] = [null, \"hit\", null]\n return firstNonNull(a) ?: \"MISS\" }", "None"));
    }

    // infers T from a List[T?] argument returning null
    @Test public void test2InfersTFromAListTArgumentReturningNull() {
        assertSuccess("none", run("def firstNonNull[T](xs: List[T?]): T? { return xs.get(0) }\ndef main(args: String[]): String { val a: List[String?] = [null, \"hit\"]\n return firstNonNull(a) ?: \"none\" }", "None"));
    }

    // still infers T from a non-nullable List[T]
    @Test public void test3StillInfersTFromANonNullableListT() {
        assertSuccess("a", run("def firstOf[T](xs: List[T]): T = xs.get(0)\ndef main(args: String[]): String = firstOf([\"a\", \"b\"])", "None"));
    }
}
