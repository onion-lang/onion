package onion.compiler.contracts

import onion.compiler.AST

/**
 * The effective contract of an override (RFC #2557, design 4; Liskov and Wing, 1994).
 *
 * A subtype's method may be called wherever the supertype's can, so what a caller may rely on is
 * built from both contracts by construction, and the methods rule holds without a proof:
 *
 * {{{
 * pre_eff  = pre_super  or pre_sub          -- weaker: it accepts what either accepts
 * post_eff = (old(pre_super) => post_super) and (old(pre_sub) => post_sub)   -- stronger
 * }}}
 *
 * so `pre_super => pre_eff`, and `post_eff` implies `post_super` wherever `pre_super` held.
 * Clauses are conjunctions: an absent `requires` is `true`, an absent `ensures` is `true`.
 */
object EffectiveContract {
  /** A contract as lists of clauses; the clauses of one list are conjoined. */
  final case class Clauses(requires: List[AST.Expression], ensures: List[AST.Expression])

  /** The effective contract of `sub` overriding `sup`, as single expressions (`None` means `true`). */
  final case class Effective(pre: Option[AST.Expression], post: Option[AST.Expression])

  def of(sup: Clauses, sub: Clauses): Effective = {
    import ContractLogic.javaList
    val both = ContractLogic.inOnion.effective(javaList(sup.requires), javaList(sup.ensures), javaList(sub.requires), javaList(sub.ensures))
    Effective(Option(both(0)), Option(both(1)))
  }
}
