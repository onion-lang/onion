package onion.compiler.tools

import onion.tools.Shell

/** Input left over after the term inside `#{...}` is a syntax error (#3207). */
class InterpolationLeftoverSpec extends AbstractShellSpec {
  private def run(body: String) =
    shell.run(s"def main(args: String[]): Int {\n  $body\n  return 0\n}", "None", Array())
  describe("leftover input inside #{...}") {
    it("rejects a second expression")(assert(Shell.Failure(-1) == run("""IO::println("A#{ 1 2 }")""")))
    it("rejects a semicolon")(assert(Shell.Failure(-1) == run("""IO::println("D#{ 1; 2 }")""")))
    it("still accepts a plain expression")(assert(Shell.Success(0) == run("""IO::println("A#{ 1 + 2 }")""")))
  }
}
