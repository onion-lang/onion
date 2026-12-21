package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.AssignmentTyping.isReadOnly
import onion.compiler.TypedAST.BinaryTerm.Kind.{ADD, SUBTRACT, MULTIPLY, DIVIDE, MOD, BIT_AND, BIT_OR, XOR, BIT_SHIFT_L2, BIT_SHIFT_R2, BIT_SHIFT_R3}

/** Assignments: the class written in Onion (`OnionAssignments.on`) implements this. A null
  * answer is "no term" (the error, if any, is already reported). */
trait Assignments {
  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term
  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term
  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term
  def typeAssignment(node: AST.Assignment, context: LocalContext): Term
  def processStaticFieldAssign(node: AST.Assignment, context: LocalContext): Term
  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, kind: AnyRef, context: LocalContext): Term
}

/** Outcome of attempting to lower `a[i] op= v` via temp-bound receiver/index. */
private[typing] sealed trait IndexingAssignOutcome
private[typing] object IndexingAssignOutcome {
  case class Success(term: Term) extends IndexingAssignOutcome
  case object Failed extends IndexingAssignOutcome
  case object NotApplicable extends IndexingAssignOutcome
}

object Assignments {
  private val chosen: Class[?] =
    if (System.getProperty("onion.assignments", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionAssignments")
      catch { case _: ClassNotFoundException => null }
  def create(host: BodyHost): Assignments =
    if (chosen == null) null
    else chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Assignments]
}

object AssignmentTyping {
  /** A `val` field, including a top-level one whose field is not JVM-final. */
  private[typing] def isReadOnly(field: FieldRef): Boolean = Modifier.isFinal(field.modifier) || (field match {
    case d: FieldDefinition => d.readOnly
    case _ => false
  })

  /** `Iterable[E]` when `target` is `List[E]` and `actual` is an `Iterable[E]` that is not a
   *  `List`, so it can never be assigned to `target`; otherwise None. */
  private[typing] def iterableWideningOf(table: ClassTable, target: Type, actual: Type): Option[Type] = {
    def rawOf(t: Type): Option[ClassType] = t match {
      case _: TypeVariableType => None
      case a: AppliedClassType => Some(a.raw)
      case c: ClassType => Some(c)
      case _ => None
    }
    for {
      list <- table.load("java.util.List")
      iterable <- table.load("java.lang.Iterable")
      targetRaw <- rawOf(target) if targetRaw.name == list.name
      actualRaw <- rawOf(actual)
      if !TypeRules.isSuperType(list, actualRaw) && TypeRules.isSuperType(iterable, actualRaw)
      wider = target match {
        case a: AppliedClassType if a.typeArguments.length == 1 => AppliedClassType(iterable, scala.collection.immutable.List(a.typeArguments.head))
        case _ => iterable
      }
      if TypeRelations.isAssignableWithBoxing(wider, actual, table)
    } yield wider
  }
}

final class AssignmentTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val assignments: Assignments = Assignments.create(new BodyHost(bodyContext, body))
  private def inOnion: Assignments = if (assignments == null || StandIns.forced) null else assignments

  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term =
    if (inOnion != null) inOnion.processLocalAssign(node, context) else standInProcessLocalAssign(node, context)

  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term =
    if (inOnion != null) inOnion.processArrayAssign(node, context) else standInProcessArrayAssign(node, context)

  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term =
    if (inOnion != null) inOnion.processMemberAssign(node, context) else standInProcessMemberAssign(node, context)

  def typeAssignment(node: AST.Assignment, context: LocalContext): Option[Term] =
    if (inOnion != null) Option(inOnion.typeAssignment(node, context)) else standInTypeAssignment(node, context)

