package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for calling Java varargs APIs and static interface methods.
 * Covers: vararg flag detection on loaded methods, argument packing,
 * fixed-arity-over-varargs overload phasing, InterfaceMethodref emission
 * for static interface methods, and the array-cache fix that kept type
 * variables from leaking across method signatures.
 */
public class VarargsInteropSpec extends ShellTest {
    // Java varargs interop

    // calls String.format with varargs
    @Test public void test1CallsStringFormatWithVarargs() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return String::format("x=%d, y=%s", 42, "hello")
              }
            }
            """, "StringFormat.on");
        assertSuccess("x=42, y=hello", result);
    }

    // calls Arrays.asList with spread arguments
    @Test public void test2CallsArraysAsListWithSpreadArguments() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = Arrays::asList("a", "b", "c")
                return xs.get(0) + xs.get(2) + xs.size()
              }
            }
            """, "ArraysAsList.on");
        assertSuccess("ac3", result);
    }

    // prefers the fixed-arity overload of List.of
    @Test public void test3PrefersTheFixedArityOverloadOfListOf() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = List::of(1, 2, 3)
                return xs.size()
              }
            }
            """, "ListOfFixedArity.on");
        assertSuccess(3, result);
    }

    // falls back to the vararg overload of List.of beyond ten arguments
    @Test public void test4FallsBackToTheVarargOverloadOfListOfBeyondTenArguments() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = List::of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12)
                return xs.size()
              }
            }
            """, "ListOfVararg.on");
        assertSuccess(12, result);
    }

    // calls static interface methods (Path.of) without IncompatibleClassChangeError
    @Test public void test5CallsStaticInterfaceMethodsPathOfWithoutIncompatibleClassChangeError() {
        var result = run("""

            import { java.nio.file.Path }
            class Test {
            public:
              static def main(args: String[]): String {
                val p = Path::of("tmp", "foo", "bar.txt")
                return p.getFileName().toString()
              }
            }
            """, "PathOf.on");
        assertSuccess("bar.txt", result);
    }

    // calls a vararg method with zero variable arguments
    @Test public void test6CallsAVarargMethodWithZeroVariableArguments() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                return String::format("plain")
              }
            }
            """, "VarargZeroArgs.on");
        assertSuccess("plain", result);
    }
}
