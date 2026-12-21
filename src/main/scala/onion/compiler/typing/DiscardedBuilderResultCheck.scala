package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/**
 * W0019: an expression statement that calls an instance method of a known-immutable Onion
 * library class and discards a result of that same class. Such a call is a builder step whose
 * new value is thrown away, so it does nothing.
 *
 * The allowlist lives in the Onion check (`OnionTypingChecks.on`). Deliberately an allowlist: classes like `Future` (`onSuccess`) and `Server.Instance`
 * (`handle`) return `this` after mutating, and are normally called as statements.
 */
private[typing] object DiscardedBuilderResultCheck {
  def check(typing: Typing, bodyContext: TypingBodyContext, node: AST.Node, term: Term): Unit =
    if (typing.reportingEnabled) {
      val receiver = TypingChecks.inOnion.discardedBuilder(term)
      if (receiver != null) {
        bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
        bodyContext.warningReporter.discardedBuilderResult(
          node.location, receiver.substring(receiver.lastIndexOf('.') + 1), term.asInstanceOf[Call].method.name)
      }
    }
}
