package onion.compiler.tools

import java.io.StringReader

import onion.compiler.parser.{JJOnionParser, OnionParser}
import onion.tools.Shell

/**
 * `Type::class` is the `java.lang.Class` object of a class type, typed `Class[Type]`.
 * A basic type keyword names its boxed class (`Int::class` is `java.lang.Integer`), as it
 * does before any other `::`.
 */
class ClassLiteralSpec extends AbstractShellSpec {
  private val program =
    """import { java.util.* }
      |class Box {
      |public:
      |  def this { }
      |}
      |class Test1 {
      |public:
      |  static def main(args: String[]): Int {
      |    val s: Class[String] = String::class
      |    var score = 0
      |    if s.getName() == "java.lang.String" { score += 1 }
      |    if Int::class.getName() == "java.lang.Integer" { score += 2 }
      |    if java.util.ArrayList::class.getSimpleName() == "ArrayList" { score += 4 }
      |    if List::class.isInterface() { score += 8 }
      |    if Box::class.getName() == "Box" { score += 16 }
      |    if Map.Entry::class.getName() == "java.util.Map$Entry" { score += 32 }
      |    if String::class === "x".getClass() { score += 64 }
      |    val all = [String::class, Box::class]
      |    return score + all.size * 1000
      |  }
      |}
      |""".stripMargin

  describe("a class literal") {
    it("loads the class object of a plain, qualified, nested, generic or boxed type") {
      assert(Shell.Success(2127) == shell.run(program, "ClassLiterals.on", Array()))
    }

    it("is accepted by the handwritten parser, with the JavaCC parser's AST") {
      val fast =
        try OnionParser.parse(program)
        catch { case f: OnionParser.Fail => fail(s"the handwritten parser rejected the program: $f") }
      assert(fast == new JJOnionParser(new StringReader(program)).unit())
    }

    it("is typed Class of its own type") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val c: Class[String] = Integer::class
          |    return 0
          |  }
          |}
          |""".stripMargin, "ClassLiteralType.on", Array())
      assert(Shell.Failure(-1) == result)
    }

    it("reports a type that does not exist") {
      val result = shell.run(
        """class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val c = NoSuchType::class
          |    return 0
          |  }
          |}
          |""".stripMargin, "ClassLiteralMissing.on", Array())
      assert(Shell.Failure(-1) == result)
    }
  }
}
