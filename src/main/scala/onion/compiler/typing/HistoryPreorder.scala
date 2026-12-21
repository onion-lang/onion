package onion.compiler.typing

import onion.compiler.AST

/**
 * Decides, from the syntax alone, whether a `history` clause is a preorder (RFC #2557, design
 * 3.3). A history relates two states of one object; it must be reflexive (`h(a, a)`) and
 * transitive, or checking one call at a time would not check the whole life of the object.
 *
 * Only the common shapes are classified. Anything else is [[Unknown]], which is left to the
 * prover (a later stage) and is never reported here.
 */
private[typing] object HistoryPreorder {
  sealed trait Verdict
  case object Preorder extends Verdict
  /** `reason` is the offending relation as source text, the same in every language. */
  final case class NotPreorder(reason: String) extends Verdict
  case object Unknown extends Verdict

  def classify(e: AST.Expression): Verdict = {
    ContractPasses.inOnion.classifyHistory(e) match {
      case null => Unknown
      case ""   => Preorder
      case why  => NotPreorder(why)
    }
  }

  /**
   * The plain relations of a history, `(field, op)` with `op` one of `>=`, `<=`, `==` and the
   * field on the left (`old(n) <= n` is `(n, >=)`). Clauses of any other shape are skipped.
   */
  def simpleRelations(e: AST.Expression): List[(String, String)] = {
    ContractPasses.inOnion.simpleRelations(e).grouped(2).map(p => (p(0), p(1))).toList
  }
}
