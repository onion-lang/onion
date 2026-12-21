package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*



/**
 * Member selection resolved (`x.name`, `x?.name`): `OnionMemberSelections.on` implements it;
 * [[CallTypingContext]] delegates to it.
 * Each answer is null where the Scala signature answers None.
 */
trait MemberSelections {
  def normalizeMemberSelectionTarget(node: AST.MemberSelection, target: Term): ResolvedMemberSelectionTarget
  def normalizeSafeMemberSelectionTarget(node: AST.SafeMemberSelection, target: Term): ResolvedMemberSelectionTarget
  def resolveMemberSelection(node: AST.Node, targetType: ObjectType, name: String, reportErrorIfMissing: Boolean): ResolvedMemberSelection
}
