package onion.compiler.tools;

import org.junit.Test;

/**
 * `case x is Outer.Inner:` in a select expression should parse the dotted type
 * name as a single reference type. The bug was that `raw_type()` in both the
 * JavaCC grammar and the handwritten fast-path parser stopped consuming dots
 * when the next token after `.ID` was `:` (the case-arm separator), so
 * `Result.Ok` was parsed as just `Result`, leaving `.Ok:` as a syntax error.
 */
public class DottedTypePatternSpec extends ShellTest {

    // parses a dotted type name in a case-is pattern (Result.Ok)
    @Test public void test1ParsesADottedTypeNameInACaseIsPatternResultOk() {
        assertSuccess("ok:42", run("""
            def main(args: String[]): String {
              val r: Result[Int, String] = Result::ok(42)
              return select r {
                case ok is Result.Ok: "ok:" + ok.value()
                else: "other"
              }
            }
            """, "DottedTypePattern.on"));
    }

    // parses a dotted type name in a case-is pattern (Result.Err)
    @Test public void test2ParsesADottedTypeNameInACaseIsPatternResultErr() {
        assertSuccess("err:oops", run("""
            def main(args: String[]): String {
              val r: Result[Int, String] = Result::err("oops")
              return select r {
                case err is Result.Err: "err:" + err.error()
                else: "other"
              }
            }
            """, "DottedTypePatternErr.on"));
    }

    // parses Option.Some in case-is pattern
    @Test public void test3ParsesOptionSomeInCaseIsPattern() {
        assertSuccess("some:hello", run("""
            def main(args: String[]): String {
              val o: Option[String] = Option::some("hello")
              return select o {
                case s is Option.Some: "some:" + s.value()
                else: "none"
              }
            }
            """, "DottedOptionPattern.on"));
    }

    // parses Option.None in case-is pattern
    @Test public void test4ParsesOptionNoneInCaseIsPattern() {
        assertSuccess("none", run("""
            def main(args: String[]): String {
              val o: Option[String] = Option::none()
              return select o {
                case n is Option.None: "none"
                else: "some"
              }
            }
            """, "DottedOptionNonePattern.on"));
    }

    // parses a three-segment dotted type in case-is (onion.Result.Ok)
    @Test public void test5ParsesAThreeSegmentDottedTypeInCaseIsOnionResultOk() {
        assertSuccess("ok:7", run("""
            def main(args: String[]): String {
              val r: Result[Int, String] = Result::ok(7)
              return select r {
                case ok is onion.Result.Ok: "ok:" + ok.value()
                else: "other"
              }
            }
            """, "ThreeSegmentDottedType.on"));
    }

    // resolves a dotted type in an is-expression (not a case arm)
    @Test public void test6ResolvesADottedTypeInAnIsExpressionNotACaseArm() {
        assertSuccess("true", run("""
            def main(args: String[]): String {
              val r: Result[Int, String] = Result::ok(1)
              return "" + (r is Result.Ok)
            }
            """, "IsExprDottedType.on"));
    }

    // resolves false for an is-expression on the wrong subtype
    @Test public void test7ResolvesFalseForAnIsExpressionOnTheWrongSubtype() {
        assertSuccess("false", run("""
            def main(args: String[]): String {
              val r: Result[Int, String] = Result::ok(1)
              return "" + (r is Result.Err)
            }
            """, "IsExprDottedTypeFalse.on"));
    }

    // parses both dotted type patterns as arms (select as expression via else)
    @Test public void test8ParsesBothDottedTypePatternsAsArmsSelectAsExpressionViaElse() {
        assertSuccess("ok:99", run("""
            def main(args: String[]): String {
              val r: Result[Int, String] = Result::ok(99)
              return select r {
                case ok is Result.Ok: "ok:" + ok.value()
                case err is Result.Err: "err:" + err.error()
                else: "other"
              }
            }
            """, "DottedTwoPatternExpr.on"));
    }
}
