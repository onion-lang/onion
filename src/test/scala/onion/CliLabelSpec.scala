package onion

import org.scalatest.funsuite.AnyFunSuite

/**
 * #3591: a bad value for a positional `main` argument said "invalid value for --b", a
 * flag that does not exist; following it got "`b` is positional: pass the value without
 * `--b`". The generated code now passes a positional as `<b>`, and the error names it so,
 * as the usage line does. A flag keeps its `--kebab-name`.
 */
class CliLabelSpec extends AnyFunSuite:
  test("a positional is named as the usage line shows it"):
    assert(Cli.label("<b>") == "<b>")
    assert(Cli.label("<inputFile>") == "<inputFile>")

  test("a flag keeps its kebab-case spelling"):
    assert(Cli.label("count") == "--count")
    assert(Cli.label("inputFile") == "--input-file")
