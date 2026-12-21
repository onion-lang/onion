package onion.compiler.tools

import onion.tools.Shell
import onion.compiler.parser.OnionParser

/** The old parser signature, kept as a test fixture for the Scala override regression. */
trait ScalaParserErrors:
  def scalaErrors(): List[OnionParser.CollectedError]

/**
 * An Onion class implements a compiler interface whose method returns a Scala library type.
 * The compiler's classes and the program's classes are loaded by two class tables; when
 * `scala.collection.immutable.List` was loaded once in each, the interface's return type
 * and the implementation's were two different types, and the override was E0000.
 * Test both the current Java-list signature and the original Scala-list signature.
 */
class CompilerInterfaceScalaTypeSpec extends AbstractShellSpec {
  describe("an Onion class implementing an interface of the compiler") {
    it("may return the Scala type the interface declares") {
      val result = shell.run(
        """
          |import {
          |  onion.compiler.AST
          |  onion.compiler.tools.ScalaParserErrors
          |  onion.compiler.parser.FastParser
          |  onion.compiler.parser.OnionParser
          |  scala.collection.immutable.List as SList
          |}
          |class Stub conforms FastParser, ScalaParserErrors {
          |public:
          |  def unit(): AST.CompilationUnit = throw new RuntimeException("not used")
          |  def enableErrorRecovery(maxErrors: Int): void { }
          |  def hasErrors(): Boolean = false
          |  def getCollectedErrors(): java.util.List[OnionParser.CollectedError] = new java.util.ArrayList[OnionParser.CollectedError]()
          |  def scalaErrors(): SList[OnionParser.CollectedError] = scala.jdk.javaapi.CollectionConverters::asScala(getCollectedErrors()).toList()
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val stub = new Stub()
          |    val p: FastParser = stub
          |    val legacy: ScalaParserErrors = stub
          |    return p.getCollectedErrors().size() + legacy.scalaErrors().length() + 7
          |  }
          |}
        """.stripMargin, "CompilerInterfaceScalaType.on", Array())
      assert(Shell.Success(7) == result)
    }
  }
}
