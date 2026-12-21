package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

/** Which types and members a class may reach. The rules are written in Onion
 *  (`OnionAccessRules` in `OnionMemberAccess.on`). */
private[typing] object MemberAccess {
  def isTypeAccessible(target: ClassType, context: ClassType): Boolean =
    MemberAccesses.rules.isTypeAccessible(target, context)

  def isMemberAccessible(member: MemberRef, context: ClassType): Boolean =
    MemberAccesses.rules.isMemberAccessible(member, context)

  /** [[isMemberAccessible]] for a member reached through `receiver`, the static type of the
   *  expression before the dot: a protected instance member reached only because `context`
   *  subclasses its owner also needs the receiver to be `context` or a subclass (JLS 6.6.2.1, #2900). */
  def isMemberAccessible(member: MemberRef, context: ClassType, receiver: Type): Boolean =
    MemberAccesses.rules.isMemberAccessibleThrough(member, context, receiver)

  /** A protected constructor of a class in another package is callable only through
   *  `super(...)`, never `new` (JLS 6.6.2.2, #2918). */
  def isConstructorAccessibleByNew(ctor: MemberRef, context: ClassType): Boolean =
    MemberAccesses.rules.isConstructorAccessibleByNew(ctor, context)

  def findField(target: ObjectType, name: String): FieldRef =
    MemberAccesses.rules.findField(target, name)

  def ensureTypeAccessible(typing: Typing, node: AST.Node, target: ObjectType, context: ClassType): Boolean =
    MemberAccesses.rules.ensureTypeAccessible(typing, node, target, context)
}
