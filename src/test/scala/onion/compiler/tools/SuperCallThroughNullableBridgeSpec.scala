package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.tools.Shell

// #3136: in an `Int` / `Int?` / `Int` override chain, `super.f(x)` in the last
// class reached B's `?` bridge, which dispatched virtually back into C and
// overflowed the stack. With RFC #3291 there is no `?` override or bridge:
// `override` on B is E0068, and an unmarked B.f(Int?) is an overload, so
// `super.f(x)` with an `Int` runs A's body once.
class SuperCallThroughNullableBridgeSpec extends AbstractShellSpec {
  private def run(chain: String): Shell.Result =
    shell.run(
      s"""$chain
         |class Test {
         |public:
         |  static def main(args: String[]): String {
         |    val a: A = new C()
         |    return a.f(1)
         |  }
         |}
         |""".stripMargin, "SuperCallThroughNullableBridge.on", Array())

  describe("super.f(x) across a `?` override (#3136)") {
    it("reports E0068 for `override def f(x: Int?)` in an Int / Int? / Int chain") {
      val errs = new onion.compiler.OnionCompiler(new onion.compiler.CompilerConfig(List("."), null, "UTF-8", "", 10)).compile(Seq(
        new onion.compiler.StreamInputSource(() => new java.io.StringReader(
          """class A { public: def this {} def f(x: Int): String = "A" }
            |class B extends A { public: def this {} override def f(x: Int?): String = "B" }
            |class C extends B { public: def this {} override def f(x: Int): String = "C" + super.f(x) }""".stripMargin), "test.on"))) match {
        case CompileFailed(es) => es.flatMap(_.errorCode)
        case _ => Seq.empty
      }
      assert(errs.contains("E0068"), s"got: $errs")
    }

    it("runs A's body once for `super.f(x)` beside an unmarked B.f(Int?)") {
      assert(run(
        """class A { public: def f(x: Int): String = "A" }
          |class B extends A { public: def f(x: Int?): String = "B" }
          |class C extends B { public: override def f(x: Int): String = "C" + super.f(x) }""".stripMargin
      ) == Shell.Success("CA"))
    }
  }
}
