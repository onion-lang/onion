package onion.compiler.tools

import onion.tools.Shell

/** #3307: a generic factory nested in another generic call takes its type from the slot. */
class NestedGenericFactorySpec extends AbstractShellSpec {
  private def run(body: String): Shell.Result = shell.run("import { java.util.* }\n" + body, "None", Array())
  private def inMain(body: String) = run("def main(args: String[]): Int {\n" + body + "\n}")

  describe("a nested generic factory argument") {
    it("compiles into a typed val (was E0005)") {
      assert(Shell.Success(0) == inMain("val x: List[String] = Collections::unmodifiableList(Collections::emptyList())\nreturn x.size"))
    }
    it("picks the List overload, not Object, for an unqualified call") {
      val src =
        """class C {
          |public:
          |  def this { }
          |  def f(x: List[String]): Int = 1
          |  def f(x: Object): Int = 2
          |  def g(): Int = f(Collections::unmodifiableList(Collections::emptyList()))
          |}
          |def main(args: String[]): Int { return new C().g() }""".stripMargin
      assert(Shell.Success(1) == run(src))
    }
    it("still types a plain nested call without a target") {
      assert(Shell.Success(0) == inMain("val y = Collections::unmodifiableList(Collections::emptyList())\nreturn y.size"))
    }
  }
}
