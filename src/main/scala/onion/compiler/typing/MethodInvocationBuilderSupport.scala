package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

private[typing] final case class ResolvedMethodInvocation(
  methodSubst: scala.collection.immutable.Map[String, Type],
  expectedArgs: Array[Type]
)

private[compiler] final class MethodInvocationBuilderSupport(
  typing: Typing,
  calls: MethodCallTyping
) {
  private val inOnion: InvocationBuilder = InvocationBuilders.create(new InvocationBuilderHost(typing, calls))

  def resolveInvocation(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type],
    expected: Type
  ): Option[ResolvedMethodInvocation] =
    Option(inOnion.methodTypeArguments(node, method, params, typeArgs, classSubst, expected)).map { methodSubst =>
      ResolvedMethodInvocation(methodSubst, TypeSubst.paramArgs(method, classSubst, methodSubst))
    }

  def buildResolvedCall(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type],
    expected: Type,
    context: LocalContext
  )(
    prepareParams: Array[Type] => Option[Array[Term]],
    buildRawCall: Array[Term] => Term
  ): Option[Term] =
    Option(inOnion.buildResolvedCall(node, method, params, typeArgs, classSubst, expected, context,
      expectedArgs => prepareParams(expectedArgs).orNull, finalParams => buildRawCall(finalParams)))

  /**
   * Type-class dictionary passing: a constrained generic like `sum[T: Numeric]`
   * carries one trailing dictionary parameter per (type parameter, trait). After
   * inference pins each `T`, fill those trailing slots with the resolved instance
   * (`new <mangled>()`) or a forward of the caller's own dictionary; a type with no
   * instance is a clean error (not a runtime null). Non-constrained methods are
   * untouched.
   */
  private[typing] def injectDictionaries(
    node: AST.Node,
    method: Method,
    finalParams: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext
  ): Option[Array[Term]] =
    Option(inOnion.injectDictionaries(node, method, finalParams, classSubst, methodSubst, context))

  def castCall(
    call: Term,
    method: Method,
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type]
  ): Term =
    inOnion.castCall(call, method, classSubst, methodSubst)
}
