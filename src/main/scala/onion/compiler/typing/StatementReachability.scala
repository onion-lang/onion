package onion.compiler.typing

import onion.compiler.TypedAST.*

/**
 * Whether a statement can complete normally. One definition for the method rule
 * (E0067) and for a lambda's void tail (#3044): a tail that never completes needs no value.
 * Conservative: true only when certain, so a program is never wrongly rejected.
 */
object StatementReachability {
  def definitelyReturns(stmt: ActionStatement): Boolean = {
    val inOnion = TypingChecks.inOnion
    inOnion.definitelyReturns(stmt)
  }

}