  def processStaticFieldAssign(node: AST.Assignment, context: LocalContext): Term =
    if (inOnion != null) inOnion.processStaticFieldAssign(node, context) else standInProcessStaticFieldAssign(node, context)

  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, binaryKind: BinaryTerm.Kind, context: LocalContext): Option[Term] =
    if (inOnion != null) Option(inOnion.typeCompoundAssignment(node, lhs, rhs, binaryKind, context))
    else typeBinaryAssignment(node, lhs, rhs, binaryKind, context)

  private def typeBinaryAssignment(
    node: AST.Expression,
    lhs: AST.Expression,
    rhs: AST.Expression,
    binaryKind: BinaryTerm.Kind,
    context: LocalContext
  ): Option[Term] = {
    lhs match {
      case indexing: AST.Indexing =>
        // `a[i] op= v` lowers to `a[i] = a[i] op v`, which mentions the receiver
        // and index expressions twice -- a side-effecting index (`a[next()] += 1`)
        // or receiver must run exactly once. Evaluate both into fresh temps up
        // front and rewrite the target to index those temps, so the read and the
        // write both go through side-effect-free local reads. All the existing
        // binary-op / assignment / narrowing logic is reused unchanged on the
        // rewritten (temp-indexed) target.
        typeBinaryAssignmentIndexing(node, indexing, rhs, binaryKind, context) match {
          case IndexingAssignOutcome.Success(term) => return Some(term)
          case IndexingAssignOutcome.Failed => return None // already reported by the delegated lowering below; don't re-report
          case IndexingAssignOutcome.NotApplicable => // receiver/index itself never typed; fall through to the plain lowering, which will report
        }
      case _ =>
    }
    typeBinaryAssignmentSimple(node, lhs, rhs, binaryKind, context)
  }

  /**
   * Lower `a[i] op= v` without duplicating the receiver/index sub-expressions:
   * bind `a` and `i` to temps (evaluated once), then reuse the normal lowering on
   * `tmpArr[tmpIdx] op= v`. `NotApplicable` means typing the receiver or index
   * itself never got far enough to report anything, so the caller may fall back
   * to the plain path; `Failed` means the delegated lowering already reported a
   * diagnostic and the caller must not retype (and thus re-report) the original.
   */
  private def typeBinaryAssignmentIndexing(
    node: AST.Expression,
    indexing: AST.Indexing,
    rhs: AST.Expression,
    binaryKind: BinaryTerm.Kind,
    context: LocalContext
  ): IndexingAssignOutcome = {
    val target = typed(indexing.lhs, context).getOrElse(null)
    if (target == null) return IndexingAssignOutcome.NotApplicable
    val index = typed(indexing.rhs, context).getOrElse(null)
    if (index == null) return IndexingAssignOutcome.NotApplicable

    val arrName = context.newName
    val arrVar = context.add(arrName, target.`type`)
    val idxName = context.newName
    val idxVar = context.add(idxName, index.`type`)

    val loc = node.location
    val tmpArr = AST.Id(loc, arrName)
    val tmpIdx = AST.Id(loc, idxName)
    val rewritten = AST.Indexing(indexing.location, tmpArr, tmpIdx)

    typeBinaryAssignmentSimple(node, rewritten, rhs, binaryKind, context) match {
      case Some(assign) =>
        IndexingAssignOutcome.Success(new Begin(Array[Term](
          new SetLocal(0, arrVar, target.`type`, target),
          new SetLocal(0, idxVar, index.`type`, index),
          assign
        )))
      case None => IndexingAssignOutcome.Failed
    }
  }

  private def typeBinaryAssignmentSimple(
    node: AST.Expression,
    lhs: AST.Expression,
    rhs: AST.Expression,
    binaryKind: BinaryTerm.Kind,
    context: LocalContext
  ): Option[Term] = {
    val binaryOp = binaryKind match {
      case ADD => new AST.Addition(node.location, lhs, rhs)
      case SUBTRACT => new AST.Subtraction(node.location, lhs, rhs)
      case MULTIPLY => new AST.Multiplication(node.location, lhs, rhs)
      case DIVIDE => new AST.Division(node.location, lhs, rhs)
      case MOD => new AST.Modulo(node.location, lhs, rhs)
      case BIT_AND => new AST.BitAnd(node.location, lhs, rhs)
      case BIT_OR => new AST.BitOr(node.location, lhs, rhs)
      case XOR => new AST.XOR(node.location, lhs, rhs)
      case BIT_SHIFT_L2 => new AST.MathLeftShift(node.location, lhs, rhs)
      case BIT_SHIFT_R2 => new AST.MathRightShift(node.location, lhs, rhs)
      case BIT_SHIFT_R3 => new AST.LogicalRightShift(node.location, lhs, rhs)
      case _ => throw new IllegalArgumentException(s"Invalid compound assignment operator: $binaryKind")
    }
    // Java compound-assignment narrowing: `E1 op= E2` is `E1 = (T)(E1 op E2)`. For a
    // byte/short/char local target insert the implicit cast so `b += 5` type-checks
    // (b + 5 widens to int, which would not fit the narrower target otherwise). The
    // type is read from the binding directly, so no extra typing / duplicate errors.
    // A bare name with no local binding may be a top-level var (a static field of the
    // script class), which narrows the same way (#2319); other field/array/map targets
    // are not covered here.
    val narrowKind: AST.PrimitiveTypeKind = lhs match {
      case id: AST.Id =>
        val bind = context.lookup(id.name)
        val targetType: Type =
          if (bind != null) bind.tp
          else Option(bodyContext.definition.field(id.name))
            .orElse(bodyContext.topLevelClass.flatMap(tc => Option(tc.field(id.name))))
            // Only when neither has the name: a static inherited from a superclass (#3219),
            // the same order a bare assignment resolves its field in.
            .orElse(Option(bodyContext.definition.findField(id.name)))
            .filter(f => (f.modifier & AST.M_STATIC) != 0)
            .map(_.`type`).orNull
        targetType match {
          case BasicType.BYTE => AST.K_BYTE
          case BasicType.SHORT => AST.K_SHORT
          case BasicType.CHAR => AST.K_CHAR
          case _ => null
        }
      case _ => null
    }
    val value: AST.Expression =
      if (narrowKind != null) new AST.Cast(node.location, binaryOp, new AST.TypeNode(node.location, new AST.PrimitiveType(narrowKind), false))
      else binaryOp
    typeAssignment(new AST.Assignment(node.location, lhs, value), context)
  }

  private def standInProcessLocalAssign(node: AST.Assignment, context: LocalContext): Term = {
    val id = node.lhs.asInstanceOf[AST.Id]
    val bind = context.lookup(id.name)
    // Target-type the RHS with the variable's declared type so empty
    // collection literals (`xs = []`) adopt it instead of defaulting to Object.
    val expectedType = if (bind != null) bind.tp else null
    var value: Term = typed(node.rhs, context, expectedType).getOrElse(null)
    if (value == null) return null
    if (bind == null) {
      // Assigning to a name whose declaration failed to type: the root cause is
      // already reported, so stay silent rather than adding a misleading
      // "variable is not found" (#333).
      if (!context.isFailedDeclaration(id.name)) {
        // A plain primary-constructor parameter is not a field, so it cannot be assigned in a method
        // either; say so, as for a read (#2515).
        if (!context.isStatic && bodyContext.definition.findField(id.name) == null &&
            bodyContext.definition.primaryParameterNames.contains(id.name))
          bodyContext.report(VARIABLE_NOT_FOUND, id, id.name, context.allNames.toArray, null, java.lang.Boolean.TRUE)
        else bodyContext.report(VARIABLE_NOT_FOUND, id, id.name, context.allNames.toArray)
      }
      return null
    }
    if (!bind.isMutable) {
      bodyContext.report(CANNOT_ASSIGN_TO_VAL, id, id.name)
      return null
    }

    // A reassignment invalidates any flow-sensitive narrowing of this var: from
    // here on the path its type is the declared type again (issues #288/#289).
    context.clearFlowNarrowing(id.name)

    if (value.`type`.isBottomType) return value

    val frame = bind.frameIndex
    val index = bind.index
    val leftType = bind.tp
    value = assignToVariable(id.name, node.rhs, leftType, value)
    if (value != null) new SetLocal(frame, index, leftType, value) else null
  }

  private def standInProcessArrayAssign(node: AST.Assignment, context: LocalContext): Term = {
    var value = typed(node.rhs, context).getOrElse(null)
    val indexing = node.lhs.asInstanceOf[AST.Indexing]
    val target = typed(indexing.lhs, context).getOrElse(null)
    var index = typed(indexing.rhs, context).getOrElse(null)
    if (value == null || target == null || index == null) return null
    if (target.isBasicType || target.isNullType) {
      bodyContext.report(INCOMPATIBLE_TYPE, indexing.lhs, bodyContext.rootClass, target.`type`)
      return null
    }
    if (target.isArrayType) {
      val targetType = target.`type`.asInstanceOf[ArrayType]
      // Try to unbox Integer to int for array index
      if (!index.isBasicType) {
        Boxing.unboxedType(bodyContext.table, index.`type`) match {
          case Some(bt) if bt.isInteger => index = Boxing.unboxing(bodyContext.table, index, bt)
          case _ => // will fail below
        }
      }
      if (!(index.isBasicType && index.`type`.asInstanceOf[BasicType].isInteger)) {
        bodyContext.report(INCOMPATIBLE_TYPE, indexing.rhs, BasicType.INT, index.`type`)
        return null
      }
      if (value.`type`.isBottomType) return value
      value = processAssignable(node.rhs, targetType.base, value)
      if (value == null) return null
      new SetArray(target, index, value)
    } else {
      target.`type` match {
        case tv: TypeVariableType if tv.nullability == Nullability.Nullable =>
          // A bare [T] ranges over nullable types: indexed assignment
          // dereferences the receiver just like the read path
          // (ConstructionTyping.typeIndexing) already special-cases, so this
          // needs the same null check first instead of being treated as an
          // ordinary ObjectType target below.
          bodyContext.report(TYPE_PARAMETER_MAY_BE_NULL, indexing.lhs, tv.displayName)
          null
        case objType: ObjectType =>
          val params = Array[Term](index, value)
          // List/array-list style containers expose set(index, value); Map-style
          // containers use put(key, value). Try set first, then put, so both
          // `list[i] = v` and `map[k] = v` work.
          tryFindMethod(node, objType, "set", Array[Term](index, value)) match {
            case Right(method) =>
              if (value.`type`.isBottomType) value else indexedCall(indexing, node.rhs, target, method, params)
            case Left(_) =>
              tryFindMethod(node, objType, "put", Array[Term](index, value)) match {
                case Right(method) =>
                  if (value.`type`.isBottomType) value else indexedCall(indexing, node.rhs, target, method, params)
                case Left(_) =>
                  bodyContext.report(METHOD_NOT_FOUND, node, target.`type`, "set", types(params))
                  if (value.`type`.isBottomType) value else null
              }
          }
        case nullable: NullableType =>
          // `b[i] = v` where `b: List[Int]?`: same reasoning as the read path
          // in ConstructionTyping.typeIndexing -- indexing dereferences the
          // receiver, so this gets the same null-safety error (E0070) as
          // `b.field = v` instead of the generic INVALID_METHOD_CALL_TARGET
          // (E0041) below.
          bodyContext.report(NULLABLE_MEMBER_ACCESS, indexing.lhs, nullable.displayName, "indexing")
          null
        case other =>
          // e.g. assigning through a nullable receiver: unwrap it first
          bodyContext.report(INVALID_METHOD_CALL_TARGET, indexing.lhs, other)
          null
      }
    }
  }

  /**
   * `xs[i] = v` / `m[k] = v` as the `set`/`put` call it stands for, with the index and
   * the value checked against that method's parameters as the receiver instantiates
   * them, the way `xs.set(i, v)` is (#2332): a `U` must not fit the `T` of a
   * `List[T]` just because both erase to `Object`. A generic `set[X]` keeps the
   * resolution-time check only. No W0012 for a `null` value: the indexed form never
   * had one.
   */
  private def indexedCall(indexing: AST.Indexing, rhs: AST.Node, target: Term, method: Method, params: Array[Term]): Term =
    if (method.typeParameters.nonEmpty || method.argumentCount != params.length) new Call(target, method, params)
    else {
      val subst = TypeSubstitution.hierarchySubstitution(target.`type`, method.affiliation, TypeSubstitution.isSelfReceiver(target))
      val slots = TypeSubst.paramArgs(method, subst, scala.collection.immutable.Map.empty)
      // `null` into a slot a primitive type argument fills (`xs[0] = null` on a `List[Int]`) is
      // E0000 with the `Int?` hint, as `xs.set(0, null)` is (#2991).
      val nullIntoPrimitive = Seq(indexing.rhs -> 0, rhs -> 1).filter { case (_, i) =>
        params(i).`type`.isNullType && method.argumentTypeAt(i).isInstanceOf[TypeVariableType] &&
          ArgumentHelpers.primitiveOfNonNullBox(slots(i)).isDefined
      }
      if (nullIntoPrimitive.nonEmpty) {
        nullIntoPrimitive.foreach { case (node, i) =>
          bodyContext.report(INCOMPATIBLE_TYPE, node, ArgumentHelpers.primitiveOfNonNullBox(slots(i)).get, params(i).`type`,
            onion.compiler.SemanticErrorReporter.PrimitiveTypeArgumentNullHint)
        }
        null
      } else {
        val index = body.processAssignable(indexing.rhs, slots(0), params(0), suppressNullWarning = true)
        val value = body.processAssignable(rhs, slots(1), params(1), suppressNullWarning = true)
        if (index == null || value == null) null else new Call(target, method, Array[Term](index, value))
      }
    }

  private def standInProcessMemberAssign(node: AST.Assignment, context: LocalContext): Term = {
    node match {
      case AST.Assignment(_, selection@AST.MemberSelection(_, _, _), expression) =>
        val contextClass = bodyContext.definition
        val target0 = typed(selection.target, context).getOrElse(null)
        if (target0 == null) return null
        if (target0.`type`.isNullType) {
          bodyContext.report(INCOMPATIBLE_TYPE, selection.target, bodyContext.rootClass, target0.`type`)
          return null
        }
        // A nullable receiver (`b.field = v` where b: Box?) cannot be dereferenced
        // without a null check, mirroring the read path
        // (MemberSelectionResolutionSupport.normalizeTarget) and the method-call path
        // (MethodTargetTypingSupport.normalizeMethodCallTarget), both of which already
        // report NULLABLE_MEMBER_ACCESS here. Previously this fell through to the
        // generic INVALID_METHOD_CALL_TARGET below (the same message a genuinely
        // invalid target like a type parameter gets), giving no hint that `?.`, `?:`,
        // `!!`, or a null check would fix it -- even though the equivalent read
        // (`b.field`) already gave that hint.
        target0.`type` match {
          case tv: TypeVariableType if tv.nullability == Nullability.Nullable =>
            // A bare [T] ranges over nullable types, mirroring the read path
            // (MemberSelectionResolutionSupport.normalizeMemberSelectionTarget)
            // and the method-call path (MethodTargetTypingSupport.
            // normalizeMethodCallTarget), both of which already report this --
            // TypeVariableType is itself an ObjectType, so without this case
            // `this.item.field = v` on a nullable T fell straight into the
            // ordinary field-assignment path below with no diagnostic at all.
            bodyContext.report(TYPE_PARAMETER_MAY_BE_NULL, selection.target, tv.displayName)
            return null
          case nullable: NullableType =>
            bodyContext.report(NULLABLE_MEMBER_ACCESS, selection.target, nullable.displayName)
            return null
          case _ =>
        }
        // A primitive target (e.g. `n.bogus = 5` where n: Int) is boxed first,
        // mirroring the read path (MemberSelectionResolutionSupport.normalizeTarget),
        // so lookup below can report FIELD_NOT_FOUND/FIELD_NOT_ACCESSIBLE with the
        // caret on the member name instead of a generic INCOMPATIBLE_TYPE on the
        // receiver.
        val target = target0.`type` match {
          case basicType: BasicType if basicType == BasicType.VOID =>
            bodyContext.report(INCOMPATIBLE_TYPE, selection.target, bodyContext.rootClass, basicType)
            return null
          case _: BasicType => Boxing.boxing(bodyContext.table, target0)
          case _ => target0
        }
        val targetType = target.`type` match {
          case objType: ObjectType => objType
          case other =>
            // e.g. assigning through a nullable receiver: unwrap it first
            bodyContext.report(INVALID_METHOD_CALL_TARGET, selection.target, other)
            return null
        }
        if (!MemberAccess.ensureTypeAccessible(typing, selection, targetType, contextClass)) return null
        val name = selection.name
        val field: FieldRef = MemberAccess.findField(targetType, name)
        // Pre-compute the field's (substituted) type so the RHS is target-typed
        // -- lets `this.items = []` adopt List[T] rather than defaulting Object.
        val fieldExpected: Type =
          if (field != null && MemberAccess.isMemberAccessible(field, bodyContext.definition, targetType)) {
            val subst = TypeSubstitution.hierarchySubstitution(target.`type`, field.affiliation, TypeSubstitution.isSelfReceiver(target))
            TypeSubstitution.substituteType(field.`type`, subst, scala.collection.immutable.Map.empty, defaultToBound = false)
          } else null
        val value: Term = typed(expression, context, fieldExpected).getOrElse(null)
        if (value == null) return null
        if (field != null && MemberAccess.isMemberAccessible(field, bodyContext.definition, targetType)) {
          if (Modifier.isFinal(field.modifier) && (context.constructor == null || !target.isInstanceOf[This])) {
            bodyContext.report(CANNOT_ASSIGN_TO_VAL, selection, field.name)
            return null
          }
          val expected = fieldExpected
          if (value.`type`.isBottomType) return value
          val term = processAssignable(expression, expected, value)
          if (term == null) return null
          // The receiver's location, which only diagnostics read (codegen emits no line for a
          // field write): E0110 points at `o` in `o.t = ...` (#2599).
          return new SetField(Option(selection.target).map(_.location).orElse(Option(selection.location)).orNull, target, field, term)
        }
        if (field != null) {
          // The field exists but is not accessible from here (the accessible case
          // returned above). Writing it is an error; previously this fell through
          // to the setter lookup and silently became a no-op. A property-style
          // setter is only considered when there is no matching field.
          bodyContext.report(FIELD_NOT_ACCESSIBLE, selection, targetType, name, bodyContext.definition)
          return null
        }
        tryFindMethod(selection, targetType, setter(name), Array[Term](value), receiver = targetType) match {
          case Right(method) =>
            if (value.`type`.isBottomType) value else new Call(target, method, Array[Term](value))
          case Left(_) =>
            // No matching field and no property setter: the target does not exist.
            // Previously this returned null with no diagnostic, so a typo like
            // `obj.wrong = v` was a silent no-op. Report it like the read path does.
            if (value.`type`.isBottomType) value
            else {
              bodyContext.report(FIELD_NOT_FOUND, selection, targetType, name)
              null
            }
        }
      case _ =>
        bodyContext.report(LVALUE_REQUIRED, node)
        null
    }
  }

  private def standInTypeAssignment(node: AST.Assignment, context: LocalContext): Option[Term] =
    node.lhs match {
      case id: AST.Id =>
        // A bare name that is an instance field assigns through `this`
        // (implicit field access); otherwise it's a local assignment.
        if (context.lookup(id.name) == null && isImplicitInstanceField(id.name, context)) {
          val rewritten = AST.Assignment(node.location,
            AST.MemberSelection(node.location, AST.CurrentInstance(node.location), id.name), node.rhs)
          Option(standInProcessMemberAssign(rewritten, context))
        } else if (context.lookup(id.name) == null) {
          // A static field of this class or a top-level var: once the name is found there, a
          // failed assignment is that field's error alone, never a fallback to the local
          // path, which would add a bogus "local variable is not found" (#2319).
          implicitStaticField(id.name) match {
            case Some((owner, field)) => Option(processImplicitStaticFieldAssign(owner, field, node, context))
            case None => Option(standInProcessLocalAssign(node, context))
          }
        } else {
          Option(standInProcessLocalAssign(node, context))
        }
      case _: AST.Indexing =>
        Option(standInProcessArrayAssign(node, context))
      case _: AST.MemberSelection =>
        Option(standInProcessMemberAssign(node, context))
      case _: AST.StaticMemberSelection =>
        Option(standInProcessStaticFieldAssign(node, context))
      case _: AST.SafeMemberSelection =>
        // `obj?.field = value`: safe navigation short-circuits to null at
        // runtime, which has no sensible meaning as an assignment target, so
        // this is rejected the same as any other non-lvalue -- but it's a
        // common enough mistake (the read form `obj?.field` is valid) to earn
        // its own hint instead of the generic message.
        bodyContext.report(LVALUE_REQUIRED, node, java.lang.Boolean.TRUE)
        None
      case _: AST.SafeIndexing =>
        // `obj?[index] = value`: same reasoning as `obj?.field = value`
        // above -- `?[]` short-circuits to null on a null receiver, so this
        // can't be an assignment target either. Same hint, worded for the
        // indexing form (the read form `obj?[index]` is valid).
        bodyContext.report(LVALUE_REQUIRED, node, "indexing")
        None
      case _ =>
        // e.g. (null = expr): not an assignable target; report instead of
        // silently dropping (a silent None leaves zero errors and a null
        // condition reaching codegen)
        bodyContext.report(LVALUE_REQUIRED, node)
        None
    }

  /** Whether a bare name denotes a non-static field of the current class reachable through `this`. */
  private def isImplicitInstanceField(name: String, context: LocalContext): Boolean = {
    if (context.isStatic) return false
    val field = bodyContext.definition.findField(name)
    field != null && (field.modifier & AST.M_STATIC) == 0
  }

  /**
   * A bare-name assignment may target a static field of the current class or a
   * top-level val/var (a static field on the synthetic top-level class). Emit a
   * SetStaticField so top-level functions, main, and other classes can reassign
   * top-level vars. None when no such static field exists (falls back to local).
   */
  /** The static field a bare name assigns through when it has no local binding: one of
    * the current class, else a top-level var on the script's synthetic class, else (only
    * when neither has a field of that name) a static inherited from a superclass, as a
    * bare read sees it (#3175). The top-level var keeps priority over the inherited
    * static, so a program that compiled before still writes the same field (#3202). */
  private[typing] def implicitStaticField(name: String): Option[(ClassType, FieldRef)] =
    def isStatic(f: FieldRef): Boolean = (f.modifier & AST.M_STATIC) != 0
    val own = Option(bodyContext.definition.field(name))
    val topLevel = bodyContext.topLevelClass.flatMap(tc => Option(tc.field(name)).map(f => (tc, f)))
    if (own.isDefined || topLevel.isDefined)
      own.map(f => (bodyContext.definition, f)).orElse(topLevel).filter { case (_, f) => isStatic(f) }
    else
      Option(bodyContext.definition.findField(name)).filter(isStatic).map(f => (bodyContext.definition, f))

  private def processImplicitStaticFieldAssign(
    owner: ClassType, field: FieldRef, node: AST.Assignment, context: LocalContext
  ): Term = {
    val value = typed(node.rhs, context, field.`type`).getOrElse(null)
    // A top-level `var` is flow-narrowed by its name, like a local; a
    // reassignment ends that narrowing from here on.
    context.clearFlowNarrowing(field.name)
    if (value == null) null
    else if (!MemberAccess.isMemberAccessible(field, bodyContext.definition)) {
      // An inherited private static is as unreachable bare as through `A::K` (#3155, #3175).
      bodyContext.report(FIELD_NOT_ACCESSIBLE, node.lhs, field.affiliation, field.name, bodyContext.definition)
      null
    }
    else if (isReadOnly(field)) {
      bodyContext.report(CANNOT_ASSIGN_TO_VAL, node.lhs, field.name)
      null
    }
    else if (value.`type`.isBottomType) value
    else {
      val term = assignToVariable(field.name, node.rhs, field.`type`, value)
      if (term == null) null else new SetStaticField(owner, field, term)
    }
  }

  private def standInProcessStaticFieldAssign(node: AST.Assignment, context: LocalContext): Term = {
    node.lhs match {
      case selection: AST.StaticMemberSelection =>
        typing.mapFrom(selection.typeRef) match {
          case Some(typeRef: ClassType) =>
            val field = MemberAccess.findField(typeRef, selection.name)
            if (field == null) {
              bodyContext.report(FIELD_NOT_FOUND, selection, typeRef, selection.name)
              return null
            }
            if (!Modifier.isStatic(field.modifier)) {
              bodyContext.report(FIELD_NOT_FOUND, selection, typeRef, selection.name)
              return null
            }
            if (!MemberAccess.isMemberAccessible(field, bodyContext.definition)) {
              bodyContext.report(FIELD_NOT_ACCESSIBLE, selection, typeRef, selection.name, bodyContext.definition)
              return null
            }
            if (isReadOnly(field)) {
              bodyContext.report(CANNOT_ASSIGN_TO_VAL, selection, field.name)
              return null
            }
            val value = typed(node.rhs, context, field.`type`).getOrElse(null)
            if (value == null) return null
            if (value.`type`.isBottomType) return value
            val term = processAssignable(node.rhs, field.`type`, value)
            if (term == null) return null
            new SetStaticField(typeRef, field, term)
          case Some(other) =>
            bodyContext.report(INCOMPATIBLE_TYPE, selection, bodyContext.rootClass, other)
            null
          case None => null
        }
      case _ =>
        bodyContext.report(LVALUE_REQUIRED, node)
        null
    }
  }

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  /**
   * A reassignment of the variable `name`. When the variable is a `List[E]` and the value is
   * another `Iterable[E]` (a set, a range, `map.values()`), the E0000 also says to declare the
   * variable `Iterable[E]`: `var xs = (1..3).map { ... }` is a `List` since #2496, so a later
   * `xs = someSet` stopped compiling.
   */
  private def assignToVariable(name: String, rhs: AST.Node, target: Type, value: Term): Term =
    iterableWideningOf(target, value.`type`) match {
      case Some(wider) =>
        bodyContext.report(INCOMPATIBLE_TYPE, rhs, target, value.`type`, SemanticErrorReporter.WidenToIterableHint(name, wider))
        null
      case None => processAssignable(rhs, target, value)
    }

  /** `Iterable[E]` when `target` is `List[E]` and `actual` is an `Iterable[E]` that is not a
   *  `List`, so it can never be assigned to `target`; otherwise None. */
  private def iterableWideningOf(target: Type, actual: Type): Option[Type] =
    AssignmentTyping.iterableWideningOf(bodyContext.table, target, actual)

  private def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type = null): Either[Boolean, Method] =
    body.tryFindMethod(node, target, name, params, receiver)

  private def types(terms: Array[Term]): Array[Type] =
    body.types(terms)

  private def setter(name: String): String =
    "set" + Character.toUpperCase(name.charAt(0)) + name.substring(1)
}
