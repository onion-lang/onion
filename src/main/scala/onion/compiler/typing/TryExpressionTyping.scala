package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.util.boundary, boundary.break

/**
 * Types `try` expressions (including try-with-resources and finally blocks)
 * and `synchronized` expressions.
 */
/** `try` and `synchronized` typed. `OnionTryExpressions.on` implements it. */
trait TryExpressions {
  /** The typed expression; null when it fails (its error reported). */
  def typeTry(node: AST.TryExpression, context: LocalContext, expected: Type): Term
  def typeSynchronized(node: AST.SynchronizedExpression, context: LocalContext): Term
}

object TryExpressions {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionTryExpressions")
  def create(host: BodyHost): TryExpressions =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[TryExpressions]
}

final class TryExpressionTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass,
  private val control: ControlExpressionTyping
) {
  private val inOnion: TryExpressions = TryExpressions.create(new BodyHost(bodyContext, body))

  def typeTryExpression(node: AST.TryExpression, context: LocalContext, expected: Type = null): Option[Term] =
    Option(inOnion.typeTry(node, context, expected))

  def typeSynchronizedExpression(node: AST.SynchronizedExpression, context: LocalContext): Option[Term] =
    Option(inOnion.typeSynchronized(node, context))

  private def typed(node: AST.Expression, context: LocalContext): Option[Term] =
    body.typed(node, context)

  private def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type = null): Option[Term] =
    control.typeBlockExpression(node, context, expected)
}
