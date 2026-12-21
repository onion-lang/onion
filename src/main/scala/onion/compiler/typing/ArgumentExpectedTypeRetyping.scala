package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/**
 * Re-types "malleable" call arguments (a generic call, a `new`, a collection literal, a lambda
 * whose result is open) against a resolved parameter's expected type, so a generic call in
 * argument position can pin its type arguments (#232, #2841, #3067). The work is done by
 * `OnionArgumentRetyping.on` (docs/design/self-hosting-lambdas.md); this class keeps the Scala
 * signatures [[CallTypingContext]] calls. Every answer of None means "nothing changed".
 */
private[compiler] final class ArgumentExpectedTypeRetyping(
  typing: Typing,
  calls: CallTypingContext
) {
  private val retyping: ArgumentRetyping = ArgumentRetyping.create(new RetypingHost(typing, calls))

  def retypeArguments(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    Option(retyping.retypeArguments(sourceType, name, args.toArray, params, context, m => filter(m), receiverType))

  def retypeArgumentsForOverloads(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type,
    resolves: (Array[Term], Method) => Boolean
  ): Option[Array[Term]] =
    Option(retyping.retypeArgumentsForOverloads(sourceType, name, args.toArray, params, context, m => filter(m), receiverType,
      (ps, m) => resolves(ps, m)))

  def resolveArgsAfterFailure(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    Option(retyping.resolveArgsAfterFailure(sourceType, name, args.toArray, context, m => filter(m), receiverType))

  def retypeTargetTypedClosures(
    callNode: AST.Node,
    method: Method,
    args: Seq[AST.Expression],
    params: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext,
    expected: Type
  ): Array[Term] =
    retyping.retypeTargetTypedClosures(callNode, method, args.toArray, params, classSubst, context, expected)

  private[typing] def isNestedGenericCall(e: AST.Expression): Boolean = retyping.isNestedGenericCall(e)

  private[typing] def isMalleable(expr: AST.Expression): Boolean = retyping.isMalleable(expr)
}
