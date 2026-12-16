package onion.compiler.tools

import onion.tools.Shell

/** `case Result.Ok(v):` destructures a Java record, as an Onion record's pattern does (#1932). */
class JavaRecordPatternSpec extends AbstractShellSpec {
  private def run(body: String) =
    shell.run("import { onion.Result; onion.Option }\ndef main(args: String[]): Int {\n" + body + "\n}", "None", Array())

  private val okErr =
    """val r: Result[Int, String] = Result::ok(7)
      |return select r {
      |  case Result.Ok(v): v
      |  case Result.Err(e): 0 - 1
      |}""".stripMargin

  describe("a Java record pattern") {
    it("binds the component of the matching case") {
      assert(Shell.Success(7) == run(okErr))
    }
    it("takes the other case when the value is an Err") {
      assert(Shell.Success(-1) == run(okErr.replace("Result::ok(7)", "Result::err(\"x\")")))
    }
    it("binds the component at its type argument") {
      assert(Shell.Success(5) == run(
        """val r: Result[String, Int] = Result::err(5)
          |return select r {
          |  case Result.Ok(s): s.length
          |  case Result.Err(n): n + 0
          |}""".stripMargin))
    }
    it("is exhaustive over the record cases: a missing case is E0042") {
      assert(Shell.Failure(-1) == run(
        """val r: Result[Int, String] = Result::ok(1)
          |return select r {
          |  case Result.Ok(v): v
          |}""".stripMargin))
    }
    it("rejects a wrong number of bindings") {
      assert(Shell.Failure(-1) == run(
        """val r: Result[Int, String] = Result::ok(1)
          |return select r {
          |  case Result.Ok(a, b): a
          |  case Result.Err(e): 0
          |}""".stripMargin))
    }
    it("rejects a Java class that is not a record") {
      assert(Shell.Failure(-1) == run(
        """val r: Object = "s"
          |return select r {
          |  case java.lang.String(x): 1
          |  else: 0
          |}""".stripMargin))
    }
  }
}
