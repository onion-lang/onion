package onion.compiler.tools

import onion.tools.Shell

/**
 * DateTime::of rejects an impossible date with an IllegalArgumentException that
 * names the function, not a raw java.time.DateTimeException (#3567).
 */
class DateTimeOfSpec extends AbstractShellSpec {
  private def message(call: String): Shell.Result =
    shell.run(
      s"""def main(args: String[]): String {
         |  try { $call; return "no-throw" }
         |  catch e: IllegalArgumentException { return e.getMessage() }
         |}""".stripMargin, "None", Array())

  describe("DateTime::of (#3567)") {
    it("names the month length for a day past the month's end") {
      assert(message("DateTime::of(2026, 2, 30)") ==
        Shell.Success("DateTime::of: 2026-02-30 is not a date (February 2026 has 28 days)"))
    }
    it("knows a leap February") {
      assert(message("DateTime::of(2028, 2, 30)") ==
        Shell.Success("DateTime::of: 2028-02-30 is not a date (February 2028 has 29 days)"))
    }
    it("reports an out-of-range month") {
      assert(message("DateTime::of(2026, 13, 1)") ==
        Shell.Success("DateTime::of: month 13 is out of range (1-12)"))
    }
    it("reports an out-of-range time field in the 6-argument form") {
      assert(message("DateTime::of(2026, 1, 1, 24, 0, 0)") ==
        Shell.Success("DateTime::of: hour 24 is out of range (0-23)"))
    }
    it("reports a day below 1 as out of range, not as a double-dash date (#3586)") {
      assert(message("DateTime::of(2026, 1, -1)") ==
        Shell.Success("DateTime::of: day -1 is out of range (1-31)"))
      assert(message("DateTime::of(2026, 1, 0)") ==
        Shell.Success("DateTime::of: day 0 is out of range (1-31)"))
    }
    it("reports a day above 31 as out of range (#3586)") {
      assert(message("DateTime::of(2026, 1, 32)") ==
        Shell.Success("DateTime::of: day 32 is out of range (1-31)"))
    }
    it("still accepts a valid date") {
      val r = shell.run(
        """def main(args: String[]): String {
          |  return DateTime::format(DateTime::of(2028, 2, 29, 23, 59, 59))
          |}""".stripMargin, "None", Array())
      assert(r == Shell.Success("2028-02-29T23:59:59"))
    }
  }
}
