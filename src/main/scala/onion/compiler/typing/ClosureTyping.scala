package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/**
 * Lambdas typed against their target. The work is done by `OnionClosures.on`
 * (docs/design/self-hosting-lambdas.md); this class keeps the Scala signatures the body pass calls.
 */
final class ClosureTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private val closures: Closures = Closures.create(new ClosureHost(typing, bodyContext, body))

  def typeClosure(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term] =
    Option(closures.typeClosure(node, context, expected))

  /**
   * For SAM overload disambiguation (e.g. ExecutorService.submit): whether this lambda is
   * value/void compatible with `target` treated as a functional interface. None when that is
   * unknown (not a single-abstract-method interface, or a throw-only body that fits both), so
   * callers must not filter on None.
   */
  private[typing] def matchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] =
    closures.matchesSam(node, context, target) match {
      case 1 => Some(true)
      case 0 => Some(false)
      case _ => None
    }
}
