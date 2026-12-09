package onion.compiler.tools

import onion.tools.Shell

/** Unary `-` on a Byte, Short or Char is an Int; literals keep their type (#2317, #2318). */
class UnaryMinusNarrowSpec extends AbstractShellSpec {
  private def run(body: String) =
    shell.run("def main(args: String[]): Int {\n" + body + "\n}", "None", Array())

  describe("unary minus on a narrow integer") {
    it("is an Int: -b agrees with 0 - b") {
      assert(Shell.Success(100) == run("val b: Byte = ((0 - 100) as Byte)\nval n: Int = -b\nreturn n"))
    }
    it("is no longer assignable to a Byte without a cast") {
      assert(Shell.Failure(-1) == run("val b: Byte = ((0 - 100) as Byte)\nval n: Byte = -b\nreturn 0"))
    }
    it("can be cast back") {
      assert(Shell.Success(100) == run("val b: Byte = ((0 - 100) as Byte)\nval n: Byte = ((-b) as Byte)\nreturn n"))
    }
    it("keeps -128B and -32768S as a Byte and a Short") {
      assert(Shell.Success(1) == run("val h: Byte = -128B\nval s: Short = -32768S\nreturn if h == (0 - 128) && s == (0 - 32768) { 1 } else { 0 }"))
    }
    it("makes -c on a Char an Int") {
      assert(Shell.Success(97) == run("val c: Char = 'a'\nval i: Int = -c\nreturn 0 - i"))
    }
  }
}
