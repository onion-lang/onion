package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import ArgumentHelpers.fillDefaultArguments

private[compiler] final class CallArgumentTypingSupport(
  bodyContext: TypingBodyContext,
  typed: (AST.Expression, LocalContext, Type) => Option[Term],
  processAssignable: (AST.Node, Type, Term) => Term,
  processAssignableForJavaCallee: (AST.Node, Type, Term) => Term
) {
  private val inOnion: CallArgumentOps =
    CallSupports.callArguments(new CallArgumentHost(bodyContext, typed, processAssignable, processAssignableForJavaCallee))

  def processParamsWithExpected(
    node: AST.Node,
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method = null
  ): Option[Array[Term]] =
    Option(inOnion.processParamsWithExpected(node, params, expectedArgs, method))

  def processParamsWithArgs(
    args: Seq[AST.Expression],
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method = null
  ): Option[Array[Term]] =
    Option(inOnion.processParamsWithArgs(scala.jdk.javaapi.CollectionConverters.asJava(args), params, expectedArgs, method))

  def wrapVarargParams(
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Array[Term] =
    inOnion.wrapVarargParams(method, params, expectedArgs)

  def prepareCallParams(
    node: AST.Node,
    args: Seq[AST.Expression],
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Option[Array[Term]] =
    Option(inOnion.prepareCallParams(node, scala.jdk.javaapi.CollectionConverters.asJava(args), method, params, expectedArgs))

  def processNamedArguments(
    node: AST.Node,
    args: List[AST.Expression],
    method: Method,
    context: LocalContext,
    pretyped: java.util.IdentityHashMap[AST.Expression, Term] = null
  ): Option[Array[Term]] =
    Option(inOnion.processNamedArguments(node, scala.jdk.javaapi.CollectionConverters.asJava(args), method, context, pretyped))

}
