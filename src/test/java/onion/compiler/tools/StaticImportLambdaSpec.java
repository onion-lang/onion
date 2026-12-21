package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #2667: a static-imported function did not give an untyped lambda argument its
 * parameter types. `Colls::takeWhile(xs) { v -> v < 3 }` compiled, while the same call
 * after `import { onion.Colls::* }`, written `takeWhile(xs) { v -> v < 3 }`, was E0052.
 * (The issue was reported against `onion.Maps`, which is gone.)
 */
public class StaticImportLambdaSpec extends ShellTest {
    // An untyped lambda passed to a static-imported function

    // takes its parameter types from a class-level import, as a trailing lambda
    @Test public void test1TakesItsParameterTypesFromAClassLevelImportAsATrailingLambda() {
        var result = run("""
            import { onion.Colls::* }
            class T {
            public:
              static def main(args: String[]): Object {
                val xs = [1, 2, 3]
                return takeWhile(xs) { v -> v < 3 }.toString()
              }
            }
            """, "None");
        assertSuccess("[1, 2]", result);
    }

    // takes its parameter types as a positional argument
    @Test public void test2TakesItsParameterTypesAsAPositionalArgument() {
        var result = run("""
            import { onion.Colls::* }
            class T {
            public:
              static def main(args: String[]): Object {
                val xs = [1, 2, 3]
                return takeWhile(xs, (v) -> v < 3).toString()
              }
            }
            """, "None");
        assertSuccess("[1, 2]", result);
    }

    // takes its parameter types from a single-method import
    @Test public void test3TakesItsParameterTypesFromASingleMethodImport() {
        var result = run("""
            import { onion.Colls::takeWhile }
            class T {
            public:
              static def main(args: String[]): Object {
                val xs = [1, 2, 3]
                return takeWhile(xs) { v -> v < 3 }.toString()
              }
            }
            """, "None");
        assertSuccess("[1, 2]", result);
    }

    // picks the imported class whose overload fits the other arguments
    @Test public void test4PicksTheImportedClassWhoseOverloadFitsTheOtherArguments() {
        var result = run("""
            import {
              onion.Strings::*
              onion.Colls::*
            }
            class T {
            public:
              static def main(args: String[]): Object {
                val xs = [1, 2, 3]
                return count(xs) { v -> v > 1 }.toString()
              }
            }
            """, "None");
        assertSuccess("2", result);
    }

    // works for Colls::sumBy
    @Test public void test5WorksForCollsSumBy() {
        var result = run("""
            import { onion.Colls::* }
            class T {
            public:
              static def main(args: String[]): Object {
                val xs = [1, 2, 3]
                return sumBy(xs) { x -> x * 2 }
              }
            }
            """, "None");
        assertSuccess(12.0, result);
    }

    // still fails to compile when no imported function has that name
    @Test public void test6StillFailsToCompileWhenNoImportedFunctionHasThatName() {
        var result = run("""
            import { onion.Colls::* }
            class T {
            public:
              static def main(args: String[]): Object {
                val m = ["a": 1]
                return noSuchFunction(m) { v -> v }
              }
            }
            """, "None");
        assertFailure(-1, result);
    }
}
