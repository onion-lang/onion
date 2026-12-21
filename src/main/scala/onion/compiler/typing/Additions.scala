package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/**
 * Handles type checking for addition expressions.
 *
 * Addition in Onion can be:
 * 1. Numeric addition (Int + Int, Double + Double, etc.)
 * 2. String concatenation ("hello" + "world", "count: " + 42)
 *
 * Numeric types are auto-unboxed if needed (Integer + Integer -> int + int).
 * String concatenation auto-boxes primitives and calls toString().
 */
/** `a + b` typed. `OnionAdditions.on` implements it. */
trait Additions {
  /** The typed addition; null when it fails (its error reported). */
  def typeAddition(node: AST.Addition, context: LocalContext): Term
}

object Additions {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionAdditions")
  /** A fresh Onion part for one typing pass. */
  def create(host: BodyHost): Additions =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Additions]
}
