package onion.compiler.contracts.smt

import scala.jdk.CollectionConverters.*

/**
 * A small CDCL SAT solver (RFC #2557, solver stage S1): two watched literals, first-UIP clause
 * learning, non-chronological backjumping, VSIDS-style activity and restarts. Pure JVM, no
 * dependencies.
 * The search itself is written in Onion:
 * `src/main/onion/onion/compiler/contracts/smt/SatSolver.on`.
 *
 * Literals are non-zero ints in DIMACS style: `v` is variable `v` true, `-v` false.
 * An answer is never trusted on its own: a `Sat` model is checked against the clauses by the
 * caller ([[Sat.satisfies]]), and an `Unsat` carries the learned clauses as a RUP proof that
 * [[Rup.check]] replays independently.
 *
 * The search is bounded: past `maxConflicts` conflicts the answer is [[Unknown]], so a hard
 * formula costs the build a bounded time, never a hang (#2748).
 */
object Sat {
  sealed trait Result
  final case class Satisfiable(model: Array[Boolean]) extends Result // index 1..numVars
  final case class Unsatisfiable(proof: Seq[Array[Int]]) extends Result // learned clauses, last is empty
  /** The conflict budget ran out before an answer. */
  case object Unknown extends Result

  /** Conflicts allowed per call: well past what an `ensures` over a few `Int`s needs. */
  val DefaultMaxConflicts: Int = 5000

  def solve(numVars: Int, clauses: Seq[Array[Int]], maxConflicts: Int = DefaultMaxConflicts): Result = {
    val solver = new SatSolver(numVars, clauses.asJava, maxConflicts)
    solver.run() match {
      case SatSolver.SATISFIABLE => Satisfiable(solver.model())
      case SatSolver.UNSATISFIABLE => Unsatisfiable(solver.proof().asScala.toList)
      case _ => Unknown
    }
  }

  /** Whether `model` (index 1..n) makes every clause true. */
  def satisfies(model: Array[Boolean], clauses: Seq[Array[Int]]): Boolean =
    clauses.forall(_.exists(l => if (l > 0) model(l) else !model(-l)))
}

/**
 * Reverse unit propagation: a proof is a list of clauses, each of which follows from the formula
 * and the clauses before it by unit propagation alone; the last is empty. The checker
 * (`RupCheck`, in `SatSolver.on`) shares no code with the search, so a wrong `Unsat` is caught here.
 */
object Rup {
  def check(numVars: Int, clauses: Seq[Array[Int]], proof: Seq[Array[Int]]): Boolean =
    RupCheck.check(numVars, clauses.asJava, proof.asJava)
}
