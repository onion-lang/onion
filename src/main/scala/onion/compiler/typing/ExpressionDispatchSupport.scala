package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.TypedAST.UnaryTerm.Kind.*

/**
 * Hands an expression to its typing rule. The rule table is written in Onion
 * (`OnionExpressionDispatch.on`, through [[ExpressionDispatchHost]]).
 */
private[compiler] final class ExpressionDispatchSupport(body: TypingBodyPass) {
  private val dispatch: ExpressionDispatch = ExpressionDispatch.create(new ExpressionDispatchHost(body))

  def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    Option(dispatch.typed(node, context, expected))

}
