package onion.compiler.contracts

import onion.compiler.AST

/**
 * A contract clause as the short source text a reader recognises, for the message of a run-time
 * guard (RFC #2557, design 7.4). Only the forms contracts are written in are covered; any other
 * form is shown as `...` rather than as a dump of the syntax tree.
 */
object ExpressionText {
  def of(e: AST.Expression): String = ContractLogic.inOnion.text(e)
}
