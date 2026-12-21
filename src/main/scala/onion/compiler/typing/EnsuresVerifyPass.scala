package onion.compiler.typing

import onion.compiler.{AST, Location}
import onion.compiler.contracts.HistoryProver

/**
 * Pass 10 of typing (RFC #2557, design 6 and 7.3): the `ensures` of a method, proved.
 *
 * For each method that states an `ensures`, the solver is asked whether the body can end with the
 * clause false, given the class `invariant`s and the method's own `requires`. The answer is one of
 *
 *  - proved: `proved` is told (`--verbose` lists it);
 *  - a counterexample: `report` is told, with the values;
 *  - not modelled: nothing is said yet. Once an unproved contract is an error, this is where it is
 *    reported, with the form the prover does not model.
 *
 * A `@Trusted` method is not checked: its contract is relied on, and listed by the warning W0027.
 */
final class EnsuresVerifyPass(
  report: (String, Location, String) => Unit,
  proved: String => Unit,
  onProved: (String, String, Location) => Unit = (_, _, _) => ()
) {
  def run(units: Seq[AST.CompilationUnit]): Unit =
    ContractPasses.inOnion.verifyEnsures(new ContractPassHost(null, report, proved, onProved), units.toArray)
}
