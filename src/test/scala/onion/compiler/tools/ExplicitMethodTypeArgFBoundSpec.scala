package onion.compiler.tools

import onion.tools.Shell

/** #2864: an explicit method type argument meets an F-bound by its type arguments, not by
  * erasure: a `Cat` that is an `Animal[Dog]` is no `Animal[Cat]`. */
class ExplicitMethodTypeArgFBoundSpec extends AbstractShellSpec {
  private def run(body: String) = shell.run(body, "None", Array())

  private val animals =
    """interface Animal[A] { def me(): A }
      |class Dog conforms Animal[Dog] { public: def me(): Dog = this }
      |class Cat conforms Animal[Dog] { public: def me(): Dog = new Dog() }
      |class G { public: static def f[C extends Animal[C]](c: C): C = c.me() }
      |""".stripMargin

  describe("an explicit method type argument against an F-bound") {
    it("is rejected when the argument's view of the bound's class names another type") {
      assert(Shell.Failure(-1) == run(
        animals + """def main(args: String[]): Int { val c = G::f[Cat](new Cat()); return 1 }""".stripMargin))
    }

    it("is accepted when the argument is its own bound's type argument") {
      assert(Shell.Success(1) == run(
        animals + """def main(args: String[]): Int { val d = G::f[Dog](new Dog()); return 1 }""".stripMargin))
    }
  }
}
