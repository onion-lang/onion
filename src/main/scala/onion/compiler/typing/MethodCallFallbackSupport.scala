package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*


import scala.jdk.CollectionConverters.*

private[compiler] final class MethodCallFallbackSupport(
  typing: Typing,
  calls: CallTypingContext
) {
  private val overloadSupport = new CallOverloadSupport(typing, calls)
  private val extensionMethodFallbackSupport = new ExtensionMethodFallbackSupport(typing, calls)
  private val inOnion: CallFallbackOps =
    CallSupports.fallback(typing, calls, extensionMethodFallbackSupport, overloadSupport)

  def tryExtensionMethodCall(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type,
    reportIfNotFound: Boolean = true
  ): Option[Term] =
    extensionMethodFallbackSupport.tryExtensionMethodCall(node, target, targetType, params, context, expected, reportIfNotFound)

  def tryExtensionMethodCallWithNamedArgs(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    extensionMethodFallbackSupport.tryExtensionMethodCallWithNamedArgs(node, target, targetType, context, expected)

  def tryExtensionMethodCallWithNamedArgsForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    extensionMethodFallbackSupport.tryExtensionMethodCallWithNamedArgsForSafeNav(node, target, targetType, context, expected)

  def hasErasureTwinExtension(targetType: ObjectType, name: String, target: Term = null): Boolean =
    extensionMethodFallbackSupport.hasErasureTwinExtension(targetType, name, target)

  def tryUserExtensionWithTypedArguments(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    extensionMethodFallbackSupport.tryUserExtensionWithTypedArguments(node, target, targetType, params, context, expected)

  def isAmbiguousExtensionCall(targetType: ObjectType, name: String, params: Array[Term], target: Term = null): Boolean =
    extensionMethodFallbackSupport.isAmbiguousExtensionCall(targetType, name, params, target)

  /** Zero-arg extension property access: `expr.name` resolves `def name: T` in an extension block. */
  def tryZeroArgExtensionAccess(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryZeroArgExtensionAccess(node, name, target, targetType, context, expected)

  def tryExtensionMethodCallForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected)

  /** Safe-nav variant of `tryZeroArgExtensionAccess`: `expr?.name` resolves `def name: T` in an extension block. */
  def tryZeroArgExtensionAccessForSafeNav(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryZeroArgExtensionAccessForSafeNav(node, name, target, targetType, context, expected)

  /** Extension-method resolution for the operator-overloading path (`a + b`). */
  def tryExtensionOperatorMethod(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    param: Term,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryExtensionOperatorMethod(node, name, target, targetType, param, expected)

  def typeMethodCallWithBidirectionalInference(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Term] =
    typeCallWithBidirectionalInferenceCore(
      node, node.name, node.argsList.asScala.toList, node.typeArgsList.asScala.toList, target, targetType, context, expected, untypedClosureIndices
    )

  /**
   * Instance-method bidirectional inference over the raw call fields, decoupled
   * from the concrete AST node type. Shared by the qualified `obj.m(...)` path
   * (AST.MethodCall) and the unqualified `m(...)` path when it resolves to an
   * instance method on the current class (AST.UnqualifiedMethodCall), which
   * synthesizes a `This`/`OuterThis` target (issue #232).
   */
  def typeCallWithBidirectionalInferenceCore(
    node: AST.Node,
    name: String,
    argList: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int],
    // How the resolved call is built; `super.f(..)` passes its own (#2674). Default: `target.f(..)`.
    buildCall: (Method, Array[Term]) => Option[Term] = null
  ): Option[Term] =
    {
      val builder =
        if (buildCall == null) null
        else new ResolvedCallBuilder {
          def build(method: Method, params: Array[Term]): Term = buildCall(method, params).orNull
        }
      Option(inOnion.typeCallCore(node, name, scala.jdk.javaapi.CollectionConverters.asJava(argList), argList, target, targetType, context, expected,
        untypedClosureIndices, builder))
    }

}
