package onion.compiler.contracts

import onion.compiler.AST
import scala.jdk.CollectionConverters.*

/**
 * Proves a `history` for one method by symbolic execution and the bit-vector solver (RFC #2557,
 * design 7.3). The method body is run on symbolic 32-bit words; the question put to the solver is
 * "can the invariants and the `requires` hold before, and the history fail after?".
 *
 *  - `unsat`: [[Proved]], and the proof replays in `smt.Rup`. Proofs that fail to replay are
 *    reported as [[Unsupported]], never as proved.
 *  - `sat`: [[Counterexample]] with the values before the call. Int arithmetic wraps like the
 *    JVM, so `n = n + 1` against `history n >= old(n)` has the counterexample `n = 2147483647`
 *    unless an `invariant` or `requires` rules it out.
 *  - anything the encoder does not understand (calls, loops, `return`, locals, non-Int fields):
 *    [[Unsupported]]. It never guesses, because a guess would be a false error.
 */
/** The prover is written in Onion (`OnionContracts.on`, see [[ContractLogic]]). */
object HistoryProver {
  sealed trait Outcome
  case object Proved extends Outcome
  final case class Counterexample(before: Map[String, Int]) extends Outcome
  case object Unsupported extends Outcome

  /** Prove `field op old(field)` (`op` is `>=`, `<=` or `==`) for `method`, assuming the class `invariants`. */
  /**
   * `callees` are the methods of the class (and its supertypes) a body may call. A call is
   * modelled only for a callee that returns `Int`, has a body that reads and writes no field, and
   * states its contract: the result is a fresh word, the callee's `requires` must hold at the call
   * (an obligation, not an assumption), and its `ensures` constrains the result. Any other call is
   * [[Unsupported]].
   */
  /**
   * What the prover needs to know about a method it calls: its parameter names, and its contract.
   * It comes from the AST of a method in the same compilation ([[Callee.of]]) or from the
   * `@onion.Contract` of a class file built earlier (RFC #2557), which has no body to look at.
   */
  final case class Callee(params: List[String], requires: List[AST.Expression], ensures: List[AST.Expression])

  object Callee {
    /** A method of this compilation. Only an `Int` method over `Int` parameters that states a contract is a callee. */
    def of(m: AST.MethodDeclaration): Option[Callee] =
      if (m.argsList.asScala.forall(a => a.typeRef != null && a.typeRef.desc == AST.PrimitiveType(AST.KInt)) &&
          m.returnType != null && m.returnType.desc == AST.PrimitiveType(AST.KInt) && m.ensuresList.size() > 0)
        Some(Callee(m.argsList.asScala.toList.map(_.name), m.requiresList.asScala.toList, m.ensuresList.asScala.toList))
      else None
  }

  def prove(method: AST.MethodDeclaration, field: String, op: String, intFields: Set[String],
            invariants: Seq[AST.Expression], callees: Map[String, AST.MethodDeclaration] = Map.empty,
            external: Map[(String, String), Callee] = Map.empty): Outcome = {
    import ContractLogic.*
    inOnion.prove(method, field, op, javaSet(intFields), javaList(invariants), callees.asJava, javaExternal(external)).toOutcome
  }

  /**
   * Prove that `method`'s `ensures` hold, assuming `assume` (the effective precondition and the
   * class invariants) at entry. `ensures` may name `result` and the parameters; a clause the
   * encoder does not model makes the answer [[Unsupported]]. Used to check an override's body
   * against the effective contract (design 4).
   */
  def proveEnsures(method: AST.MethodDeclaration, ensures: Seq[AST.Expression], assume: Seq[AST.Expression],
                   intFields: Set[String], callees: Map[String, AST.MethodDeclaration] = Map.empty,
                   external: Map[(String, String), Callee] = Map.empty,
                   aliases: Map[String, String] = Map.empty): Outcome = {
    import ContractLogic.*
    inOnion.proveEnsures(method, javaList(ensures), javaList(assume), javaSet(intFields), callees.asJava,
      javaExternal(external), aliases.asJava).toOutcome
  }
}
