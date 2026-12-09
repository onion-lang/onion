package onion.compiler.tools

import onion.tools.Shell

/** `main(name: String? = null, c: Char = 'x')` reads both from the command line (#2576). */
class CliCharOptionalStringSpec extends AbstractShellSpec {
  private def run(expectName: String, expectChar: String, args: String*) =
    shell.run(
      s"""def main(name: String? = null, c: Char = 'a'): void {
         |  val seen: String = if name == null { "null" } else { name }
         |  if seen != "$expectName" || ("" + c) != "$expectChar" { throw new RuntimeException("got " + seen + "/" + c) }
         |}
         |""".stripMargin, "None", args.toArray)

  describe("auto-CLI Char and String? parameters") {
    it("bind their defaults when the flags are omitted") {
      assert(run("null", "a").isInstanceOf[Shell.Success])
    }
    it("read a String? flag and a Char flag") {
      assert(run("bob", "z", "--name", "bob", "--c", "z").isInstanceOf[Shell.Success])
    }
  }
}
