package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*
import scala.util.boundary
import scala.util.boundary.break

/**
 * Re-types "malleable" call arguments against a resolved parameter's expected
 * type so a generic call in argument position can pin its type arguments.
 *
 * Arguments are normally typed before the target method is known ([[MethodCallTyping.typedTerms]]
 * takes no expected type), so a generic constructor/static call there leaves its
 * unconstrained type parameters unbound; they default to Object. For example
 * `Result::ok(7)` becomes `Result[Int, Object]`, which is not assignable to a
 * parameter `Result[Integer, String]` under invariant generics, so overload
 * resolution fails (issue #232).
 *
 * When the initial resolution finds no applicable method, this helper narrows
 * the candidates to a single one by name and arity, then re-types the malleable
 * arguments (a static/unqualified call, or a collection/map literal) against
 * that candidate's parameter types. The expected type — which may still carry
 * the candidate's own unbound type variables (e.g. `Result[T, String]`) — flows
 * into the argument's generic inference, pinning its known type arguments
 * (E = String) rather than leaving them to default to Object. This mirrors the
 * closure-body analog shipped for #230.
 *
 * The re-typing is best-effort and only touches the failure path: if it cannot
 * uniquely narrow the candidate or nothing changes, it returns the original
 * params so existing not-found / ambiguous diagnostics are preserved.
 */
private[compiler] final class ArgumentExpectedTypeRetyping(
  typing: Typing,
  calls: MethodCallTyping
) {

  private val inOnion: ArgumentRetyping = ArgumentRetyping.create(new RetypingHost(typing, calls))

  def retypeArguments(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    Option(inOnion.retypeArguments(sourceType, name, args.toArray, params, context, m => filter(m), receiverType))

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
    Option(inOnion.retypeArgumentsForOverloads(sourceType, name, args.toArray, params, context, m => filter(m), receiverType,
      (ps, m) => resolves(ps, m)))

  def resolveArgsAfterFailure(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    Option(inOnion.resolveArgsAfterFailure(sourceType, name, args.toArray, context, m => filter(m), receiverType))

  def retypeTargetTypedClosures(
    callNode: AST.Node,
    method: Method,
    args: Seq[AST.Expression],
    params: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext,
    expected: Type
  ): Array[Term] =
    inOnion.retypeTargetTypedClosures(callNode, method, args.toArray, params, classSubst, context, expected)

  private[typing] def isNestedGenericCall(e: AST.Expression): Boolean =
    inOnion.isNestedGenericCall(e)

  private[typing] def isMalleable(expr: AST.Expression): Boolean =
    inOnion.isMalleable(expr)

  /**
   * An `if`/`else`, `select` or `try` whose branches may join to a raw type (#3243):
   * `if b { other } else { tail }` with `Option[String]` and `Option[Int]` branches
   * joins to `Option`, which fits the target, so only the re-type checks each branch.
   */
  private def isBranching(e: AST.Node): Boolean = e match {
    case AST.IfExpression(_, _, _, elseBlock) => elseBlock != null
    case _: AST.SelectExpression => true
    case _: AST.TryExpression => true
    case _ => false
  }

  /** Re-type an argument expression against the expected parameter type. */
  private def retypeArgument(
    expr: AST.Expression,
    context: LocalContext,
    expectedType: Type
  ): Option[Term] =
    // Suppress diagnostics: this is a speculative re-type. If it fails, the
    // original resolution error is reported by the caller.
    typing.withSuppressedReporting {
      calls.typed(expr, context, expectedType)
    }

}
