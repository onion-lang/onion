package onion.compiler.contracts

import onion.compiler.AST

/**
 * A contract clause as text that survives a trip through a `.class` file (RFC #2557, design 5).
 *
 * The clauses of a compiled method or class are stored as source text in an annotation, and read
 * back by parsing that text again. A clause that cannot be written as text the parser reads back
 * to the same expression is not stored at all: a module may omit a contract, but it must never
 * pass on a different one.
 */
object ContractText {
  /** The text of `e`, or none when it would not read back as the same expression. */
  def write(e: AST.Expression): Option[String] = Option(ContractLogic.inOnion.write(e))

  /** The expression a stored clause reads back as, or none when it does not parse as one. */
  def read(text: String): Option[AST.Expression] = Option(ContractLogic.inOnion.read(text))
}

/** The clauses a compiled method carries, as expressions (RFC #2557). */
final case class ContractClauses(requires: List[onion.compiler.AST.Expression], ensures: List[onion.compiler.AST.Expression],
                                 params: List[String] = Nil) {
  def isEmpty: Boolean = requires.isEmpty && ensures.isEmpty
}
