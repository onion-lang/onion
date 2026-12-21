package onion.compiler

import onion.compiler.tools.AbstractShellSpec
import onion.tools.Shell

class TypedASTVisitorSpec extends AbstractShellSpec {
  it("dispatches terms and statements to the visitor and falls back to its default") {
    val source =
      """
        |import {
        |  onion.compiler.TypedAST
        |  onion.compiler.DefaultTypedASTVisitor
        |}
        |class Names extends DefaultTypedASTVisitor[String] {
        |public:
        |  def defaultValue(): String = "other"
        |  override def visitIntValue(node: TypedAST.IntValue): String = "int" + node.value()
        |  override def visitReturn(node: TypedAST.Return): String = "return " + visitTerm(node.term())
        |}
        |class Test {
        |public:
        |  static def main(args: String[]): String {
        |    val names = new Names()
        |    val stmt = new TypedAST.Return(new TypedAST.IntValue(42))
        |    return names.visitStatement(stmt) + ", " + names.visitTerm(new TypedAST.BoolValue(true))
        |  }
        |}
        |""".stripMargin
    assert(shell.run(source, "None", Array()) == Shell.Success("return int42, other"))
  }
}
