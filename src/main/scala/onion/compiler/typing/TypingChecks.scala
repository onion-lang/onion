package onion.compiler.typing

import onion.compiler.{AST, StandIns}
import onion.compiler.TypedAST.*

/**
 * Small questions typing asks of a typed tree or a type, as the compiler calls the ones
 * written in Onion (`src/main/onion-late/onion/compiler/typing/OnionTypingChecks.on`, a
 * late source loaded by name). [[StatementReachability]], [[ConstantNarrowing]] and
 * [[TraitInstanceKeys]] delegate here and keep their Scala bodies as the stand-in for a
 * compiler built without it.
 */
trait TypingChecks {
  /** Whether a statement never completes normally: it returns, throws or loops forever on every path. */
  def definitelyReturns(statement: ActionStatement): Boolean
  /** The value of an integer literal or its negation; null for any other term. */
  def constantInt(term: Term): java.lang.Integer
  /** Whether `term` is a hex literal ending in `B`, or its negation. */
  def isHexEndingInB(term: Term): Boolean
  /** Whether an integer value fits a Byte, Short or Char target. */
  def fits(target: BasicType, value: Int): Boolean
  /** The name of a type-class instance's type argument: fully qualified, boxed, nullability left out. */
  def typeArgumentName(tp: Type): String
  /** Whether a closure's body ends abruptly on every path. */
  def neverReturnsNormally(closure: AST.ClosureExpression): Boolean
  /** The declared name of a supertype; null when it has none. */
  def supertypeName(node: AST.TypeNode): String
  /** The receiver's class when `term` is a discarded builder step (W0019); null otherwise. */
  def discardedBuilder(term: Term): String
}

object TypingChecks {
  private val chosen: TypingChecks =
    if (System.getProperty("onion.typingchecks", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypingChecks").getConstructor().newInstance().asInstanceOf[TypingChecks]
      catch { case _: ClassNotFoundException => null }

  /** The checks written in Onion; null in the build step that compiles them, with `-Donion.typingchecks=scala` and inside [[StandIns.run]]. */
  def inOnion: TypingChecks = if (chosen == null || StandIns.forced) null else chosen
}
