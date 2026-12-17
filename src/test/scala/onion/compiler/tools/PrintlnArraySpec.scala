package onion.compiler.tools

import java.io.{ByteArrayOutputStream, PrintStream}
import org.scalatest.funspec.AnyFunSpec

/** #3592: println/print of an array shows its elements, the way a List prints. */
class PrintlnArraySpec extends AnyFunSpec {
  private def captured(f: => Unit): String = {
    val buf = new ByteArrayOutputStream()
    val old = System.out
    System.setOut(new PrintStream(buf, true, "UTF-8"))
    try f finally System.setOut(old)
    buf.toString("UTF-8").replace("\r\n", "\n")
  }

  describe("IO.println with an array") {
    it("prints a String[] like a List") {
      assert(captured(onion.IO.println("a,b,c".split(","))) == "[a, b, c]\n")
    }
    it("prints primitive and nested arrays") {
      assert(captured(onion.IO.println(Array(0, 0, 0))) == "[0, 0, 0]\n")
      assert(captured(onion.IO.print(Array(Array("x"), Array("y", "z")))) == "[[x], [y, z]]")
    }
    it("leaves non-arrays and null unchanged") {
      assert(captured(onion.IO.println(java.util.List.of("a"))) == "[a]\n")
      assert(captured(onion.IO.println(null: Object)) == "null\n")
    }
  }
}
