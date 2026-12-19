package onion.compiler.tools

import onion.tools.Shell

/**
 * The library methods that read `null` as "empty" take a nullable value, and are still
 * methods on the non-null receiver. Before `Strings`, `Codec`, `Hash`, `Text`, `Stats` and
 * `Scalars` were written in Onion, a `String?` argument was E0005 although `null` worked.
 */
class NullSafeStdlibArgumentSpec extends AbstractShellSpec {

  private def run(body: String): Shell.Result =
    shell.run(
      "class Test {\npublic:\n  static def main(args: String[]): String {\n" + body + "\n  }\n}\n",
      "NullSafeStdlibArgument.on", Array())

  describe("a null-safe library method") {
    it("takes a nullable variable") {
      assert(run(
        """val s: String? = null
          |val xs: List[Int]? = null
          |return "[" + Strings::trim(s) + Strings::isBlank(s) + Codec::hexEncode(s) +
          |  Hash::md5(s).length() + Text::dedent(s) + Stats::average(xs) + Scalars::isBoolean(s) + "]"
          |""".stripMargin) == Shell.Success("[true320.0false]"))
    }

    it("takes a literal null") {
      assert(run("""return "[" + Strings::upper(null) + Codec::base64Encode(null) + Strings::toIntOr(null, 7) + "]"""")
        == Shell.Success("[7]"))
    }

    it("is still a method on a non-null receiver") {
      assert(run("""return "ab".upper() + "|" + "a".base64Encode() + "|" + " x ".trim() + "|" + "7".toIntOr(0)""")
        == Shell.Success("AB|YQ==|x|7"))
    }

    it("is reached through ?. on a nullable receiver") {
      assert(run(
        """val s: String? = "ab"
          |val n: String? = null
          |return "" + s?.upper() + "|" + n?.upper()
          |""".stripMargin) == Shell.Success("AB|null"))
    }
  }
}
