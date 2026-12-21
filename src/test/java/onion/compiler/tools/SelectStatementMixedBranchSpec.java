package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #297: a `select` used as a STATEMENT (its value unused) must behave
 * like an if/else statement — a mix of value-returning and void case branches
 * is allowed and the whole select is a void statement. In EXPRESSION position a
 * void branch where a value is required must STILL be rejected.
 */
public class SelectStatementMixedBranchSpec extends ShellTest {
    // select in statement position (issue #297)

    // (a) allows a mix of value-returning and void case branches
    @Test public void test1AAllowsAMixOfValueReturningAndVoidCaseBranches() {
        var result = run("""

            class Test {
              val env: java.util.HashMap[String, Integer]
            public:
              def this { this.env = new java.util.HashMap[String, Integer]() }
              def exec(n: Int): void {
                select n {
                  case 1: env.put("a", 1)
                  else:   IO::println("x")
                }
              }
              static def main(args: String[]): Int {
                val t = new Test();
                t.exec(1);
                t.exec(2);
                return 42;
              }
            }
            """, "SelectStmtMixed.on");
        assertSuccess(42, result);
    }

    // (b) still rejects a void branch where a value is required (val x = select ...)
    @Test public void test2BStillRejectsAVoidBranchWhereAValueIsRequiredValXSelect() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val x = select 1 {
                  case 1: 5
                  else:   IO::println("")
                };
                return 0;
              }
            }
            """, "SelectExprVoid.on");
        assertFailure(-1, result);
    }

    // (b2) still rejects a void branch in a returned select where a value is required
    @Test public void test3B2StillRejectsAVoidBranchInAReturnedSelectWhereAValueIsRequired() {
        var result = run("""

            class Test {
            public:
              static def f(n: Int): Int {
                return select n {
                  case 1: 5
                  else:   IO::println("")
                };
              }
              static def main(args: String[]): Int {
                return f(1);
              }
            }
            """, "SelectReturnVoid.on");
        assertFailure(-1, result);
    }

    // (c) an exhaustive value-select-as-expression still returns its value
    @Test public void test4CAnExhaustiveValueSelectAsExpressionStillReturnsItsValue() {
        var result = run("""

            class Test {
            public:
              static def classify(n: Int): String {
                return select n {
                  case 1: "one"
                  case 2: "two"
                  else:   "many"
                };
              }
              static def main(args: String[]): String {
                return classify(1) + "," + classify(2) + "," + classify(9);
              }
            }
            """, "SelectExprValue.on");
        assertSuccess("one,two,many", result);
    }

    // (d) an all-void statement select still works
    @Test public void test5DAnAllVoidStatementSelectStillWorks() {
        var result = run("""

            class Test {
            public:
              def exec(n: Int): void {
                select n {
                  case 1: IO::println("one")
                  case 2: IO::println("two")
                  else:   IO::println("many")
                }
              }
              static def main(args: String[]): Int {
                val t = new Test();
                t.exec(1);
                t.exec(2);
                t.exec(3);
                return 7;
              }
            }
            """, "SelectStmtAllVoid.on");
        assertSuccess(7, result);
    }

    // (e) a non-exhaustive sealed select in statement position still errors (E0042)
    @Test public void test6EANonExhaustiveSealedSelectInStatementPositionStillErrorsE0042() {
        var result = run("""

            sealed interface Shape {}
            record Circle(r: Int) conforms Shape
            record Square(s: Int) conforms Shape
            class Test {
            public:
              static def area(sh: Shape): void {
                select sh {
                  case c is Circle: IO::println("circle")
                }
              }
              static def main(args: String[]): Int {
                return 0;
              }
            }
            """, "SelectSealedNonExhaustive.on");
        assertFailure(-1, result);
    }
}
