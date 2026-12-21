package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/**
 * `select` typed: pattern matching with guards, destructuring, and exhaustiveness checking for
 * sealed types. `OnionSelectExpressions.on` implements it; [[ControlExpressionTyping]] creates one.
 */
trait SelectExpressions {
  /** The typed expression; null when it fails (its error reported). */
  def typeSelect(node: AST.SelectExpression, context: LocalContext, asStatement: Boolean, expected: Type): Term
}

object SelectExpressions {
  private val chosen: Class[?] = LateClass.load("onion.compiler.typing.OnionSelectExpressions")
  def create(typing: Typing, bodyContext: TypingBodyContext, body: TypingBodyPass, control: ControlExpressionTyping): SelectExpressions =
    chosen.getConstructor(classOf[Typing], classOf[TypingBodyContext], classOf[TypingBodyPass], classOf[ControlExpressionTyping])
      .newInstance(typing, bodyContext, body, control).asInstanceOf[SelectExpressions]
}
