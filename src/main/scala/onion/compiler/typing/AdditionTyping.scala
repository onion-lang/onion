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

private[typing] class AdditionTyping(
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private val inOnion: Additions = Additions.create(new BodyHost(bodyContext, body))

  /**
   * Type-check an addition expression.
   * Tries numeric addition first, falls back to string concatenation.
   */
  def typeAddition(node: AST.Addition, context: LocalContext): Option[Term] =
    Option(inOnion.typeAddition(node, context))

  private lazy val stringType: ObjectType = bodyContext.load("java.lang.String")
  private var cachedConcat: Method = null
  private var cachedValueOf: Method = null

}
