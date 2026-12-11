package onion.compiler.tools

import onion.tools.Shell

/** Tests for the onion.Args command-line parsing stdlib. */
class ArgsSpec extends AbstractShellSpec {

  describe("Args") {
    it("parses flags, options and positionals") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.flag("verbose") + ":" + o.option("output", "default.txt") +
          |      ":" + o.intOption("n", 1) + ":" + o.positional()
          |  }
          |}
          |""".stripMargin,
        "ArgsBasic.on",
        Array("--verbose", "--output=out.txt", "--n", "5", "a.on", "b.on")
      )
      assert(Shell.Success("true:out.txt:5:[a.on, b.on]") == result)
    }

    it("handles short flags and the -- separator") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.flag("v") + ":" + o.flag("x") + ":" + o.positional()
          |  }
          |}
          |""".stripMargin,
        "ArgsShort.on",
        Array("-vx", "--", "--not-a-flag")
      )
      assert(Shell.Success("true:true:[--not-a-flag]") == result)
    }

    it("accepts a negative number as a --name value instead of misreading it as a new flag") {
      // --count -5 used to leave "count" as a bare flag (no value) and split "-5" into
      // single-character short flags "5", silently losing the negative value.
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.option("count") + ":" + o.intOption("count", -999) + ":" + o.flag("5")
          |  }
          |}
          |""".stripMargin,
        "ArgsNegativeValue.on",
        Array("--count", "-5")
      )
      assert(Shell.Success("-5:-5:false") == result)
    }

    it("rejects a non-integer --name value instead of silently using the default (#2881)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    try {
          |      return "" + o.intOption("count", 3)
          |    } catch e: IllegalArgumentException {
          |      return e.getMessage()
          |    }
          |  }
          |}
          |""".stripMargin,
        "ArgsBadInt.on",
        Array("--count", "abc")
      )
      assert(Shell.Success("invalid value for --count: 'abc' (expected Int)") == result)
    }

    it("rejects a bare --name with no value instead of using the default (#3081)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    try {
          |      return "" + o.intOption("count", 3)
          |    } catch e: IllegalArgumentException {
          |      return e.getMessage()
          |    }
          |  }
          |}
          |""".stripMargin,
        "ArgsBareInt.on",
        Array("--count")
      )
      assert(Shell.Success("missing value for --count (expected Int)") == result)
    }

    it("still uses the default when the option is absent (#2881)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return "" + o.intOption("count", 3)
          |  }
          |}
          |""".stripMargin,
        "ArgsAbsentInt.on",
        Array[String]()
      )
      assert(Shell.Success("3") == result)
    }

    it("keeps a bare negative number as a positional, not a short flag (#3536)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.flag("v") + ":" + o.flag("3") + ":" + o.positional()
          |  }
          |}
          |""".stripMargin,
        "ArgsNegativePositional.on",
        Array("-v", "-3", "file.txt", "-2.5")
      )
      assert(Shell.Success("true:false:[-3, file.txt, -2.5]") == result)
    }

    it("accepts a negative decimal as a --name value") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.option("threshold")
          |  }
          |}
          |""".stripMargin,
        "ArgsNegativeDecimalValue.on",
        Array("--threshold", "-3.14")
      )
      assert(Shell.Success("-3.14") == result)
    }

    it("does not alias a short flag to a long flag's name") {
      // Args.java's class Javadoc used to read "--verbose / -v style" next to the
      // flag("verbose") example, which reads as though -v sets flag("verbose").
      // It doesn't: a short flag is registered under its own single-character
      // name, independently of any long flag with a similar-sounding name.
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.flag("verbose") + ":" + o.flag("v")
          |  }
          |}
          |""".stripMargin,
        "ArgsShortNotLongAlias.on",
        Array("-v")
      )
      assert(Shell.Success("false:true") == result)
    }

    it("gives the value of --flag value back to positional() when only flag() asks (#2878)") {
      val src =
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.flag("verbose") + ":" + o.positional()
          |  }
          |}
          |""".stripMargin
      assert(Shell.Success("true:[a.txt, b.txt]") ==
        shell.run(src, "ArgsLazyFlag.on", Array("--verbose", "a.txt", "b.txt")))
      assert(Shell.Success("true:[x, a.txt]") ==
        shell.run(src, "ArgsLazyFlag2.on", Array("x", "--verbose", "a.txt")))
    }

    it("keeps --name value as an option when the script asks option() (#2878)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    return o.flag("out") + ":" + o.option("out", "none") + ":" + o.positional()
          |  }
          |}
          |""".stripMargin,
        "ArgsLazyOption.on",
        Array("--out", "o.txt", "a.txt")
      )
      assert(Shell.Success("true:o.txt:[a.txt]") == result)
    }

    it("toString shows the reading positional() gives, not the unresolved one (#3034)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val o = Args::parse(args)
          |    val before = o.toString()
          |    o.flag("verbose")
          |    return before + "|" + o.toString()
          |  }
          |}
          |""".stripMargin,
        "ArgsToString.on",
        Array("--verbose", "a.txt", "b.txt")
      )
      assert(Shell.Success(
        "Args(options={verbose=a.txt}, flags=[], positional=[b.txt])|" +
        "Args(options={}, flags=[verbose], positional=[a.txt, b.txt])") == result)
    }
  }
}
