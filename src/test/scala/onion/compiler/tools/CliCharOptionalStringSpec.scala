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

/** `main(mode: Mode = Mode::FAST)` reads an enum of the same file from the command line (#2576). */
class CliEnumParameterSpec extends AbstractShellSpec {
  private def run(args: String*) =
    shell.run(
      """enum Mode { FAST, SLOW }
        |def main(mode: Mode = Mode::FAST): void {
        |  val ok: Boolean = mode == Mode::SLOW
        |  IO::println(mode)
        |}
        |""".stripMargin, "None", args.toArray)

  describe("auto-CLI enum parameter") {
    it("compiles and binds its default") {
      assert(run().isInstanceOf[Shell.Success])
    }
    it("reads a constant name, without regard to case") {
      assert(run("--mode", "slow").isInstanceOf[Shell.Success])
    }
    it("is still E0094 for a class that is not an enum of the file") {
      val r = shell.run("class Foo { }\ndef main(f: Foo): void { }\n", "None", Array[String]())
      assert(r == Shell.Failure(-1))
    }
  }
}
