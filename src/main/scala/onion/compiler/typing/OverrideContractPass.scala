package onion.compiler.typing

import onion.compiler.{AST, WarningCategory}
import onion.compiler.contracts.{EffectiveContract, HistoryProver}

/**
 * Pass 9 of typing (RFC #2557, design 4): an override's body against the effective contract.
 *
 * A caller may use a subtype's method wherever the supertype's can be used, so the body of an
 * override must keep the effective postcondition `post_eff` whenever the effective precondition
 * `pre_eff` holds at entry (`pre_eff = pre_super or pre_sub`). The solver is asked whether it can
 * fail. A counterexample is a warning (W0025), not an error, for the same reason as W0021: it may
 * rest on a wrap-around the program never reaches. A body the encoder does not model reports nothing.
 */
final class OverrideContractPass(report: (String, onion.compiler.Location, String) => Unit) {
  def run(units: Seq[AST.CompilationUnit]): Unit =
    ContractPasses.inOnion.checkOverrides(new ContractPassHost(null, report), units.toArray)
}
