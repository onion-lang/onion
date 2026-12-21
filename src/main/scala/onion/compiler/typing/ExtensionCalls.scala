package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/**
 * A call typed against `extension` methods: `OnionExtensionCalls.on` implements it, reaching the
 * typing state itself; [[ExtensionMethodFallbackSupport]] delegates to it. Null stands for
 * None; an `Option[Option[Term]]` crosses as an array (null: not handled; one element, null
 * when the error has been reported).
 */
trait ExtensionCalls {
  def hasErasureTwinExtension(targetType: ObjectType, name: String, target: Term): Boolean
  def tryUserExtensionWithTypedArguments(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                         context: LocalContext, expected: Type): Array[Term]
  def isAmbiguousExtensionCall(targetType: ObjectType, name: String, params: Array[Term], target: Term): Boolean
  def tryExtensionMethodCall(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                             context: LocalContext, expected: Type, reportIfNotFound: Boolean): Term
  def namedArgsExtensionCall(node: AST.Node, name: String, nodeArgs: List[AST.Expression], typeArgs: List[AST.TypeNode],
                             target: Term, targetType: ObjectType, context: LocalContext, expected: Type, safe: Boolean): Array[Term]
  def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term, expected: Type): Term
  def tryExtensionMethodCallForSafeNav(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                       context: LocalContext, expected: Type): Term
  def tryZeroArgExtensionAccessForSafeNav(node: AST.Node, name: String, target: Term, targetType: ObjectType,
                                          context: LocalContext, expected: Type): Term
  def tryZeroArgExtensionAccess(node: AST.Node, name: String, target: Term, targetType: ObjectType,
                                context: LocalContext, expected: Type): Term
  def tryExtensionMethodCallBidirectional(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext,
                                          expected: Type, untypedClosureIndices: Array[Int]): Term
}

object ExtensionCalls {
  private val chosen: Class[?] = LateClass.load("onion.compiler.typing.OnionExtensionCalls")
  def create(typing: Typing, calls: CallTypingContext, base: ExtensionHost, candidates: ExtensionCandidates): ExtensionCalls =
    chosen.getConstructor(classOf[Typing], classOf[CallTypingContext], classOf[ExtensionHost], classOf[ExtensionCandidates])
      .newInstance(typing, calls, base, candidates).asInstanceOf[ExtensionCalls]
}
