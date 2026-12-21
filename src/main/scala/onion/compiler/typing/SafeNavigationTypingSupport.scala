package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

import ArgumentHelpers.{hasNamedArguments, untypedClosureIndicesOf}

private[compiler] final class SafeNavigationTypingSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping
) {
  private val overloadSupport = new CallOverloadSupport(calls.typing, calls)
  private val inOnion: SafeNavigations = SafeNavigations.create(new MemberSelectionHost(calls.typing, bodyContext, calls))

  def typeSafeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Option[Term] =
    Option(inOnion.typeSafeMemberSelection(node, context))

  def typeSafeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(inOnion.typeSafeMethodCall(node, context, expected))

  /** The plain call each `x?.m(..)` with an untyped lambda is typed as, kept per node so that
   *  memoised overload decisions keyed by the call node are found again on a retyping. */
  private val plainCallOf = new java.util.IdentityHashMap[AST.SafeMethodCall, AST.MethodCall]()

}
