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
  private def useOnion: Boolean = inOnion != null && !StandIns.forced

  def normalizeMemberSelectionTarget(node: AST.MemberSelection, target: Term): Option[ResolvedMemberSelectionTarget] =
    if (useOnion) Option(inOnion.normalizeMemberSelectionTarget(node, target))
    else standInNormalizeMemberSelectionTarget(node, target)

  def normalizeSafeMemberSelectionTarget(node: AST.SafeMemberSelection, target: Term): Option[ResolvedMemberSelectionTarget] =
    if (useOnion) Option(inOnion.normalizeSafeMemberSelectionTarget(node, target))
    else standInNormalizeSafeMemberSelectionTarget(node, target)

  def resolveMemberSelection(
    node: AST.Node,
    targetType: ObjectType,
    name: String,
    reportErrorIfMissing: Boolean = true
  ): Option[ResolvedMemberSelection] =
    if (useOnion) Option(inOnion.resolveMemberSelection(node, targetType, name, reportErrorIfMissing))
    else standInResolveMemberSelection(node, targetType, name, reportErrorIfMissing)

  private def standInNormalizeMemberSelectionTarget(
    node: AST.MemberSelection,
    target: Term
  ): Option[ResolvedMemberSelectionTarget] =
    target.`type` match {
      // A bare [T] ranges over nullable types: plain member access needs a
      // null check first (?. remains available)
      case tv: TypeVariableType if tv.nullability == Nullability.Nullable =>
        bodyContext.report(TYPE_PARAMETER_MAY_BE_NULL, node, tv.displayName)
        None
      case _ =>
        normalizeTarget(node.target, target, target.`type`, isNullablePrimitive = false)
    }

  private def standInNormalizeSafeMemberSelectionTarget(
    node: AST.SafeMemberSelection,
    target: Term
  ): Option[ResolvedMemberSelectionTarget] = {
    val (targetType, isNullablePrimitive) = target.`type` match {
      case nullableType: NullableType => (nullableType.innerType, true)
      case other => (other, false)
    }
    normalizeTarget(node.target, target, targetType, isNullablePrimitive)
  }

  private def standInResolveMemberSelection(
    node: AST.Node,
    targetType: ObjectType,
    name: String,
    reportErrorIfMissing: Boolean
  ): Option[ResolvedMemberSelection] = {
    if (targetType.isArrayType) {
      if (name == MethodNames.LENGTH || name == MethodNames.SIZE) Some(ResolvedArrayLengthSelection)
      else {
        // An array has only `length`/`size`; any other member is undefined. Report
        // it (like the non-array branch below) instead of returning a silent None,
        // which let the selection type-check as a bad term and miscompile into
        // invalid bytecode (a VerifyError). (found by the mutation fuzzer)
        if (reportErrorIfMissing) bodyContext.report(FIELD_NOT_FOUND, node, targetType, name)
        None
      }
    } else {
      val field = MemberAccess.findField(targetType, name)
      if (field != null && MemberAccess.isMemberAccessible(field, bodyContext.definition, targetType)) {
        Some(ResolvedFieldSelection(field))
      } else {
        val methodNames = Array(name, calls.getter(name), calls.getterBoolean(name))
        var methodIndex = 0
        while (methodIndex < methodNames.length) {
          val methodName = methodNames(methodIndex)
          calls.tryFindMethod(node, targetType, methodName, Array.empty, receiver = targetType) match {
            case Right(method) =>
              return Some(ResolvedGetterSelection(method))
            case Left(false) =>
              return None  // ambiguity already reported; stop here
            case Left(true) =>
          }
          methodIndex += 1
        }

        if (reportErrorIfMissing) {
          if (field == null) bodyContext.report(FIELD_NOT_FOUND, node, targetType, name)
          else bodyContext.report(FIELD_NOT_ACCESSIBLE, node, targetType, name, bodyContext.definition)
        }
        None
      }
    }
  }

  private def normalizeTarget(
    targetNode: AST.Expression,
    target: Term,
    targetType: Type,
    isNullablePrimitive: Boolean
  ): Option[ResolvedMemberSelectionTarget] =
    targetType match {
      case nullType if nullType.isNullType =>
        bodyContext.report(INCOMPATIBLE_TYPE, targetNode, bodyContext.rootClass, target.`type`)
        None
      case basicType: BasicType =>
        if (basicType == BasicType.VOID) {
          bodyContext.report(INCOMPATIBLE_TYPE, targetNode, bodyContext.rootClass, basicType)
          None
        } else {
          val boxed =
            if (isNullablePrimitive) {
              // A nullable primitive (e.g. Int?) is already a boxed value at runtime,
              // so retype the target to the boxed class instead of boxing it again
              // (boxing a NullableType-typed term crashes: "not a boxable type").
              val boxedType = Boxing.boxedType(bodyContext.table, basicType).asInstanceOf[ObjectType]
              new AsInstanceOf(target, boxedType)
            } else {
              Boxing.boxing(bodyContext.table, target)
            }
          val boxedType = boxed.`type`.asInstanceOf[ObjectType]
          if (MemberAccess.ensureTypeAccessible(typing, targetNode, boxedType, bodyContext.definition))
            Some(ResolvedMemberSelectionTarget(boxed, boxedType))
          else
            None
        }
      case objectType: ObjectType =>
        if (MemberAccess.ensureTypeAccessible(typing, targetNode, objectType, bodyContext.definition))
          Some(ResolvedMemberSelectionTarget(target, objectType))
        else
          None
      case nullable: NullableType =>
        // A nullable value (`String?`) cannot be dereferenced directly. Report a
        // null-safety error pointing at `?.`/`?:`/`!!`/a null check, mirroring the
        // method-call path — not the misleading INCOMPATIBLE_TYPE ("Object expected")
        // the generic fallback below used to produce for field access.
        //
        // A top-level script `var` is never flow-narrowed by a null check (#2026):
        // it is promoted to a mutable field (TypingBodyPass.processTopLevelVarDeclaration),
        // so it has neither a LocalBinding (the local-narrowing path) nor a final field
        // (the field-narrowing path in ControlExpressionTyping.fieldNullNarrow). The
        // generic "...or check for null first" advice is actively misleading there, since
        // the user already wrote that exact check; add a hint naming the real workaround
        // (RFC #2031 option 1) instead of changing the diagnostic's error code or severity.
        val extraTag: Seq[AnyRef] =
          target match {
            case ref: RefStaticField
                if !Modifier.isFinal(ref.field.modifier) && bodyContext.topLevelClass.contains(ref.field.affiliation) =>
              Seq("topLevelVar")
            case _ => Seq.empty
          }
        bodyContext.report(NULLABLE_MEMBER_ACCESS, targetNode, (Seq[AnyRef](nullable.displayName) ++ extraTag)*)
        None
      case _ =>
        bodyContext.report(INCOMPATIBLE_TYPE, targetNode, bodyContext.rootClass, targetType)
        None
    }
}
