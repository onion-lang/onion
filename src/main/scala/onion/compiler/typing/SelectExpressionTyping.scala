package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/** `select` typed. `OnionSelectExpressions.on` implements it. */
trait SelectExpressions {
  /** The typed expression; null when it fails (its error reported). */
  def typeSelect(node: AST.SelectExpression, context: LocalContext, asStatement: Boolean, expected: Type): Term
}

object SelectExpressions {
  private val chosen: Class[?] = LateClass.load("onion.compiler.typing.OnionSelectExpressions")
  def create(host: BodyHost, select: SelectHost): SelectExpressions =
    chosen.getConstructor(classOf[BodyHost], classOf[SelectHost]).newInstance(host, select).asInstanceOf[SelectExpressions]
}

/**
 * Types `select` expressions: pattern matching with guards, destructuring, and exhaustiveness
 * checking for sealed types. Written in Onion (`OnionSelectExpressions.on`); this class hands the
 * work to it.
 */
final class SelectExpressionTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass,
  private val control: ControlExpressionTyping
) {
  private val inOnion: SelectExpressions =
    SelectExpressions.create(new BodyHost(bodyContext, body), new SelectHost(typing, bodyContext, body, control))

  def typeSelectExpression(node: AST.SelectExpression, context: LocalContext, asStatement: Boolean = false, expected: Type = null): Option[Term] =
    Option(inOnion.typeSelect(node, context, asStatement, expected))
}
