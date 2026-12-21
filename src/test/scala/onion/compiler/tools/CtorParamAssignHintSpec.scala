package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource}
import java.io.StringReader

/** Assigning a plain constructor parameter in a method gets the same hint as reading one (#2515). */
class CtorParamAssignHintSpec extends AbstractShellSpec {
  describe("x = 4 in a method of class A(x: Int)") {
    it("is E0002 with the `var x` hint") {
      val src =
        """class A(x: Int) {
          |public:
          |  def f: Int { x = 4; return 1 }
          |}
          |def main(args: String[]): Int = new A(1).f""".stripMargin
      val config = CompilerConfig(Seq("."), null, "UTF-8", "", 10)
      val errors = new OnionCompiler(config).compileDetailed(Seq(new StreamInputSource(() => new StringReader(src), "a.on")))
        .diagnostics.errors.map(e => e.message)
      assert(errors.nonEmpty)
      assert(errors.exists(_.contains("val x")), errors.toString)
    }
  }
}
