package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

private[typing] enum MethodFallbackLookup[+A] {
  case Found(value: A)
  case NotFound
  case Error
}

private[compiler] final class StaticImportMethodCallSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping
) {
  private val onion: StaticImportCalls = MethodCallParts.staticImportCalls(calls, bodyContext)

  def resolveStaticImportMethodCall(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    expected: Type,
    context: LocalContext = null
  ): MethodFallbackLookup[Term] =
    onion.resolveStaticImportMethodCall(node, params, expected, context).asInstanceOf[MethodFallbackLookup[Term]]

  /**
   * For a bare call with an untyped lambda argument: the one static-imported type with an
   * overload that fits the other arguments, and those arguments typed. The caller then types
   * the call as `Type::name(...)`, so the lambda gets its parameter types from the chosen
   * overload (#2667). None when no imported type, or more than one, fits; Some(None) when
   * typing the other arguments failed (already reported).
   */
  def soleImportedTypeFor(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Option[(ClassType, Array[Term])]] =
    onion.soleImportedTypeFor(node, context, expected, untypedClosureIndices).asInstanceOf[Option[Option[(ClassType, Array[Term])]]]
}
