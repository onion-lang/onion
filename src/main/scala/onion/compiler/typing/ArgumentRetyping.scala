package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import java.util.function.{BiPredicate, Predicate}


/**
 * Call arguments re-typed against the parameter a call resolves to. `OnionArgumentRetyping.on`
 * implements it; [[CallTypingContext]] calls it. An answer of null means
 * "nothing changed" (the Scala `None`).
 */
trait ArgumentRetyping {
  def retypeArguments(sourceType: ObjectType, name: String, args: Array[AST.Expression], params: Array[Term],
                      context: LocalContext, filter: Predicate[Method], receiverType: Type): Array[Term]
  def retypeArgumentsForOverloads(sourceType: ObjectType, name: String, args: Array[AST.Expression], params: Array[Term],
                                  context: LocalContext, filter: Predicate[Method], receiverType: Type,
                                  resolves: BiPredicate[Array[Term], Method]): Array[Term]
  def resolveArgsAfterFailure(sourceType: ObjectType, name: String, args: Array[AST.Expression], context: LocalContext,
                              filter: Predicate[Method], receiverType: Type): Array[Term]
  /** `params` itself when nothing changed. */
  def retypeTargetTypedClosures(callNode: AST.Node, method: Method, args: Array[AST.Expression], params: Array[Term],
                                classSubst: AnyRef, context: LocalContext, expected: Type): Array[Term]
  def isNestedGenericCall(e: AST.Expression): Boolean
  def isMalleable(e: AST.Expression): Boolean
}
