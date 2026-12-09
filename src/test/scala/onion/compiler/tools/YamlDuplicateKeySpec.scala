package onion.compiler.tools

import onion.tools.Shell

/** A repeated key is an error, not a silent last-wins (#3002). */
class YamlDuplicateKeySpec extends AbstractShellSpec {
  private def rejects(yaml: String): Shell.Result =
    shell.run(
      s"""
        | static def main(args: String[]): Int {
        |   try {
        |     Yaml::parse("$yaml")
        |     return -1
        |   } catch e: Yaml.YamlParseException {
        |     return 1
        |   }
        | }
      """.stripMargin, "None", Array())

  it("rejects a key repeated in a mapping") {
    assert(Shell.Success(1) == rejects("a: 1\\na: 2\\n"))
  }
  it("rejects a key repeated inside one sequence item") {
    assert(Shell.Success(1) == rejects("- a: 1\\n  a: 2\\n"))
  }
  it("still reads the same key in two sequence items") {
    assert(Shell.Success(-1) == rejects("- a: 1\\n- a: 2\\n"))
  }
}
