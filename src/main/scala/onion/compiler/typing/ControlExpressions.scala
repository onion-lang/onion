package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/**
 * Blocks, `if` and the branch helpers `select` and `try` share, typed.
 * `OnionControlExpressions.on` implements it.
 * A result of null means the expression failed (its error is reported).
 */
trait ControlExpressions {
  def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type): Term
  def typeIfExpression(node: AST.IfExpression, context: LocalContext, expected: Type): Term
  def ensureBoolean(node: AST.Node, term: Term): Term
  def termToStatement(node: AST.Node, term: Term): ActionStatement
  def checkErasedJoinAgainst(expected: Type, join: Type, branchTypes: Array[Type]): Type
  def assignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement
  /** The join of all `types`; null when there are none or two have no join (reported). */
  def foldLub(node: AST.Node, types: Array[Type]): Type
}
