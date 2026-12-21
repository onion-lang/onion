package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/** `expr.name`: a field, a getter, then a zero-argument extension. Written in Onion
 *  (`OnionMemberSelectionTyping` in `OnionMemberAccess.on`). */
private[compiler] final class MemberSelectionTypingSupport(
  calls: MethodCallTyping
) {
  private lazy val inOnion: MemberSelectionTypingOps = MemberAccesses.selections(new MemberSelectionTypingHost(calls))

  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Option[Term] =
    Option(inOnion.typeMemberSelection(node, context))

  /** The probe behind the bare-name self-method fallback (#2013): reports nothing on a miss,
   *  and is the only caller allowed to resolve a static sibling. */
  private[typing] def tryMemberSelectionQuiet(node: AST.MemberSelection, context: LocalContext): Option[Term] =
    Option(inOnion.tryMemberSelectionQuiet(node, context))
}
