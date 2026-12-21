package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext
import onion.compiler.toolbox.Boxing

private[typing] sealed trait ResolvedMemberSelection
private[typing] case object ResolvedArrayLengthSelection extends ResolvedMemberSelection
private[typing] final case class ResolvedFieldSelection(field: FieldRef) extends ResolvedMemberSelection
private[typing] final case class ResolvedGetterSelection(method: Method) extends ResolvedMemberSelection

private[typing] final case class ResolvedMemberSelectionTarget(
  term: Term,
  targetType: ObjectType
)

private[compiler] final class MemberSelectionResolutionSupport(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val calls: MethodCallTyping
) {
  private val inOnion: MemberSelections = MemberSelections.create(new MemberSelectionHost(typing, bodyContext, calls))

  def normalizeMemberSelectionTarget(node: AST.MemberSelection, target: Term): Option[ResolvedMemberSelectionTarget] =
    Option(inOnion.normalizeMemberSelectionTarget(node, target))

  def normalizeSafeMemberSelectionTarget(node: AST.SafeMemberSelection, target: Term): Option[ResolvedMemberSelectionTarget] =
    Option(inOnion.normalizeSafeMemberSelectionTarget(node, target))

  def resolveMemberSelection(
    node: AST.Node,
    targetType: ObjectType,
    name: String,
    reportErrorIfMissing: Boolean = true
  ): Option[ResolvedMemberSelection] =
    Option(inOnion.resolveMemberSelection(node, targetType, name, reportErrorIfMissing))

}
