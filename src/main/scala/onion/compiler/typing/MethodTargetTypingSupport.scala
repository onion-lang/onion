package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

private[typing] final case class ResolvedMethodTarget(
  term: Term,
  targetType: ObjectType
)

/** The receiver a method is looked up on: written in Onion (`OnionMethodTargets` in
 *  `OnionMemberAccess.on`). */
private[compiler] final class MethodTargetTypingSupport(private val bodyContext: TypingBodyContext) {
  private lazy val inOnion: MethodTargetOps = MemberAccesses.targets(new MethodTargetHost(bodyContext))

  private def fromOnion(r: Array[AnyRef]): Option[ResolvedMethodTarget] =
    if (r == null) None else Some(ResolvedMethodTarget(r(0).asInstanceOf[Term], r(1).asInstanceOf[ObjectType]))

  def normalizeMethodCallTarget(node: AST.MethodCall, target: Term): Option[ResolvedMethodTarget] =
    fromOnion(inOnion.normalizeMethodCallTarget(node, target))

  /** `?.` accepts a nullable receiver: the call is typed against the inner type. */
  def normalizeSafeMethodCallTarget(node: AST.SafeMethodCall, target: Term): Option[ResolvedMethodTarget] =
    fromOnion(inOnion.normalizeSafeMethodCallTarget(node, target))
}
