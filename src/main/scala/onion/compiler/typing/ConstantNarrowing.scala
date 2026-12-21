package onion.compiler.typing

import onion.compiler.TypedAST.*

/**
 * Constant narrowing: an integer literal (or its negation) that fits a
 * narrow integral target's range target-types to Byte/Short/Char, mirroring
 * Java's `byte b = 100`. Shared between plain assignment (`AssignabilitySupport`),
 * constructor overload resolution (`ConstructionTyping`), and method overload
 * resolution (`MethodResolutionSupport`), which all need to recognize the same
 * literals.
 */
private[typing] object ConstantNarrowing {

  /** The compile-time int value of an integer literal or its unary negation. */
  def constantIntOf(term: Term): Option[Int] = {
    val inOnion = TypingChecks.inOnion
    { val found = inOnion.constantInt(term); if (found == null) None else Some(found.intValue) }
  }

  /**
   * Whether `term` is a hex literal ending in `B` (or its negation), such as `0xFFB`: a
   * Byte before #2324, an Int now. Errors use it to say why it no longer fits a Byte.
   */
  def isHexEndingInB(term: Term): Boolean = {
    val inOnion = TypingChecks.inOnion
    inOnion.isHexEndingInB(term)
  }

  /** Whether an integer value fits the range of a narrow integral target. */
  def fits(bt: BasicType, value: Int): Boolean = {
    val inOnion = TypingChecks.inOnion
    inOnion.fits(bt, value)
  }

}
