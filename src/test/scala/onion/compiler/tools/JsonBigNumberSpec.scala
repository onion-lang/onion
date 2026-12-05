package onion.compiler.tools

import onion.tools.Shell

/**
 * #3323: `Json::parse` failed with "Invalid number format" on an integer beyond `Long`,
 * and read `1e400` as Infinity, which `Json::stringify` then wrote as `null`.
 * An integer beyond `Long` is now read as a `BigInteger` (the value round-trips);
 * a number whose magnitude is beyond `Double` is a parse error saying so.
 */
class JsonBigNumberSpec extends AbstractShellSpec {
  it("keeps an integer beyond Long through parse and stringify") {
    val result = shell.run(
      """
        |import { onion.Json; }
        | static def main(args: String[]): String {
        |   return Json::stringify(Json::parse("[18446744073709551615, -12345678901234567890, 7]"))
        | }
      """.stripMargin, "None", Array())
    assert(Shell.Success("[18446744073709551615,-12345678901234567890,7]") == result)
  }

  it("rejects a number beyond Double instead of reading it as Infinity") {
    val result = shell.run(
      """
        |import { onion.Json; }
        | static def main(args: String[]): String {
        |   var out = ""
        |   foreach s in ["1e400", "[-1e400]"] {
        |     try { out = out + Json::stringify(Json::parse(s)) + ";" }
        |     catch e: Exception { out = out + (if e.message().contains("out of range") { "range" } else { e.message() }) + ";" }
        |   }
        |   return out
        | }
      """.stripMargin, "None", Array())
    assert(Shell.Success("range;range;") == result)
  }
}
