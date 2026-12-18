package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/** Outcome of attempting to lower `a[i] op= v` via temp-bound receiver/index. */
private sealed trait IndexingAssignOutcome
private object IndexingAssignOutcome {
  case class Success(term: Term) extends IndexingAssignOutcome
  case object Failed extends IndexingAssignOutcome
  case object NotApplicable extends IndexingAssignOutcome
}

private[compiler] final class SimpleExpressionTypingSupport(
  bodyContext: TypingBodyContext,
  typed: (AST.Expression, LocalContext, Type) => Option[Term],
  typeMemberSelection: (AST.MemberSelection, LocalContext) => Option[Term],
  typeAssignment: (AST.Assignment, LocalContext) => Option[Term],
  trySelfMethodQuiet: (AST.Id, LocalContext) => Option[Term],
  assignability: AssignabilitySupport
) {
  def typeSimple(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    node match {
      case node@AST.AdditionAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, ADD, context)
      case node@AST.SubtractionAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, SUBTRACT, context)
      case node@AST.MultiplicationAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, MULTIPLY, context)
      case node@AST.DivisionAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, DIVIDE, context)
      case node@AST.ModuloAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, MOD, context)
      case node@AST.BitAndAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_AND, context)
      case node@AST.BitOrAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_OR, context)
      case node@AST.XorAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, XOR, context)
      case node@AST.LeftShiftAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_SHIFT_L2, context)
      case node@AST.MathRightShiftAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_SHIFT_R2, context)
      case node@AST.LogicalRightShiftAssignment(_, left, right) =>
        typeBinaryAssignment(node, left, right, BIT_SHIFT_R3, context)
      case node@AST.CharacterLiteral(loc, v) =>
        Some(new CharacterValue(loc, v))
      case node@AST.ByteLiteral(loc, v) =>
        Some(new ByteValue(loc, v))
      case node@AST.ShortLiteral(loc, v) =>
        Some(new ShortValue(loc, v))
      case node@AST.IntegerLiteral(loc, v, hexEndsInB) =>
        Some(new IntValue(loc, v, hexEndsInB))
      case node@AST.LongLiteral(loc, v) =>
        Some(new LongValue(loc, v))
      case node@AST.FloatLiteral(loc, v) =>
        Some(new FloatValue(loc, v))
      case node@AST.DoubleLiteral(loc, v) =>
        Some(new DoubleValue(loc, v))
      case node@AST.BooleanLiteral(loc, v) =>
        Some(new BoolValue(loc, v))
      case node: AST.ListLiteral =>
        typeListLiteral(node, context, expected)
      case node: AST.MapLiteral =>
        typeMapLiteral(node, context, expected)
      case node@AST.NullLiteral(loc) =>
        Some(new NullValue(loc))
      case node@AST.CurrentInstance(_) =>
        typeCurrentInstance(node, context)
      case node@AST.Id(_, name) =>
        typeIdentifier(node, context)
      case node: AST.UnqualifiedFieldReference =>
        typeUnqualifiedFieldReference(node, context)
      case node@AST.StringLiteral(loc, value) =>
        warnSuspiciousInterpolation(loc, value)
        Some(new StringValue(loc, value, bodyContext.load("java.lang.String")))
      case node: AST.NamedArgument =>
        typed(node.value, context, expected)
      case _ =>
        None
    }

  /**
   * Warn when a plain string literal contains what looks like shell/Kotlin-style
   * interpolation (`${expr}` or `$identifier`), which Onion emits verbatim -- a
   * silent footgun for migrators, who expect `#{expr}`. Only a `$` immediately
   * followed by `{` or a Java identifier-start char triggers this; a lone `$`
   * (e.g. a price string `"$5"` or a trailing `"cost: $"`) does not. At most one
   * warning is emitted per literal.
   */
  private def warnSuspiciousInterpolation(loc: Location, value: String): Unit = {
    if (value == null) return
    val n = value.length
    var i = 0
    while (i < n - 1) {
      if (value.charAt(i) == '$') {
        val next = value.charAt(i + 1)
        if (next == '{') {
          // Show up to the closing brace (or a short prefix) as the snippet.
          val close = value.indexOf('}', i + 2)
          val end = if (close >= 0) close + 1 else math.min(i + 8, n)
          bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
          bodyContext.warningReporter.suspiciousInterpolation(loc, value.substring(i, end))
          return
        } else if (Character.isJavaIdentifierStart(next)) {
          var end = i + 1
          while (end < n && Character.isJavaIdentifierPart(value.charAt(end))) end += 1
          bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
          bodyContext.warningReporter.suspiciousInterpolation(loc, value.substring(i, end))
          return
        }
      }
      i += 1
    }
  }

  private def typeBinaryAssignment(
    node: AST.Expression,
    lhs: AST.Expression,
    rhs: AST.Expression,
    binaryKind: BinaryKind,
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
    binaryKind: BinaryKind,
    context: LocalContext
  ): IndexingAssignOutcome = {
    val target = typed(indexing.lhs, context, null).getOrElse(null)
    if (target == null) return IndexingAssignOutcome.NotApplicable
    val index = typed(indexing.rhs, context, null).getOrElse(null)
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
    binaryKind: BinaryKind,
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

  /** The element type of an expected `List[E]`, or null if `expected` is not one. */
  private val ListLiteralTargets = Set("java.util.List", "java.util.Collection", "java.util.SequencedCollection", "java.lang.Iterable")

  private def expectedListElement(expected: Type): Type = expected match {
    // A list literal is a `List`, so a `Collection[String]` or `Iterable[String]` target
    // gives its element type too: `extends ArrayList[String]([])` (#3171).
    case app: AppliedClassType if ListLiteralTargets.contains(app.raw.name) && app.typeArguments.length == 1 &&
        !app.typeArguments(0).isInstanceOf[WildcardType] =>
      app.typeArguments(0)
    // `List[Int?]?`: the literal is never null, so the outer `?` only widens the target (#3001).
    case n: NullableType => expectedListElement(n.innerType)
    case _ => null
  }

  /**
   * Whether a literal's element of type `actual` lets the literal adopt the expected
   * element type. A slot that mentions a type variable takes only what an assignment
   * to it takes: `[u]` with `u: U` is not a `List[T]` just because `U` and `T` both
   * erase to `Object` (#2332). Other slots keep the plain subtype test, less what
   * the element's own view of the slot's interface contradicts (#2649).
   */
  private def fitsLiteralSlot(expected: Type, actual: Type): Boolean =
    if (TypeCheckingHelpers.containsTypeVariable(expected) && !expected.isInstanceOf[WildcardType])
      assignability.fitsWithoutConversion(expected, actual)
    // `[b]` with `b: JInteger` is no `List[Comparable[String]]`: the element's own view
    // of `Comparable` says `Integer` (#2649), whatever the erasure allows.
    else TypeRules.isAssignable(expected, actual) && !TypeRelations.ownViewRejects(bodyContext.table, expected, actual)

  /** The primitive a non-nullable expected element type stands for (`Int` in `List[Int]`). */
  private def primitiveElement(expectedElem: Type): Option[BasicType] = expectedElem match {
    case null => None
    case b: BasicType if b != BasicType.VOID => Some(b)
    case ct: ClassType if !expectedElem.isNullable => onion.compiler.toolbox.Boxing.primitiveOfBoxName(ct.name)
    case _ => None
  }

  /** Reports a `null` literal element for a primitive slot (`[5, null]` as a `List[Int]`,
   *  `["b": null]` as a `Map[String, Int]`): it would only fail at the first read (#2895).
   *  Rejected at the `null`, as `xs.add(null)` is (#2872). */
  private def nullIntoPrimitive(node: AST.Node, term: Term, expectedSlot: Type): Boolean =
    term.`type`.isNullType && (primitiveElement(expectedSlot) match {
      case Some(primitive) =>
        bodyContext.report(INCOMPATIBLE_TYPE, node, primitive, term.`type`, onion.compiler.SemanticErrorReporter.PrimitiveTypeArgumentNullHint)
        true
      case None => false
    })

  /** W0012 for a `null` literal element in a non-nullable object slot (`["x", null]` as a
   *  `List[String]`, `["b": null]` as a `Map[String, String]`): it would only crash at the
   *  first read (#3260). Same warning, and same exemptions, as `val s: String = null`. */
  /** A class member reads a top-level val whose initializer runs only in its file's `start` (#3271). */
  private def warnTopLevelValOtherEntry(node: AST.Node, tc: ClassType, f: FieldRef): Unit =
    if (bodyContext.unitCount > 1 && (bodyContext.definition ne tc) &&
        (f match { case d: FieldDefinition => d.constantValue == null; case _ => true })) {
      bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
      bodyContext.warningReporter.report(WarningCategory.TopLevelValOtherEntry, node.location,
        onion.compiler.toolbox.Message("warning.W0032", f.name))
    }

  private def warnNullIntoNonNull(node: AST.Node, term: Term, expectedSlot: Type): Unit =
    if (term.`type`.isNullType && expectedSlot != null && !expectedSlot.isBasicType &&
        !expectedSlot.isNullable && !expectedSlot.isNullType && !expectedSlot.isInstanceOf[WildcardType] &&
        !TypeRelations.isBareNullableTypeVariable(expectedSlot) &&
        !TypeCheckingHelpers.containsTypeVariable(expectedSlot)) {
      bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
      bodyContext.warningReporter.nullToNonNullable(node.location, expectedSlot.displayName)
    }

  /**
   * Whether a literal's typed element/value fits the expected slot type: the one fit rule
   * shared by list and map literals. A nullable slot also accepts the non-null inner type
   * (#255), and a generic call into `Int?` may come back typed `Integer?` (#2666, #2693).
   */
  private def fitsExpectedSlot(slot: Type, t: Term): Boolean = {
    val nonNull = slot match { case n: NullableType => n.innerType; case _ => slot }
    val boxedNullable: Type = slot match {
      case n: NullableType if n.innerType.isBasicType && n.innerType != BasicType.VOID =>
        NullableType.of(Boxing.boxedType(bodyContext.table, n.innerType.asInstanceOf[BasicType]))
      case _ => null
    }
    fitsLiteralSlot(slot, t.`type`) ||
      (nonNull != null && fitsLiteralSlot(nonNull, normalizeListElementType(t.`type`))) ||
      (boxedNullable != null && fitsLiteralSlot(boxedNullable, t.`type`))
  }

  private def typeListLiteral(node: AST.ListLiteral, context: LocalContext, expected: Type): Option[Term] = {
    val typedElements = new Array[Term](node.elements.size)
    val expectedElem = expectedListElement(expected)
    var elementType: Type = null
    var failed = false
    var sawNull = false
    var incompatibleLeft: Type = null
    var incompatibleRight: Type = null

    // An empty `[]`/`[:]` has no type of its own: type it after its siblings and
    // from theirs, so `[[1, 2], []]` is a List[List[Int]], not a List[Object].
    val order = node.elements.zipWithIndex.sortBy { case (e, _) => if (isEmptyCollectionLiteral(e)) 1 else 0 }
    order.foreach { case (element, index) =>
      if (!failed) {
        val typedElement = typed(element, context, siblingExpected(expectedElem, elementType, element)).orNull
        if (typedElement == null) {
          failed = true
        } else if (typedElement.`type` eq BasicType.VOID) {
          // A void-typed expression (e.g. a call to a void method) cannot be a
          // collection element; report it rather than trying to box `void`,
          // which used to crash the compiler (I0000).
          bodyContext.report(INCOMPATIBLE_TYPE, element, bodyContext.rootClass, BasicType.VOID)
          failed = true
        } else if (nullIntoPrimitive(element, typedElement, expectedElem)) {
          failed = true
        } else {
          warnNullIntoNonNull(element, typedElement, expectedElem)
          typedElements(index) = typedElement
          val normalizedType = normalizeListElementType(typedElement.`type`)
          if (normalizedType.isNullType) sawNull = true
          if (elementType == null) {
            elementType = normalizedType
          } else {
            val merged = mergeListElementType(elementType, normalizedType)
            if (merged == null) {
              failed = true
              incompatibleLeft = elementType
              incompatibleRight = normalizedType
            } else {
              elementType = merged
            }
          }
        }
      }
    }

    if (failed) {
      if (incompatibleLeft != null && incompatibleRight != null) {
        bodyContext.report(INCOMPATIBLE_TYPE, node, incompatibleLeft, incompatibleRight)
      }
      None
    } else {
      // For a nullable expected element (`List[Integer?]`), an element also fits
      // when it is assignable to the non-null (boxed) inner type: a fresh literal
      // whose elements are all `Integer` can be typed `List[Integer?]` since the
      // nullable type is wider. This makes a nullable-wrapper annotation behave
      // like the primitive `List[Int?]` form (#255); it only widens the adopt
      // condition, so existing cases are unaffected.
      val expectedNonNull = expectedElem match {
        case n: NullableType => n.innerType
        case _ => expectedElem
      }
      def fitsExpectedElement(t: Term): Boolean = fitsExpectedSlot(expectedElem, t)
      val finalElementType =
        if (typedElements.isEmpty) (if (expectedElem != null) expectedElem else bodyContext.rootClass)
        // Target-type the literal: if every element fits the expected element type,
        // adopt it, so `val xs: List[String?] = ["a", null]` builds a List[String?]
        // and `val es: List[Event] = [new Click(..), new Key(..)]` builds a
        // List[Event] rather than a List of the elements' widened join (which for
        // distinct subtypes is Object and then fails to assign). Checking each
        // element (not their join) is what makes the mixed-subtype case work; it is
        // sound because a literal creates a fresh list of that element type.
        else if (expectedElem != null && typedElements.forall(fitsExpectedElement)) expectedElem
        // No target type: a `null` element makes the element type nullable, so
        // `[5, null]` is a List[Int?] and cannot slip into a List[Int] slot (#2998).
        else if (sawNull && !elementType.isNullType && !elementType.isInstanceOf[NullableType]) NullableType.of(elementType)
        else elementType
      val elements =
        if (finalElementType eq expectedElem) typedElements.map(widenToSlot(_, expectedElem))
        else typedElements
      val listType = AppliedClassType(bodyContext.load("java.util.List"), scala.collection.immutable.List(finalElementType))
      Some(new ListLiteral(elements, listType))
    }
  }

  private def typeCurrentInstance(node: AST.CurrentInstance, context: LocalContext): Option[Term] = {
    // `self` is retired (RFC #2788): report it at every use, and keep typing it as `this` so
    // a file shows all of them at once. In static code it replaces E0050.
    if (node.spelledSelf) bodyContext.reportRetiredSelf(node)
    val thisBinding = context.lookup("this")
    if (thisBinding != null) {
      context.recordUsage("this")
      // A nullable `self` receiver (`extension T? { ... }`) can be smart-cast by
      // a null check just like any other immutable local (issue: self/this was
      // never narrowed, so a null-guarded `self` inside such an extension always
      // stayed nullable).
      val effectiveType = context.getEffectiveType("this")
      if (effectiveType != thisBinding.tp) Some(new AsInstanceOf(new RefLocal(thisBinding), effectiveType))
      else Some(new RefLocal(thisBinding))
    } else if (context.isStatic) {
      if (!node.spelledSelf) bodyContext.report(CURRENT_INSTANCE_NOT_AVAILABLE, node)
      None
    } else if (context.isClosure) {
      // Inside a closure 'this'/'self' denotes the enclosing instance,
      // reached through the closure's this$0 field
      Some(new OuterThis(bodyContext.definition.selfType))
    } else {
      Some(new This(node.location, bodyContext.definition.selfType))
    }
  }

  /** The flow narrowing of `name` when `term` really is the top-level script's static field of that
    * name (a same-named field of another class must not pick up the narrowing). */
  private def topLevelVarFlowNarrowing(term: Term, name: String, context: LocalContext): Option[Type] =
    term match {
      case ref: RefStaticField if bodyContext.topLevelClass.contains(ref.field.affiliation) => context.getFlowNarrowing(name)
      case _ => None
    }

  private def typeIdentifier(node: AST.Id, context: LocalContext): Option[Term] = {
    val bind = context.lookup(node.name)
    if (bind != null) {
      context.recordUsage(node.name)
      val effectiveType = context.getEffectiveType(node.name)
      val ref = new RefLocal(bind)
      ref.knownNonNull = context.isKnownNonNull(node.name)
      ref.elementsNonNull = context.hasElementsNonNull(node.name)
      if (effectiveType != bind.tp) Some(new AsInstanceOf(ref, effectiveType))
      else Some(ref)
    } else if (context.laterParameterNames.contains(node.name)) {
      // A default argument naming its own or a later parameter: those are not bound yet.
      bodyContext.report(VARIABLE_NOT_FOUND, node, node.name, context.allNames.toArray, null, null, java.lang.Boolean.TRUE)
      None
    } else {
      // Implicit field access: a bare name with no local binding resolves to a
      // field of the current class -- this.<name> for an instance field, the
      // static field directly for a static one.
      resolveImplicitField(node, context) match {
        case Some(term) =>
          // Smart-cast an implicitly-accessed val field narrowed by a null check.
          context.getFieldNarrowing(node.name).orElse(topLevelVarFlowNarrowing(term, node.name, context)) match {
            case Some(nt) if nt != term.`type` => Some(new AsInstanceOf(term, nt))
            case _ => Some(term)
          }
        case None =>
          // A bare name may be a top-level val/var, which lives as a static field
          // on the synthetic top-level class. Resolve it as a static-field read so
          // top-level functions, main, and methods of other classes can all reach it.
          val topStatic = bodyContext.topLevelClass.flatMap { tc =>
            val f = tc.field(node.name)
            if (f != null && (f.modifier & AST.M_STATIC) != 0) {
              warnTopLevelValOtherEntry(node, tc, f)
              Some(new RefStaticField(node.location, tc, f))
            } else None
          }
          topStatic match {
            case Some(term) =>
              // A top-level `var` flow-narrowed by a null check (RFC #2031 option 2).
              topLevelVarFlowNarrowing(term, node.name, context) match {
                case Some(nt) if nt != term.`type` => Some(new AsInstanceOf(term, nt))
                case _ => Some(term)
              }
            case None =>
              // Fields that can't be reached this way (e.g. an instance field from
              // a static method) still suggest the qualified form to use.
              // A name whose own declaration failed to type is already accounted
              // for by that error; saying "not found" once per use would be both
              // wrong (it *is* declared) and louder than the root cause (#333).
              if (!context.isFailedDeclaration(node.name)) {
                if (!context.isStatic && bodyContext.definition.findField(node.name) == null &&
                    bodyContext.definition.primaryParameterNames.contains(node.name))
                  // A plain primary-constructor parameter is not a field; only `val`/`var` ones are (#2515).
                  bodyContext.report(VARIABLE_NOT_FOUND, node, node.name, context.allNames.toArray, null, java.lang.Boolean.TRUE)
                else fieldQualificationHint(node.name, context) match {
                  case Some(hint) => bodyContext.report(VARIABLE_NOT_FOUND, node, node.name, context.allNames.toArray, hint)
                  case None =>
                    if (namesResolvableClass(node.name)) bodyContext.report(CLASS_USED_AS_VALUE, node, node.name)
                    else bodyContext.report(VARIABLE_NOT_FOUND, node, node.name, context.allNames.toArray)
                }
              }
              None
          }
      }
    }
  }

  /**
   * Resolve a bare name as a field of the current class: the static field
   * directly, or the instance field through `this` when not in a static
   * context. None when no such field is reachable.
   */
  private def resolveImplicitField(node: AST.Id, context: LocalContext): Option[Term] = {
    val field = bodyContext.definition.findField(node.name)
    if (field == null)
      // No field by that name -- try a zero-arg method of the enclosing class
      // next (a bare, receiver-less, parens-less call resolving like
      // `self.<name>`), before this bare name is reported as not found (#2013).
      trySelfMethodQuiet(node, context)
    else if ((field.modifier & AST.M_STATIC) != 0) {
      // An inherited private static field is as unreachable bare as through `A::K` (#3155).
      // The error is reported here and the term kept, so the caller does not add "not found".
      if (!MemberAccess.isMemberAccessible(field, bodyContext.definition))
        bodyContext.report(FIELD_NOT_ACCESSIBLE, node, field.affiliation, node.name, bodyContext.definition)
      Some(new RefStaticField(node.location, bodyContext.definition, field))
    }
    else if (!context.isStatic)
      typeMemberSelection(AST.MemberSelection(node.location, AST.CurrentInstance(node.location), node.name), context)
    else None
  }

  /**
   * The qualified form to suggest when a bare name names a field that implicit
   * access can't reach (an instance field referenced from a static context).
   */
  private def fieldQualificationHint(name: String, context: LocalContext): Option[String] = {
    val field = bodyContext.definition.findField(name)
    if (field != null) {
      if ((field.modifier & AST.M_STATIC) != 0) Some(s"${bodyContext.definition.name}::$name")
      else if (!context.isStatic) Some(s"this.$name")
      else None
    } else extensionReceiverMemberHint(name, context)
  }

  /**
   * Inside an `extension` block, the receiver is bound as an ordinary local named
   * `this` (`MethodBodySupport.prepareExtensionContext`), not the enclosing class --
   * the synthetic extension container carries no fields and isn't the receiver's
   * type, so `bodyContext.definition.findField` and the zero-arg-method fallback
   * (#2013, gated on `!context.isStatic`, which an extension method always is)
   * both miss even though the explicit `self.<name>`/`this.<name>` form already
   * resolves against that very binding. Detect it here and hint the explicit form,
   * the same way an instance field unreachable from a static context is hinted.
   */
  private def extensionReceiverMemberHint(name: String, context: LocalContext): Option[String] =
    if (context.lookup("this") == null) None
    else context.getEffectiveType("this") match {
      case receiver: ObjectType =>
        val hasMember = receiver.field(name) != null || receiver.findMethod(name, Array.empty).nonEmpty
        if (hasMember) Some(s"this.$name") else None
      case _ => None
    }

  /**
   * True when a bare name that failed ordinary variable/field lookup is actually a
   * resolvable class -- the mirror image of the local-shadows-a-type probe in
   * `typeStaticMethodCall` (`System.currentTimeMillis()` written with `.` instead of
   * `::`, see #CLASS_USED_AS_VALUE). Resolves through the name resolver directly
   * (imports, aliases, same-package classes) rather than `typing.mapFrom`, which
   * would itself report CLASS_NOT_FOUND on a genuine miss -- this is only a probe,
   * so a miss must stay silent and fall through to the plain "not found" message.
   * A bare type parameter (`T`) resolves too but is never what this hint means, so
   * it's excluded explicitly.
   */
  private def namesResolvableClass(name: String): Boolean =
    name.nonEmpty && name.head.isUpper && (bodyContext.mapper.map(AST.ReferenceType(name, false)) match {
      case _: TypedAST.TypeVariableType => false
      case _: TypedAST.ClassType => true
      case _ => false
    })

  private def typeUnqualifiedFieldReference(node: AST.UnqualifiedFieldReference, context: LocalContext): Option[Term] =
    if (context.isStatic) {
      bodyContext.report(VARIABLE_NOT_FOUND, node, node.name, context.allNames.toArray)
      None
    } else {
      val selection = AST.MemberSelection(node.location, AST.CurrentInstance(node.location), node.name)
      typeMemberSelection(selection, context)
    }

  /** The (key, value) types of an expected `Map[K, V]`, or (null, null). */
  private def expectedMapKeyValue(expected: Type): (Type, Type) = expected match {
    case app: AppliedClassType if app.raw.name == "java.util.Map" && app.typeArguments.length == 2 =>
      (app.typeArguments(0), app.typeArguments(1))
    case n: NullableType => expectedMapKeyValue(n.innerType)
    case _ => (null, null)
  }

  private def typeMapLiteral(node: AST.MapLiteral, context: LocalContext, expected: Type): Option[Term] = {
    val keys = new Array[Term](node.entries.size)
    val values = new Array[Term](node.entries.size)
    val (expectedKey, expectedValue) = expectedMapKeyValue(expected)
    var keyType: Type = null
    var valueType: Type = null
    var sawNullKey = false
    var sawNullValue = false
    var failed = false

    val order = node.entries.zipWithIndex.sortBy { case ((_, v), _) => if (isEmptyCollectionLiteral(v)) 1 else 0 }
    order.foreach { case ((keyExpr, valueExpr), index) =>
      if (!failed) {
        val typedKey = typed(keyExpr, context, expectedKey).orNull
        val typedValue = typed(valueExpr, context, siblingExpected(expectedValue, valueType, valueExpr)).orNull
        if (typedKey == null || typedValue == null) {
          failed = true
        } else if (typedKey.`type` eq BasicType.VOID) {
          bodyContext.report(INCOMPATIBLE_TYPE, keyExpr, bodyContext.rootClass, BasicType.VOID)
          failed = true
        } else if (typedValue.`type` eq BasicType.VOID) {
          bodyContext.report(INCOMPATIBLE_TYPE, valueExpr, bodyContext.rootClass, BasicType.VOID)
          failed = true
        } else if (nullIntoPrimitive(keyExpr, typedKey, expectedKey) || nullIntoPrimitive(valueExpr, typedValue, expectedValue)) {
          failed = true
        } else {
          warnNullIntoNonNull(keyExpr, typedKey, expectedKey)
          warnNullIntoNonNull(valueExpr, typedValue, expectedValue)
          keys(index) = typedKey
          values(index) = typedValue
          val normalizedKey = normalizeListElementType(typedKey.`type`)
          val normalizedValue = normalizeListElementType(typedValue.`type`)
          if (normalizedKey.isNullType) sawNullKey = true
          if (normalizedValue.isNullType) sawNullValue = true
          if (keyType == null) {
            keyType = normalizedKey
            valueType = normalizedValue
          } else {
            val mergedKey = mergeListElementType(keyType, normalizedKey)
            val mergedValue = mergeListElementType(valueType, normalizedValue)
            if (mergedKey == null) {
              failed = true
              bodyContext.report(INCOMPATIBLE_TYPE, keyExpr, keyType, normalizedKey)
            } else if (mergedValue == null) {
              failed = true
              bodyContext.report(INCOMPATIBLE_TYPE, valueExpr, valueType, normalizedValue)
            } else {
              keyType = mergedKey
              valueType = mergedValue
            }
          }
        }
      }
    }

    if (failed) None
    else {
      // Target-type the entries just like a list literal (see typeListLiteral): if
      // every key/value fits the expected key/value type, adopt it, so a nullable or
      // supertype map annotation (`Map[String, String?]`, `Map[String, Shape]`) is
      // honored instead of failing on the elements' widened join. A nullable-wrapper
      // expected (`Map[String, Integer?]`) also accepts an element that fits its
      // non-null boxed inner, matching the primitive `Int?` form (#255).
      def fitsExpected(expected: Type, actual: Term): Boolean = fitsExpectedSlot(expected, actual)
      val finalKeyType =
        if (keys.isEmpty) (if (expectedKey != null) expectedKey else bodyContext.rootClass)
        else if (expectedKey != null && keys.forall(k => fitsExpected(expectedKey, k))) expectedKey
        // No target type: a `null` key or value makes that type nullable, as in a list
        // literal, so `["a": 1, "b": null]` is a Map[String, Int?] (#3201).
        else if (sawNullKey && !keyType.isNullType && !keyType.isInstanceOf[NullableType]) NullableType.of(keyType)
        else keyType
      val finalValueType =
        if (values.isEmpty) (if (expectedValue != null) expectedValue else bodyContext.rootClass)
        else if (expectedValue != null && values.forall(v => fitsExpected(expectedValue, v))) expectedValue
        else if (sawNullValue && !valueType.isNullType && !valueType.isInstanceOf[NullableType]) NullableType.of(valueType)
        else valueType
      val finalKeys = if (finalKeyType eq expectedKey) keys.map(widenToSlot(_, expectedKey)) else keys
      val finalValues = if (finalValueType eq expectedValue) values.map(widenToSlot(_, expectedValue)) else values
      val mapType = AppliedClassType(bodyContext.load("java.util.Map"), scala.collection.immutable.List(finalKeyType, finalValueType))
      Some(new MapLiteral(finalKeys, finalValues, mapType))
    }
  }

  /**
   * A primitive element of a literal that adopted the expected element type `slot`:
   * widen it to the slot's own primitive first, so `[1, 2]` typed `List[Long?]`
   * holds Longs, as `val a: Long? = 1` does. Boxing the Int as it stands put an
   * Integer where a Long is read back (ClassCastException, #2698).
   */
  private def widenToSlot(element: Term, slot: Type): Term = {
    val from = element.`type`
    if (!from.isInstanceOf[BasicType] || from == BasicType.VOID || from == BasicType.BOOLEAN) element
    else {
      val slotType = slot match {
        case n: NullableType => n.innerType
        case other => other
      }
      val slotPrimitive = slotType match {
        case bt: BasicType => Some(bt)
        case other => Boxing.unboxedType(bodyContext.table, other)
      }
      slotPrimitive match {
        case Some(target) if target != BasicType.VOID && target != BasicType.BOOLEAN && target != from && TypeRules.isAssignable(target, from) =>
          new AsInstanceOf(element.location, element, target)
        case _ => element
      }
    }
  }

  private def normalizeListElementType(tp: Type): Type =
    tp match {
      // `void` is not boxable (there is no wrapper in Boxing's table), so boxing
      // it would crash the compiler (I0000). A collection element of type `void`
      // only arises from a malformed program (e.g. a list holding a void-typed
      // expression); leave it as-is so the type checker reports it normally.
      case BasicType.VOID => tp
      case basicType: BasicType => Boxing.boxedType(bodyContext.table, basicType)
      case other => other
    }

  private def isEmptyCollectionLiteral(e: AST.Expression): Boolean = e match {
    case l: AST.ListLiteral => l.elements.isEmpty
    case m: AST.MapLiteral => m.entries.isEmpty
    case _ => false
  }

  /** The type to expect for `element`: the annotation if any, else (for an empty
   *  collection literal) the type its already-typed siblings agreed on. */
  private def siblingExpected(expected: Type, siblings: Type, element: AST.Expression): Type =
    if (expected != null || siblings == null || !isEmptyCollectionLiteral(element)) expected
    else siblings

  private def mergeListElementType(left: Type, right: Type): Type =
    if (left == null || right == null) null
    else if (left.isBottomType) right
    else if (right.isBottomType) left
    else if (left eq right) left
    else if (left.isNullType) right
    else if (right.isNullType) left
    else if (TypeCheckingHelpers.joinsStrictly(bodyContext.table, left, right)) left
    else if (TypeCheckingHelpers.joinsStrictly(bodyContext.table, right, left)) right
    else {
      // Neither joins into the other: retry through a type variable's bound, as the
      // `if`/`else` join does, so `[x, 1]` with `T extends Number` is a
      // `List[Number]`, not a `List[Object]` (#2589 review).
      val leftBound = TypeCheckingHelpers.boundOf(left)
      val rightBound = if (leftBound == null) TypeCheckingHelpers.boundOf(right) else null
      if (leftBound != null) mergeListElementType(leftBound, right)
      else if (rightBound != null) mergeListElementType(left, rightBound)
      else if (!left.isBasicType && !right.isBasicType) bodyContext.rootClass
      else null
    }
}
