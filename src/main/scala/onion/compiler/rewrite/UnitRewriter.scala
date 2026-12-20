package onion.compiler.rewrite

import onion.compiler.AST

/**
 * The rewriting phase as the compiler calls it. The implementation written in Onion
 * (`OnionRewriting`, a late source) is reached by name through this interface; the
 * Scala `Rewriting` stands in for it while the compiler builds itself.
 */
trait UnitRewriter {
  def rewriteAll(source: java.util.List[AST.CompilationUnit]): java.util.List[AST.CompilationUnit]
  /** One expression, as it is rewritten inside a body. */
  def rewriteExpression(expression: AST.Expression): AST.Expression
  /** One block (null stays null), as it is rewritten inside a body. */
  def rewriteBlockExpression(block: AST.BlockExpression): AST.BlockExpression
}
