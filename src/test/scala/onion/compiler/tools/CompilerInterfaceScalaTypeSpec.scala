package onion.compiler.tools

import onion.tools.Shell

/**
 * An Onion class implements a compiler interface whose method returns a Scala library type.
 * The compiler's classes and the program's classes are loaded by two class tables; when
 * `scala.collection.immutable.List` was loaded once in each, the interface's return type
 * and the implementation's were two different types, and the override was E0000.
 * The handwritten parser, written in Onion, implements `FastParser` this way.
 */
class CompilerInterfaceScalaTypeSpec extends AbstractShellSpec {
  describe("an Onion class implementing an interface of the compiler") {
    it("may return the Scala type the interface declares") {
      val result = shell.run(
        """
          |import {
          |  onion.compiler.AST
          |  onion.compiler.parser.FastParser
          |  onion.compiler.parser.OnionParser
          |  scala.collection.immutable.List as SList
          |}
          |class Stub conforms FastParser {
          |public:
          |  def unit(): AST.CompilationUnit = throw new RuntimeException("not used")
          |  def enableErrorRecovery(maxErrors: Int): void { }
          |  def hasErrors(): Boolean = false
          |  def getCollectedErrors(): SList[OnionParser.CollectedError] = scala.jdk.javaapi.CollectionConverters::asScala(new java.util.ArrayList[OnionParser.CollectedError]()).toList()
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val p: FastParser = new Stub()
          |    return p.getCollectedErrors().length() + 7
          |  }
          |}
        """.stripMargin, "CompilerInterfaceScalaType.on", Array())
      assert(Shell.Success(7) == result)
    }
  }
}
