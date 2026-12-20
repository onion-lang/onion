package onion.compiler.contracts

import onion.compiler.{AST, StandIns}

import scala.jdk.CollectionConverters.*

/**
 * The contract logic as the compiler calls the code written in Onion
 * (`src/main/onion-late/onion/compiler/contracts/OnionContracts.on`, a late source loaded by
 * name): a clause as text ([[ExpressionText]], [[ContractText]]), the effective contract of an
 * override ([[EffectiveContract]]) and the `history` / `ensures` prover ([[HistoryProver]]).
 * Those Scala objects delegate here and keep their bodies as the stand-in for a compiler built
 * without the Onion class (docs/design/self-hosting-bootstrap.md, "Late sources").
 *
 * Every answer that can be absent is `null` here, never an `Option`.
 */
trait ContractLogic {
  /** [[ExpressionText.of]]. */
  def text(e: AST.Expression): String
  /** [[ContractText.read]]: the expression, or null. */
  def read(text: String): AST.Expression
  /** [[ContractText.write]]: the text, or null. */
  def write(e: AST.Expression): String
  /** [[EffectiveContract.of]]: `[pre, post]`, each null for `true`. */
  def effective(supRequires: java.util.List[AST.Expression], supEnsures: java.util.List[AST.Expression],
                subRequires: java.util.List[AST.Expression], subEnsures: java.util.List[AST.Expression]): Array[AST.Expression]
  /** [[HistoryProver.prove]]. `external` maps a type name to its methods' contracts. */
  def prove(method: AST.MethodDeclaration, field: String, op: String, intFields: java.util.Set[String],
            invariants: java.util.List[AST.Expression], callees: java.util.Map[String, AST.MethodDeclaration],
            external: java.util.Map[String, java.util.Map[String, HistoryProver.Callee]]): ProofResult
  /** [[HistoryProver.proveEnsures]]. */
  def proveEnsures(method: AST.MethodDeclaration, ensures: java.util.List[AST.Expression], assume: java.util.List[AST.Expression],
                   intFields: java.util.Set[String], callees: java.util.Map[String, AST.MethodDeclaration],
                   external: java.util.Map[String, java.util.Map[String, HistoryProver.Callee]],
                   aliases: java.util.Map[String, String]): ProofResult
}

/** A prover's answer: [[ProofResult.Proved]], [[ProofResult.Counterexample]] with the values before the call, or [[ProofResult.Unsupported]]. */
final class ProofResult(val kind: Int, val before: java.util.Map[String, Integer]) {
  def toOutcome: HistoryProver.Outcome = kind match {
    case ProofResult.Proved         => HistoryProver.Proved
    case ProofResult.Counterexample => HistoryProver.Counterexample(before.asScala.map { case (k, v) => k -> v.intValue }.toMap)
    case _                          => HistoryProver.Unsupported
  }
}

object ProofResult {
  final val Proved = 0
  final val Counterexample = 1
  final val Unsupported = 2
}

/**
 * The symbolic state of the prover: each name bound to a word. It is a Scala immutable map, so
 * the names are visited in the order the Scala stand-in visits them, and the two number the
 * solver's variables alike.
 */
final class ProverEnv(private val map: Map[String, Array[Int]]) {
  def bind(name: String, word: Array[Int]): ProverEnv = new ProverEnv(map.updated(name, word))
  /** The word of `name`, or null. */
  def get(name: String): Array[Int] = map.getOrElse(name, null)
  def has(name: String): Boolean = map.contains(name)
  def names: java.util.List[String] = map.keys.toList.asJava
}

object ProverEnv {
  val empty: ProverEnv = new ProverEnv(Map.empty)
}

object ContractLogic {
  private val chosen: ContractLogic =
    if (System.getProperty("onion.contracts.logic", "onion") == "scala") null
    else available

  /** The logic written in Onion; null in the build step that compiles it, with `-Donion.contracts.logic=scala` and inside [[StandIns.run]]. */
  def inOnion: ContractLogic = if (chosen == null || StandIns.forced) null else chosen

  /** The logic written in Onion, whatever the property says; null only in the build step that compiles it. */
  lazy val available: ContractLogic =
    try Class.forName("onion.compiler.contracts.OnionContracts").getConstructor().newInstance().asInstanceOf[ContractLogic]
    catch { case _: ClassNotFoundException => null }

  /**
   * The Onion answer, held to the stand-in's under `-Donion.standins=check`: a counterexample or a
   * clause text only reaches a message, which the class-file comparison does not see.
   */
  private[contracts] def checked[A](inOnion: A, standIn: => A, what: String): A = {
    if (StandIns.checking) {
      val expected = StandIns.run(standIn)
      if (expected != inOnion)
        throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: $what: $inOnion against $expected")
    }
    inOnion
  }

  def javaList[A](xs: Seq[A]): java.util.List[A] = xs.asJava
  def javaSet(xs: Set[String]): java.util.Set[String] = xs.asJava
  def javaExternal(external: Map[(String, String), HistoryProver.Callee]): java.util.Map[String, java.util.Map[String, HistoryProver.Callee]] = {
    val out = new java.util.LinkedHashMap[String, java.util.Map[String, HistoryProver.Callee]]()
    external.foreach { case ((typeName, name), callee) =>
      out.computeIfAbsent(typeName, _ => new java.util.LinkedHashMap[String, HistoryProver.Callee]()).put(name, callee)
    }
    out
  }
}
