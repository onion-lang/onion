package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #280: a local `val` declared without an initializer used to be silently
 * accepted; a later read yielded the JVM default (null/0) or a raw NPE with no
 * diagnostic. It must now be a compile error (E0069 VAL_REQUIRES_INITIALIZER),
 * while a `val` that IS initialized still compiles and runs normally.
 */
public class UninitializedValSpec extends ShellTest {
    // uninitialized local val (issue #280)

    // rejects an uninitialized local val that is later read
    @Test public void test1RejectsAnUninitializedLocalValThatIsLaterRead() {
        var result = run("""

            class UninitVal {
            public:
              static def main(args: String[]): Int {
                val x: String
                IO::println(x)
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "UninitVal.on");
        assertFailure(-1, result);
    }

    // rejects an uninitialized local val of primitive type
    @Test public void test2RejectsAnUninitializedLocalValOfPrimitiveType() {
        var result = run("""

            class UninitValInt {
            public:
              static def main(args: String[]): Int {
                val x: Int
                return x
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "UninitValInt.on");
        assertFailure(-1, result);
    }

    // rejects an uninitialized local val inside a nested block
    @Test public void test3RejectsAnUninitializedLocalValInsideANestedBlock() {
        var result = run("""

            class UninitValNested {
            public:
              static def main(args: String[]): Int {
                if true {
                  val y: Int
                  IO::println(y)
                }
                return 0
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "UninitValNested.on");
        assertFailure(-1, result);
    }

    // accepts a local val that is initialized at its declaration
    @Test public void test4AcceptsALocalValThatIsInitializedAtItsDeclaration() {
        var result = run("""

            class InitVal {
            public:
              static def main(args: String[]): Int {
                val x: Int = 42
                return x
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "InitVal.on");
        assertSuccess(42, result);
    }

    // still accepts a var declared without an initializer and assigned later
    @Test public void test5StillAcceptsAVarDeclaredWithoutAnInitializerAndAssignedLater() {
        var result = run("""

            class VarNoInit {
            public:
              static def main(args: String[]): Int {
                var x: Int
                x = 7
                return x
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "VarNoInit.on");
        assertSuccess(7, result);
    }

    // still accepts a field val initialized in the constructor
    @Test public void test6StillAcceptsAFieldValInitializedInTheConstructor() {
        var result = run("""

            class Box {
              val v: Int
            public:
              def this { v = 9 }
              def get(): Int = v
              static def main(args: String[]): Int {
                return new Box().get()
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "BoxField.on");
        assertSuccess(9, result);
    }
}
