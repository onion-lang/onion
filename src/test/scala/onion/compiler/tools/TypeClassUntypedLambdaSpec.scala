package onion.compiler.tools

import onion.tools.Shell

// #3228: a `[T: Trait]` method called with an untyped lambda compiled, then ran with a null
// instance ("null value used"), because that call path never injected the dictionary.
class TypeClassUntypedLambdaSpec extends AbstractShellSpec {
  private def run(body: String) = shell.run(body, "None", Array())

  private val prelude =
    """trait Show[T] { def show(x: T): String }
      |instance Show[Integer] { def show(x: Integer): String = "I" + x }
      |""".stripMargin

  describe("An untyped lambda passed to a type-class constrained method") {
    it("gets the instance for a static method with a trailing lambda") {
      assert(Shell.Success("I3!") == run(prelude +
        """class C { public: static def k[T: Show](x: T, f: (String) -> String): String = f(Show[T]::show(x)) }
          |def main(args: String[]): String = C::k(3) { s -> s + "!" }
          |""".stripMargin))
    }

    it("gets the instance for a top-level function") {
      assert(Shell.Success("I5") == run(prelude +
        """def g[T: Show](f: Int -> T): String = Show[T]::show(f(4))
          |def main(args: String[]): String = g { x -> x + 1 }
          |""".stripMargin))
    }

    it("gets the instance for an instance method") {
      assert(Shell.Success("I3?") == run(prelude +
        """class D {
          |public:
          |  def this { }
          |  def k[T: Show](x: T, f: (String) -> String): String = f(Show[T]::show(x))
          |}
          |def main(args: String[]): String = new D().k(3) { s -> s + "?" }
          |""".stripMargin))
    }
  }
}
