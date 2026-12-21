package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*


/**
 * Building a resolved call, written in Onion (`OnionInvocationBuilder.on`): the method's type
 * arguments, the dictionaries a `[T: Trait]` method takes, and the cast of the result.
 * `CallTypingContext` hands the work to it.
 */
trait InvocationBuilder {
  /** The method's type arguments for the call; null when they cannot be inferred (reported). */
  def methodTypeArguments(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef,
                          classSubst: scala.collection.immutable.Map[String, Type], expected: Type): scala.collection.immutable.Map[String, Type]
  def buildResolvedCall(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef,
                        classSubst: scala.collection.immutable.Map[String, Type], expected: Type, context: LocalContext,
                        prepareParams: java.util.function.Function[Array[Type], Array[Term]],
                        buildRawCall: java.util.function.Function[Array[Term], Term]): Term
  def injectDictionaries(node: AST.Node, method: Method, finalParams: Array[Term],
                         classSubst: scala.collection.immutable.Map[String, Type],
                         methodSubst: scala.collection.immutable.Map[String, Type], context: LocalContext): Array[Term]
  def castCall(call: Term, method: Method, classSubst: scala.collection.immutable.Map[String, Type],
               methodSubst: scala.collection.immutable.Map[String, Type]): Term
}
