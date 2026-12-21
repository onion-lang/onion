package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext
import onion.compiler.toolbox.Boxing

import scala.jdk.javaapi.CollectionConverters

/**
 * Access rules, the receiver of a method call, and `expr.name` member selection, written in
 * Onion (`OnionMemberAccess.on`). The Scala classes (`MemberAccess`,
 * `MethodTargetTypingSupport`, `MemberSelectionTypingSupport`) keep their signatures and
 * their original bodies as the stand-ins; they hand the work to the Onion classes when those
 * are present and the stand-ins are not forced on this thread.
 *
 * `-Donion.memberaccess=scala` forces the stand-ins.
 */
object MemberAccesses {
  private def load(name: String): Class[?] =
    if (System.getProperty("onion.memberaccess", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing." + name)
      catch { case _: ClassNotFoundException => null }

  private val rulesClass = load("OnionAccessRules")
  private val targetsClass = load("OnionMethodTargets")
  private val selectionsClass = load("OnionMemberSelectionTyping")

  /** The Onion access rules (stateless, one for the compiler); null when absent. */
  val accessRules: AccessRuleOps =
    if (rulesClass == null) null
    else rulesClass.getConstructor().newInstance().asInstanceOf[AccessRuleOps]

  /** The Onion access rules when present and the stand-ins are not forced on this thread. */
  def rules: AccessRuleOps = if (accessRules == null || StandIns.forced) null else accessRules

  private def make[T](cls: Class[?], host: AnyRef): T =
    if (cls == null) null.asInstanceOf[T]
    else cls.getConstructors()(0).newInstance(host).asInstanceOf[T]

  def targets(host: MethodTargetHost): MethodTargetOps = make(targetsClass, host)
  def selections(host: MemberSelectionTypingHost): MemberSelectionTypingOps = make(selectionsClass, host)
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

trait MemberSelectionTypingOps {
  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Term
  def tryMemberSelectionQuiet(node: AST.MemberSelection, context: LocalContext): Term
}

/** What the Onion access rules ask of Scala. */
object MemberAccessGlue {
  def reportNotAccessible(typing: Typing, node: AST.Node, target: ObjectType, context: ClassType): Unit =
    typing.report(SemanticError.CLASS_NOT_ACCESSIBLE, node, target, context)
  def isSuperType(target: Type, context: Type): Boolean = TypeRules.isSuperType(target, context)
  def interfacesOf(t: ObjectType): java.util.List[ClassType] = CollectionConverters.asJava(t.interfaces)
}

final class MethodTargetHost(bodyContext: TypingBodyContext) {
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def TYPE_PARAMETER_MAY_BE_NULL: SemanticError = SemanticError.TYPE_PARAMETER_MAY_BE_NULL
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def DO_STEP_NOT_MONAD: SemanticError = SemanticError.DO_STEP_NOT_MONAD
  def CANNOT_CALL_METHOD_ON_PRIMITIVE: SemanticError = SemanticError.CANNOT_CALL_METHOD_ON_PRIMITIVE
  def INVALID_METHOD_CALL_TARGET: SemanticError = SemanticError.INVALID_METHOD_CALL_TARGET
  def doStatementVoidHint: AnyRef = SemanticErrorReporter.DoStatementVoidHint
  def doBindVoidHint: AnyRef = SemanticErrorReporter.DoBindVoidHint
  def doStatementParameter: String = AST.DoStatementParameter

  def isNullableTypeVariable(t: Type): Boolean = t match {
    case tv: TypeVariableType => tv.nullability == Nullability.Nullable
    case _ => false
  }
  def closureArgs(c: AST.ClosureExpression): java.util.List[AST.Argument] = CollectionConverters.asJava(c.args)
  def methodCallArgs(node: AST.MethodCall): java.util.List[AST.Expression] = CollectionConverters.asJava(node.args)
  /** The monad a `do[M]` step names, resolved; null when the closure is not a step or `M` does not resolve. */
  def doMonad(c: AST.ClosureExpression): Type =
    if (c.doMonad == null) null else bodyContext.mapper.resolveNode(c.doMonad)
  def isVoid(t: BasicType): Boolean = t == BasicType.VOID
  def boxedType(t: BasicType): ObjectType = Boxing.boxedType(bodyContext.table, t).asInstanceOf[ObjectType]
  def boxing(target: Term): Term = Boxing.boxing(bodyContext.table, target)
  def interfacesOf(t: ClassType): java.util.List[ClassType] = CollectionConverters.asJava(t.interfaces)
}

final class MemberSelectionTypingHost(calls: MethodCallTyping) {
  def typed(node: AST.Expression, context: LocalContext): Term = calls.typed(node, context).getOrElse(null)
  def normalize(node: AST.MemberSelection, target: Term): ResolvedMemberSelectionTarget =
    calls.normalizeMemberSelectionTarget(node, target).getOrElse(null)
  def targetTerm(r: ResolvedMemberSelectionTarget): Term = r.term
  def targetType(r: ResolvedMemberSelectionTarget): ObjectType = r.targetType
  def resolve(node: AST.MemberSelection, targetType: ObjectType, name: String, report: Boolean): ResolvedMemberSelection =
    calls.resolveMemberSelection(node, targetType, name, report).getOrElse(null)
  def isArrayLength(r: ResolvedMemberSelection): Boolean = r eq ResolvedArrayLengthSelection
  def fieldOf(r: ResolvedMemberSelection): FieldRef = r match {
    case ResolvedFieldSelection(field) => field
    case _ => null
  }
  def getterOf(r: ResolvedMemberSelection): Method = r match {
    case ResolvedGetterSelection(method) => method
    case _ => null
  }
  def zeroArgExtension(node: AST.MemberSelection, term: Term, targetType: ObjectType, context: LocalContext): Term =
    calls.tryZeroArgExtensionAccess(node, node.name, term, targetType, context, null).getOrElse(null)
  def reportIllegalMethodCall(node: AST.MemberSelection, method: Method): Unit =
    calls.reportIllegalMethodCall(node, method, node.name)
  def fieldNarrowing(context: LocalContext, name: String): Type = context.getFieldNarrowing(name).getOrElse(null)
  def isCurrentInstance(node: AST.Expression): Boolean = node.isInstanceOf[AST.CurrentInstance]

  /** The member may be declared on an ancestor (`IntBox extends Box[Int]`): substitute through
   *  the extends-clause chain, not just the receiver's own type arguments (#2033). */
  def inheritedType(typ: Type, receiver: Term, declaring: ClassType): Type = {
    val classSubst = TypeSubstitution.hierarchySubstitution(receiver.`type`, declaring, TypeSubstitution.isSelfReceiver(receiver))
    TypeSubst.result(typ, classSubst, Map.empty)
  }
}
