package onion.compiler.typing


import onion.compiler.*
import onion.compiler.TypedAST.*


/**
 * Access rules, the receiver of a method call, and `expr.name` member selection, written in
 * Onion (`OnionMemberAccess.on`). `MemberAccess` and `CallTypingContext` hand the work to
 * the Onion classes.
 */
object MemberAccesses {
  private val rulesClass = LateClass.load("onion.compiler.typing.OnionAccessRules")

  /** The Onion access rules (stateless, one for the compiler). */
  val rules: AccessRuleOps = rulesClass.getConstructor().newInstance().asInstanceOf[AccessRuleOps]


}

trait AccessRuleOps {
  def isTypeAccessible(target: ClassType, context: ClassType): Boolean
  def isMemberAccessible(member: MemberRef, context: ClassType): Boolean
  def isMemberAccessibleThrough(member: MemberRef, context: ClassType, receiver: Type): Boolean
  def isConstructorAccessibleByNew(ctor: MemberRef, context: ClassType): Boolean
  def findField(target: ObjectType, name: String): FieldRef
  def ensureTypeAccessible(typing: Typing, node: AST.Node, target: ObjectType, context: ClassType): Boolean
}

trait MethodTargetOps {
  /** The receiver to look a method up on: `[term, targetType]`, or null when an error was reported. */
  def normalizeMethodCallTarget(node: AST.MethodCall, target: Term): Array[AnyRef]
  def normalizeSafeMethodCallTarget(node: AST.SafeMethodCall, target: Term): Array[AnyRef]
}

/** What the Onion access rules ask of Scala. */
object MemberAccessGlue {
  def reportNotAccessible(typing: Typing, node: AST.Node, target: ObjectType, context: ClassType): Unit =
    typing.report(SemanticError.CLASS_NOT_ACCESSIBLE, node, target, context)
  def isSuperType(target: Type, context: Type): Boolean = TypeRules.isSuperType(target, context)
  def interfacesOf(t: ObjectType): java.util.List[ClassType] = t.interfaces
}
