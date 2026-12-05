package onion.compiler.tools

import onion.tools.Shell

// #3136: in an `Int` / `Int?` / `Int` override chain, `super.f(x)` in the last
// class reached B's `?` bridge, which dispatched virtually back into C and
// overflowed the stack. It must run B's body once.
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
    it("runs the superclass body in an Int / Int? / Int chain") {
      assert(run(
        """class A { public: def f(x: Int): String = "A" }
          |class B extends A { public: override def f(x: Int?): String = "B" }
          |class C extends B { public: override def f(x: Int): String = "C" + super.f(x) }""".stripMargin
      ) == Shell.Success("CB"))
    }
  }
}
