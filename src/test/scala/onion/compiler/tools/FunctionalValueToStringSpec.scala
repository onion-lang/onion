package onion.compiler.tools

import onion.tools.Shell

/**
 * Issue #3615: an `Option`, `Result` or `Outcome` printed in Java's record form
 * (`Some[value=1]`, `None[]`), unlike an Onion record (`Circle(radius=1.0)`).
 * They now print the Onion way.
 */
class FunctionalValueToStringSpec extends AbstractShellSpec {

  describe("Option, Result and Outcome print like an Onion record (#3615)") {
    it("the issue's repro") {
      val result = shell.run(
        """import { onion.Option; onion.Result; onion.Outcome }
          |record Circle(radius: Double)
          |def main(args: String[]): String =
          |  "" + new Circle(1.0) + " " + Option::some(1) + " " + Option::none() + " " +
          |  Result::ok(2) + " " + Result::err("bad") + " " + Outcome::ok("x") + " " +
          |  do[Option] { a <- Option::some(3); b <- Option::some(4); yield a + b }
          |""".stripMargin,
        "FunctionalToString.on",
        Array()
      )
      assert(Shell.Success(
        "Circle(radius=1.0) Some(value=1) None() Ok(value=2) Err(error=bad) Ok(value=x) Some(value=7)"
      ) == result)
    }
  }
}
