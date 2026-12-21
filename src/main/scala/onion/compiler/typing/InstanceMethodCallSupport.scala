package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

private[compiler] final class InstanceMethodCallSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping,
  fallback: MethodCallFallbackSupport
) {
  private val onion: InstanceCalls = MethodCallParts.instanceCalls(new MethodCallHost(calls, bodyContext, fallback))

  def typeMethodCall(node: AST.MethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(onion.typeMethodCall(node, context, expected))

  def typeMethodCallOnObject(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    params0: Array[Term],
    context: LocalContext,
    expected: Type = null
  ): Option[Term] =
    Option(onion.typeMethodCallOnObject(node, target, targetType, params0, context, expected))
}
