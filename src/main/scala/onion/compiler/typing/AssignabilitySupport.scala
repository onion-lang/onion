package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

private[compiler] final class AssignabilitySupport(
  bodyContext: TypingBodyContext
) {

  /**
   * Rebuilds an empty collection literal with the element type(s) of the
   * expected collection, so it target-types like `val xs: List[Int] = []`. The
   * literal type is interned, so when it already matches, the same term is
   * returned (terminating the retype in processAssignable).
   */
  private def retypeEmptyCollectionLiteral(expected: Type, actual: Term): Term = {
    val listRaw = bodyContext.load("java.util.List")
    val mapRaw = bodyContext.load("java.util.Map")
    actual match {
      case ll: ListLiteral if ll.elements.isEmpty =>
        expected match {
          case e: AppliedClassType if e.typeArguments.length == 1 && TypeRules.isSuperType(e.raw, listRaw) =>
            val nt = AppliedClassType(listRaw, e.typeArguments.toList)
            if (nt eq actual.`type`) actual else new ListLiteral(ll.elements, nt)
          case _ => actual
        }
      case ml: MapLiteral if ml.keys.isEmpty =>
        expected match {
          case e: AppliedClassType if e.typeArguments.length == 2 && TypeRules.isSuperType(e.raw, mapRaw) =>
            val nt = AppliedClassType(mapRaw, e.typeArguments.toList)
            if (nt eq actual.`type`) actual else new MapLiteral(ml.keys, ml.values, nt)
          case _ => actual
        }
      case _ => actual
    }
  }

  // Reads that return an element that is there, or throw: never null when the
  // receiver's type argument is non-null (#3071). Keyed by the class the
  // receiver must conform to; values are method name -> parameter count.
  private val nonNullElementReads: Seq[(String, Map[String, Int])] = Seq(
    "onion.Option" -> Map("get" -> 0, "getOrElse" -> 1, "orElseThrow" -> 0),
    "onion.Result" -> Map("get" -> 0, "getOrElse" -> 1, "getOrThrow" -> 0, "getError" -> 0),
    "java.util.List" -> Map("get" -> 1, "getFirst" -> 0, "getLast" -> 0),
    "java.util.Iterator" -> Map("next" -> 0),
    "java.util.Map$Entry" -> Map("getKey" -> 0, "getValue" -> 0)
  )

  private def isNonNullElementRead(call: Call): Boolean = {
    val name = call.method.name
    val arity = call.method.arguments.length
    nonNullElementReads.exists { case (className, methods) =>
      methods.get(name).contains(arity) &&
        bodyContext.table.load(className).exists(cls => TypeRules.isAssignable(cls, call.target.`type`))
    }
  }

  private val boxClasses: Set[String] = Set(
    "java.lang.Integer", "java.lang.Long", "java.lang.Double", "java.lang.Float",
    "java.lang.Short", "java.lang.Byte", "java.lang.Character", "java.lang.Boolean"
  )

  /** A primitive that was boxed to fill a reference slot (`Integer.valueOf(0)`): never null. */
  private def isBoxedPrimitive(term: Term): Boolean = term match {
    case c: CallStatic =>
      c.method.name == "valueOf" && c.parameters.length == 1 && c.parameters(0).isBasicType &&
        boxClasses.contains(c.method.affiliation.name)
    case _ => false
  }

  /**
   * The fold family (#3209): a static `(xs, initial, f)` whose result is the start value or
   * a value `f` returned. `getOrDefault`, `requireNonNullElse` and other generic statics are
   * left out on purpose: their result can also come from a container, so a primitive
   * argument says nothing about it.
   */
  private val foldFamily: Map[String, Set[String]] = Map(
    "onion.Colls" -> Set("fold", "reduce"),
    "onion.prelude.Extension$Iterable_T" -> Set("foldl")
  )

  /**
   * Aggregates of a collection (#3633): `xs.sum()` is `Stats::sum(xs, numeric)`, whose
   * result starts at the standard `Numeric` instance's zero and only grows by its `plus`
   * (null elements are skipped), so it is never null. `xs.max()`/`xs.min()` are
   * `Colls::max`/`min`: they throw on an empty list and return an element, so they are
   * non-null when Onion made the list with a non-null element type.
   */
  private def isNonNullAggregate(call: CallStatic): Boolean =
    (call.method.affiliation.name, call.method.name, call.parameters.length) match {
      case ("onion.Stats", "sum", 2) =>
        call.parameters(1).`type` match {
          case ct: ClassType => ct.name.startsWith("onion.typeclass.Numeric$$")
          case _ => false
        }
      case ("onion.Colls", "max" | "min", 1) =>
        val xs = call.parameters(0)
        onionMadeCollection(xs) && (xs.`type` match {
          case applied: AppliedClassType if applied.typeArguments.length == 1 =>
            applied.typeArguments(0) match {
              case _: NullableType => false
              case tv: TypeVariableType => !tv.acceptsNullable
              case _ => true
            }
          case _ => false
        })
      case _ => false
    }

  private def isFoldFamilyCall(call: CallStatic): Boolean =
    call.parameters.length == 3 &&
      foldFamily.get(call.method.affiliation.name).exists(_.contains(call.method.name))

  /**
   * Whether every value the lambda body returns is a boxed primitive (`acc + x`, `acc`,
   * `if c { acc } else { acc + x }`), so it can never be null. A body with any other
   * statement kind (a loop, a `try`, a `select`) is not inspected and answers false, which
   * keeps W0015.
   */
  private def returnsOnlyBoxedPrimitives(statement: ActionStatement): Boolean = statement match {
    case b: StatementBlock => b.statements.forall(returnsOnlyBoxedPrimitives)
    case i: IfStatement =>
      returnsOnlyBoxedPrimitives(i.thenStatement) &&
        (i.elseStatement == null || returnsOnlyBoxedPrimitives(i.elseStatement))
    case r: Return => r.term != null && (isBoxedPrimitive(r.term) || isPrimitiveBodyResultTerm(r.term))
    case _: ExpressionActionStatement => true
    case _ => false
  }

  /**
   * Instance methods whose result is exactly what their single lambda argument returned
   * (#3512): `lock.withLock { 42 }` gives back the lambda's value or throws. A lambda that
   * only returns boxed primitives makes the result non-null. A Java method that may also
   * return null of its own is left out.
   */
  private val bodyResultFamily: Map[String, Set[String]] = Map(
    "onion.Concurrent$Lock" -> Set("withLock"),
    // Static: `Timing::measure { .. }` and `Timing::measure("label") { .. }` (#3570).
    "onion.Timing" -> Set("measure")
  )

  /** The lambda is the call's last argument; any argument before it is not its result. */
  private def isPrimitiveBodyResultCall(method: Method, parameters: Array[Term]): Boolean =
    parameters.nonEmpty &&
      bodyResultFamily.get(method.affiliation.name).exists(_.contains(method.name)) &&
      (parameters.last match {
        case closure: NewClosure => returnsOnlyBoxedPrimitives(closure.block)
        case _ => false
      })

  /** A nested body-result call (`Timing::measure { Timing::measure { 3 } }`, #3587), cast or not. */
  private def isPrimitiveBodyResultTerm(term: Term): Boolean = term match {
    case cast: AsInstanceOf => isPrimitiveBodyResultTerm(cast.target)
    case call: Call => isPrimitiveBodyResultCall(call.method, call.parameters)
    case call: CallStatic => isPrimitiveBodyResultCall(call.method, call.parameters)
    case _ => false
  }

  private def containsTypeVariable(typeToCheck: Type): Boolean =
    TypeCheckingHelpers.containsTypeVariable(typeToCheck)

  /** See [[AssignabilitySupport.fitsWithoutConversion]]. */
  def fitsWithoutConversion(expected: Type, actual: Type): Boolean =
    AssignabilitySupport.fitsWithoutConversion(expected, actual, bodyContext.table)

  private def structurallyAssignable(expected: Type, actual: Type): Boolean =
    AssignabilitySupport.structurallyAssignable(expected, actual, bodyContext.table)

  /** For the rewriter's `bind` lambda of a `do[M]` bind: where to report, and the monad types it
    * returns (expected, actual), when both are `Function1[A, R]` applications. */
  private def doBindMismatch(node: AST.Node, expected: Type, actual: Type): Option[(AST.Node, Type, Type)] = {
    def result(t: Type): Option[Type] = t match {
      case a: TypedAST.AppliedClassType if a.raw.name == "onion.Function1" && a.typeArguments.length == 2 => Some(a.typeArguments(1))
      case _ => None
    }
    node match {
      case c: AST.ClosureExpression if c.isDoBind && c.body.elements.nonEmpty =>
        for (e <- result(expected); a <- result(actual)) yield (c.body.elements.last: AST.Node, e, a)
      case _ => None
    }
  }

  /** Whether a boxed `actual` can never be null, so unboxing it needs no W0015. */
  /**
   * Whether Onion made this collection, so a non-null type argument on it can be trusted
   * (RFC #3612): a list/map literal, a range, a `val` holding one, or the result of a
   * standard-library `onion.*` method. A Java call's result (`Arrays::asList(...)`,
   * `map.values()`) is platform: it may hold nulls. So is a user method's result or a
   * field: either may hand back a Java list, so neither is trusted.
   */
  def onionMadeCollection(term: Term): Boolean = term match {
    case null => false
    case cast: AsInstanceOf => onionMadeCollection(cast.target)
    case _: ListLiteral | _: MapLiteral => true
    case _ if isRange(term.`type`) => true
    case ref: RefLocal => ref.elementsNonNull
    case call: Call => isOnionMethod(call.method)
    case call: CallStatic => isOnionMethod(call.method)
    case _ => false
  }

  private def isRange(tp: Type): Boolean = tp match {
    case ct: ClassType => ct.name == "onion.Range"
    case _ => false
  }

  private def isOnionMethod(method: Method): Boolean =
    !method.isInstanceOf[MethodDefinition] && !method.affiliation.isInstanceOf[ClassDefinition] &&
      method.affiliation.name.startsWith("onion.")

  /** The receiver of an allowlisted element read (`xs[0]`, `xs.get(0)`), if `term` is one. */
  def elementReadReceiver(term: Term): Option[Term] = term match {
    case cast: AsInstanceOf => cast.target match {
      case call: Call if isNonNullElementRead(call) => Some(call.target)
      case _ => None
    }
    case _ => None
  }

  def knownNonNullBoxed(actual: Term): Boolean = {
    val isElvis = actual match {
      case b: BinaryTerm => b.kind == BinaryTerm.Kind.ELVIS
      case _ => false
    }
    // A direct call through a FunctionN value (`f(x)`, desugared to
    // `f.call(x)`) whose declared return type argument is a concrete,
    // non-nullable type (not `T?`) can never actually produce null:
    // every implementation autoboxes exactly that declared type on
    // return. Unlike a true Java generic method (Colls::fold, whose type
    // variable R is unified per call site and could be bound to
    // anything, including a genuinely nullable type), a FunctionN's
    // return type argument is fixed by the function's own Onion type, so
    // the compiler already knows the result can't be null here.
    val isNonNullFunctionCall = actual match {
      case cast: AsInstanceOf =>
        cast.target match {
          case call: Call if call.method.name == "call" =>
            call.target.`type` match {
              case applied: AppliedClassType if applied.raw.name.startsWith("onion.Function") =>
                !applied.typeArguments.last.isNullable
              case _ => false
            }
          case _ => false
        }
      case _ => false
    }
    // A read that cannot return null when the receiver's type argument is a
    // non-nullable type the program wrote (`E` of `List[Int]`, `T` of
    // `Option[Int]`): it returns an element that is there, or throws
    // (#3071). This is an allowlist on purpose: a Java call that returns
    // null to mean "nothing here" (`Deque.poll`, `TreeSet.floor`,
    // `Map.get`, `Dictionary.get`, `AtomicReference.get`) keeps W0015,
    // since its type variable is a platform type (null-safety.md).
    val isNonNullTypeArgumentCall = actual match {
      case cast: AsInstanceOf =>
        cast.target match {
          case call: Call =>
            call.method.returnType match {
              case tv: TypeVariableType
                  if !call.method.typeParameters.exists(_.name == tv.name) &&
                    isNonNullElementRead(call) =>
                val subst = TypeSubstitution.hierarchySubstitution(call.target.`type`, call.method.affiliation)
                subst.get(tv.name) match {
                  case Some(_: NullableType) | None => false
                  case Some(arg: TypeVariableType) => !arg.acceptsNullable
                  case Some(_) => true
                }
              case _ => false
            }
          case _ => false
        }
      case _ => false
    }
    // A fold (`xs.fold(0) { acc, x -> acc + x }` is `Colls::fold(xs, 0, f)`) whose
    // start value is a primitive and whose lambda only ever returns a primitive:
    // the running value is never null, so the unboxing warns about nothing the
    // reader can act on (#3209). A lambda returning a platform value (`m.get(k)`)
    // or a function value that is not a lambda keeps W0015.
    val isPrimitiveFold = actual match {
      case cast: AsInstanceOf =>
        cast.target match {
          case call: CallStatic if isNonNullAggregate(call) => true
          case call: CallStatic if isFoldFamilyCall(call) =>
            isBoxedPrimitive(call.parameters(1)) && (call.parameters(2) match {
              case closure: NewClosure => returnsOnlyBoxedPrimitives(closure.block)
              case _ => false
            })
          case _ => false
        }
      case _ => false
    }
    val isPrimitiveBodyResult = actual match {
      case cast: AsInstanceOf =>
        cast.target match {
          case call: Call => isPrimitiveBodyResultCall(call.method, call.parameters)
          case call: CallStatic => isPrimitiveBodyResultCall(call.method, call.parameters)
          case _ => false
        }
      case _ => false
    }
    // An immutable local initialized from such a value, or a foreach element of a
    // `List[Int]` (#3610), possibly read through a smart cast.
    val isNonNullLocal = actual match {
      case ref: RefLocal => ref.knownNonNull
      case cast: AsInstanceOf => cast.target match {
        case ref: RefLocal => ref.knownNonNull
        case _ => false
      }
      case _ => false
    }
    isNonNullLocal || isElvis || isNonNullFunctionCall || isNonNullTypeArgumentCall || isPrimitiveFold ||
      isPrimitiveBodyResult || isBoxedPrimitive(actual) || isNonNullJoin(actual)
  }
  // An `if` or `select` expression's value is a temporary that every branch
  // assigns (#3515): `if b { f(n) } else { n }` and
  // `select n { case 1: f(n) else: n }` are non-null when each assigned value
  // is. A branch with statements before its value (`{ val q = 1; f(n) }`)
  // is judged by that last value.
  private def isNonNullJoin(actual: Term): Boolean = actual match {
    case begin: Begin if begin.terms.nonEmpty =>
      (begin.terms.toSeq: @unchecked) match {
        case Seq(st: StatementTerm, ref: ResultRefLocal) => assignsOnlyNonNull(st.statement, ref)
        case _ :+ (_: ResultRefLocal) => false
        case _ :+ last => knownNonNullBoxed(last)
      }
    case _ => false
  }
  // Every assignment to the join's temporary stores a known non-null value.
  // A statement kind not listed here counts as unknown, so the warning stays.
  private def assignsOnlyNonNull(statement: ActionStatement, ref: ResultRefLocal): Boolean = statement match {
    case null => true
    case b: StatementBlock => b.statements.forall(assignsOnlyNonNull(_, ref))
    case ifs: IfStatement =>
      assignsOnlyNonNull(ifs.thenStatement, ref) && assignsOnlyNonNull(ifs.elseStatement, ref)
    case _: VerifierResultInit => true
    case e: ExpressionActionStatement =>
      e.term match {
        case set: SetLocal if set.index == ref.index && set.frame == ref.frame => knownNonNullBoxed(set.value)
        case _ => true
      }
    case _: NOP | _: Throw | _: Return | _: Break | _: Continue => true
    case _ => false
  }

  def processAssignable(node: AST.Node, expected: Type, actual: Term, suppressNullWarning: Boolean = false): Term = {
    if (actual == null) return null
    // Target-type an empty collection literal ([] / [:]) to the expected
    // collection type, then proceed normally (so `foo([])` binds [] to the
    // parameter's element type instead of the default Object).
    val retyped = retypeEmptyCollectionLiteral(expected, actual)
    if (retyped ne actual) return processAssignable(node, expected, retyped, suppressNullWarning)
    if (actual.`type`.isBottomType) {
      // A StatementTerm transfers control (return/throw/break/continue) on every
      // path and leaves nothing on the operand stack; unboxing it would generate
      // dead code whose checkcast pops an empty stack (issue #returnInSelect).
      // Return the term unchanged so emitReturn can recognise it and skip the
      // redundant gen.returnValue().
      if (actual.isInstanceOf[StatementTerm]) return actual
      // A bottom-typed value never actually materializes (the expression throws
      // or otherwise never completes), but the bytecode path still has to
      // verify. When it came from an erased generic call -- `f.await()` on a
      // `Future[Nothing]` -- the JVM sees a reference on the stack, so storing
      // it into a primitive slot needs the same unboxing any reference would
      // (issue #314). Without this, codegen produced a frame the verifier
      // rejected.
      expected match {
        case bt: BasicType if bt != BasicType.VOID && !actual.isBasicType =>
          val boxedType = Boxing.boxedType(bodyContext.table, bt)
          return Boxing.unboxing(bodyContext.table, new AsInstanceOf(node.location, actual, boxedType), bt)
        case _ => return actual
      }
    }
    if (expected == actual.`type`) return actual

    // Constant narrowing: an integer literal (or its negation) that fits the
    // target range target-types to Byte/Short/Char (like Java's `byte b = 100`).
    expected match {
      case bt: BasicType if ConstantNarrowing.constantIntOf(actual).exists(v => ConstantNarrowing.fits(bt, v)) =>
        return new AsInstanceOf(node.location, actual, bt)
      case _ =>
    }

    if (!expected.isBasicType && actual.`type`.isBasicType) {
      val basicType = actual.`type`.asInstanceOf[BasicType]
      if (basicType == BasicType.VOID) {
        bodyContext.report(IS_NOT_BOXABLE_TYPE, node, basicType)
        return null
      }
      // `Long? <- 5`: widen to the slot's own primitive, then box, as the
      // non-nullable `Long <- 5` does (#2684). The rule lives in `boxForSlot`;
      // a widened box is already the slot's own type.
      val boxed = Boxing.boxForSlot(bodyContext.table, actual, expected)
      if (boxed.`type` != Boxing.boxedType(bodyContext.table, basicType))
        return new AsInstanceOf(node.location, boxed, expected)
      // A boxed `Integer` fits a `T` slot only by the rule a reference does (#2328):
      // read by erasure, `T` is `Object`, so `def zero(): T = 0` or a default
      // `n: T = 3` compiled and threw in a caller using `T = String` (#2534, #2652).
      // An applied target (`Comparable[String]`) is matched against the box's own view of
      // it, not by erasure: `val y: Comparable[String] = 5` is rejected (#2594).
      // A nullable target (`Comparable[String]?`) is the same check on its inner type (#2649).
      val appliedTargetFits = (expected match {
        case n: NullableType => n.innerType
        case other => other
      }) match {
        case applied: AppliedClassType =>
          TypeRelations.boxSupertypeAccepts(bodyContext.table, applied, boxed.`type`.asInstanceOf[ClassType])
        case _ => true
      }
      val fits =
        if (containsTypeVariable(expected)) structurallyAssignable(expected, boxed.`type`)
        else appliedTargetFits && TypeRules.isAssignable(expected, boxed.`type`)
      if (fits) {
        return if (expected == boxed.`type`) boxed else new AsInstanceOf(node.location, boxed, expected)
      }
    }

    if (actual.`type`.isNullType && !expected.isBasicType && !expected.isNullable && !expected.isNullType &&
        !TypeRelations.isBareNullableTypeVariable(expected)) {
      // The null literal flowing into a non-nullable type is almost always a
      // bug waiting for an NPE; values coming from Java stay unchecked
      // (Kotlin's platform-type dilemma — see issue #132). suppressNullWarning
      // is set by a call-argument path whose callee is Java-declared (#2116):
      // the parameter's own nullness is unknown, and it is not a signature the
      // caller can edit. setSourceFile here (not only from TypingDiagnostics)
      // because this can be the very first warning of the unit, before anything
      // else has set it (#2238).
      if (!suppressNullWarning) {
        bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
        bodyContext.warningReporter.nullToNonNullable(node.location, expected.displayName)
      }
    }

    if (expected.isBasicType && actual.`type`.isNullType) {
      // null can never be assigned to a primitive; unboxing it would crash
      bodyContext.report(INCOMPATIBLE_TYPE, node, expected, actual.`type`)
      return null
    }

    if (expected.isBasicType && !actual.`type`.isBasicType) {
      val targetBasicType = expected.asInstanceOf[BasicType]
      if (targetBasicType == BasicType.VOID) {
        bodyContext.report(INCOMPATIBLE_TYPE, node, expected, actual.`type`)
        return null
      }
      val boxedType = Boxing.boxedType(bodyContext.table, targetBasicType)
      if (TypeRules.isAssignable(boxedType, actual.`type`)) {
        // The source is a boxed reference (typically a Java-interop platform
        // value, e.g. Json::getInt's Integer) with no Onion-tracked
        // nullability; unboxing it to a non-null primitive crashes with a raw
        // NPE if the value is actually null (#318). Mirrors the W0012
        // null-to-non-nullable trade-off above: warn rather than block.
        // An elvis already handled null: with a non-null fallback its (boxed)
        // result can never be null, so there is nothing to warn about.
        if (!knownNonNullBoxed(actual)) {
          // Same reason as the nullToNonNullable call above (#2238): this can
          // be the first warning of the unit.
          bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
          bodyContext.warningReporter.platformUnboxing(node.location, actual.`type`.displayName, targetBasicType.displayName)
        }
        return Boxing.unboxing(bodyContext.table, actual, targetBasicType)
      }
    }

    val isCompatible = fitsWithoutConversion(expected, actual.`type`)

    if (!isCompatible) {
      actual.`type` match {
        // A nullable value (`g: Foo?`, never null-checked) that failed the
        // compatibility check above precisely because it's nullable -- the
        // check already accepts it wherever the language means to (widening
        // to `Object`, a bare/platform type parameter's upper bound, ...) --
        // gets the null-safety diagnostic (E0070) that every other
        // dereference-like use of a nullable value already reports, instead
        // of the generic INCOMPATIBLE_TYPE (E0000) below, which hides that
        // the only problem is a missing null check. Covers a `val`/`var`
        // declaration's initializer, a `return` value, a plain reassignment,
        // and a field initializer, all of which share this helper -- mirrors
        // the sibling receiver-nullability checks (MethodTargetTypingSupport.
        // normalizeMethodCallTarget, MemberSelectionResolutionSupport.
        // normalizeMemberSelectionTarget), which already special-case
        // NullableType up front for their own (dereference-target) cases.
        // A bare `T` slot takes null, so null is not why an `Object?` failed
        // there; say that it is not a `T` (#2328 review). Otherwise only when
        // the value without its `?` would fit; else the mismatch is elsewhere
        // (a type argument, say) and `!!`/`?:` do not help.
        // A nullable target takes null too, so null is not why it failed either
        // (`Int?` into `Long?` is a box mismatch, #2730): E0000, not a `!!` hint.
        case nullable: NullableType
            if !(expected match {
                  case tv: TypeVariableType => tv.acceptsNullable
                  case _: NullableType => true
                  case _ => false
                }) &&
               (if (containsTypeVariable(expected)) structurallyAssignable(expected, nullable.innerType)
                else TypeRelations.isAssignableWithBoxing(expected, nullable.innerType, bodyContext.table)) =>
          bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName, "assignment")
        // `a <- p(); b <- q(a); yield ..` with two error types: the bind lambda for `a` returns what
        // the rest of the block builds. Name the monad values, at the clause that built the odd
        // one, not the `Function1` the desugaring made up (#2670).
        case _ if doBindMismatch(node, expected, actual.`type`).isDefined =>
          val (at, want, got) = doBindMismatch(node, expected, actual.`type`).get
          // `.mapError` only helps when both sides are `Result`s that differ in the error type
          // (#3212); a `do[Option]` or a mixed-monad bind gets the plain message.
          def isResult(t: Type): Boolean = t match {
            case a: TypedAST.AppliedClassType => a.raw.name == "onion.Result"
            case _ => false
          }
          if (isResult(want) && isResult(got)) bodyContext.report(INCOMPATIBLE_TYPE, at, want, got, SemanticErrorReporter.DoBindErrorTypeHint)
          else bodyContext.report(INCOMPATIBLE_TYPE, at, want, got)
        case _ if expected == BasicType.BYTE && ConstantNarrowing.isHexEndingInB(actual) =>
          bodyContext.report(INCOMPATIBLE_TYPE, node, expected, actual.`type`, SemanticErrorReporter.HexDigitBHint)
        case _ =>
          bodyContext.report(INCOMPATIBLE_TYPE, node, expected, actual.`type`)
      }
      return null
    }
    new AsInstanceOf(node.location, actual, expected)
  }
}

private[compiler] object AssignabilitySupport {
  private def containsTypeVariable(typeToCheck: Type): Boolean =
    TypeCheckingHelpers.containsTypeVariable(typeToCheck)

  /**
   * Whether a value of type `actual` may fill a slot of type `expected` with no
   * conversion: the rule `processAssignable` applies, as a plain test. A type
   * variable is checked by identity, not by erasure, so a `U` is not a `T` (#2332).
   * Collection literals use it to decide whether to adopt the expected element type.
   */
  def fitsWithoutConversion(expected: Type, actual: Type, table: ClassTable): Boolean = {
    val inOnion = Assignability.inOnion
    if (inOnion != null) inOnion.fitsWithoutConversion(expected, actual, table) else standInFitsWithoutConversion(expected, actual, table)
  }

  private def standInFitsWithoutConversion(expected: Type, actual: Type, table: ClassTable): Boolean =
    if (containsTypeVariable(expected)) structurallyAssignable(expected, actual, table)
    else TypeRelations.isAssignableWithBoxing(expected, actual, table)

  /**
   * Whether `arg` may fill a parameter slot whose (substituted) type is `slot`, for a
   * slot that mentions a class type variable. Overload matching reads such a variable
   * through its bound, which accepts a `List[Number]` for `List[T]` with
   * `T extends Number`; this applies the assignment rule instead, so the argument must
   * carry that very variable. A slot with no type variable, a primitive, `null` and an
   * empty collection literal are converted or adopted later, so they always pass here.
   * Method calls (#2676) and every constructor path (#2677) share this one check.
   */
  def typeVariableSlotFits(slot: Type, arg: Term, table: ClassTable): Boolean = {
    val inOnion = Assignability.inOnion
    if (inOnion != null) inOnion.typeVariableSlotFits(slot, arg, table) else standInTypeVariableSlotFits(slot, arg, table)
  }

  private def standInTypeVariableSlotFits(slot: Type, arg: Term, table: ClassTable): Boolean = {
    val actual = if (arg == null) null else arg.`type`
    !containsTypeVariable(slot) ||
      actual == null || actual.isBasicType || actual.isNullType || actual.isBottomType ||
      TypeRules.emptyCollectionLiteralAccepts(slot, arg) ||
      standInFitsWithoutConversion(slot, actual, table)
  }

  /**
   * Whether a lambda typed to `term` may fill `slot`, a class type variable's slot such as
   * `() -> T`: the assignment rule of `typeVariableSlotFits`, so `() -> 5` is not a `() -> T`
   * (#3018). A lambda whose result is free also fits, since that result takes the slot's type:
   * one that never returns (`() -> throw ...`, `Function0[Nothing]`), and one whose only value
   * is `null` (`() -> { log(); null }`, widened to `Function0[Object]`), as `() -> null` into
   * `() -> T?` always did (#3003).
   */
  def lambdaSlotFits(slot: Type, term: Term, table: ClassTable): Boolean =
    typeVariableSlotFits(slot, term, table) || lambdaResultIsFree(term)

  def lambdaResultIsFree(term: Term): Boolean = {
    val inOnion = Assignability.inOnion
    if (inOnion != null) inOnion.lambdaResultIsFree(term) else standInLambdaResultIsFree(term)
  }

  private def standInLambdaResultIsFree(term: Term): Boolean = term match {
    case c: NewClosure =>
      c.producesOnlyNull || (c.`type` match {
        case applied: AppliedClassType => applied.typeArguments.lastOption.exists(_.isBottomType)
        case _ => false
      })
    case b: Begin if b.terms.nonEmpty => standInLambdaResultIsFree(b.terms.last)
    case _ => false
  }

  // `nested` is true inside a type-argument comparison, where type arguments are
  // invariant and a variable must not widen to its bound.
  def structurallyAssignable(expected: Type, actual: Type, table: ClassTable, nested: Boolean = false): Boolean = {
    val inOnion = Assignability.inOnion
    if (inOnion != null) inOnion.structurallyAssignable(expected, actual, table, nested) else standInStructurallyAssignable(expected, actual, table, nested)
  }

  private def standInStructurallyAssignable(expected: Type, actual: Type, table: ClassTable, nested: Boolean = false): Boolean = (expected, actual) match {
    case (_, nt) if nt.isNullType =>
      // The null literal is assignable to any reference (non-basic) target,
      // including a generic type parameterized by a type variable (Node[T]).
      // The nullability concern is already handled by the W0012
      // nullToNonNullable warning emitted above, so this must not become a
      // hard INCOMPATIBLE_TYPE error — matching the non-type-variable path
      // (TypeRelations.isAssignableWithBoxing) which accepts null here (#283).
      !expected.isBasicType
    case (tv: TypedAST.TypeVariableType, _) =>
      // Pass `tv` itself, not its erased `upperBound`: when `actual` is
      // itself a type variable (e.g. `T` in `[B, T extends B]`), only
      // `isSuperType`'s own identity-aware chain walk can tell "T's
      // bound chain passes through `tv`" apart from "both happen to
      // erase to the same root class" (#2259's unsoundness) -- erasing
      // `tv` here first would throw away exactly the identity it needs.
      TypeRules.isSuperType(tv, actual) && TypeCheckingHelpers.fitsTypeVariable(tv, actual)
    case (en: NullableType, _) if en.innerType.isInstanceOf[TypedAST.TypeVariableType] =>
      // A `T?` slot takes what a `T` slot takes, plus null (handled above)
      // and an `S?` whose `S` fits `T`. Falling through to the erased check
      // let a `U`, a `String` or an `Object` into it (#2332).
      val inner = actual match {
        case an: NullableType => an.innerType
        case other => other
      }
      standInStructurallyAssignable(en.innerType, inner, table, nested)
    case (ae: TypedAST.AppliedClassType, aa: TypedAST.AppliedClassType) =>
      def argsMatch(view: TypedAST.AppliedClassType): Boolean =
        ae.typeArguments.length == view.typeArguments.length &&
          ae.typeArguments.zip(view.typeArguments).forall { case (e, a) =>
            // Type arguments are invariant: List[T] is not a List[B] even
            // when T extends B (a mutable List[B] view could then store
            // something that only fits B, corrupting the underlying
            // List[T]). Checking only one direction let a type-variable
            // argument through covariantly via isSuperType's chain walk
            // above (#2259 review repro: returning a `List[T]` field as
            // `List[B]` compiled, then a `List[B].add` of a non-T value
            // threw a ClassCastException on the real `List[T]`).
            // Scoped to a plain type variable on either side -- a
            // wildcard (`Function1[T, ?]`) already has its own,
            // deliberately one-directional covariant/contravariant
            // rules (handled elsewhere), and requiring both directions
            // for it rejected ordinary covariant wildcard uses that
            // never involved a chained bound at all.
            val involvesTypeVariable =
              !e.isInstanceOf[TypedAST.WildcardType] &&
                (e.isInstanceOf[TypedAST.TypeVariableType] || a.isInstanceOf[TypedAST.TypeVariableType])
            e match {
              // `Collection[? extends T]` (the JDK's `addAll`) takes a
              // `List[T]`: the wildcard's own bound decides, one way
              // (#2341). `? super L` is the mirror image.
              case w: TypedAST.WildcardType if !a.isInstanceOf[TypedAST.WildcardType] =>
                // A bound that is itself a type variable is abstract: only
                // that variable (or one whose bound chain reaches it)
                // fits. A concrete type, `Object` or an unrelated `U`
                // must not pass just because it erases to the same
                // class, or `xs.addAll(o)` with `o: List[Object]`
                // would pollute a `List[T]`.
                // `? super L` with a variable on either side (`T`, `T?`): the one
                // rule overload resolution also uses (#2367, #2399).
                def variableLike(t: Type): Boolean = t match {
                  case _: TypedAST.TypeVariableType => true
                  case n: NullableType => n.innerType.isInstanceOf[TypedAST.TypeVariableType]
                  case _ => false
                }
                w.lowerBound match {
                  case Some(lb) if variableLike(lb) || variableLike(a) => TypeRules.superWildcardAccepts(a, lb)
                  case Some(lb) => standInStructurallyAssignable(a, lb, table)
                  case None =>
                    w.upperBound match {
                      case tv: TypedAST.TypeVariableType => TypeRules.isSuperTypeByIdentity(tv, a)
                      case ub => standInStructurallyAssignable(ub, a, table)
                    }
                }
              case _ if involvesTypeVariable => standInStructurallyAssignable(e, a, table, nested = true) && standInStructurallyAssignable(a, e, table, nested = true)
              case _ => standInStructurallyAssignable(e, a, table, nested = true)
            }
          }
      if (TypeRelations.sameClass(ae.raw, aa.raw)) argsMatch(aa)
      else
        // Different raw classes: find aa's applied view of ae.raw in its
        // hierarchy (ArrayList[T] exposes List[T]) and compare the type
        // arguments structurally, so a generic subtype is assignable to its
        // generic supertype when the arguments match (#269). Without this, a
        // type-variable-parameterized subtype (matched via this path because
        // the expected type contains a type variable) was rejected even though
        // the concrete-argument form is accepted by the normal hierarchy check.
        table.appliedViewsOf(aa)(AppliedTypeViews.collectAppliedViewsFrom(aa))
          .collectFirst { case (raw, view) if TypeRelations.sameClass(raw, ae.raw) && argsMatch(view) => true }
          .getOrElse(false)
    case (ae: TypedAST.AppliedClassType, tv: TypedAST.TypeVariableType)
        if !nested && TypeRelations.typeVariableFitsAppliedBound(ae, tv, table) =>
      // `T extends Comparable[T]` is a `Comparable[T]`: the same relation a
      // call argument uses (#2338).
      true
    case (ae: TypedAST.AppliedClassType, _) if containsTypeVariable(ae) =>
      actual match {
        case classType: TypedAST.ClassType => TypeRelations.sameClass(ae.raw, classType)
        case _ => false
      }
    case _ =>
      // Boxing-aware terminal comparison: erased generic slots hold boxed
      // types, so a closure whose result is a primitive `int` still fills a
      // `Function1[T, Integer]`'s return position (issue #319). Plain
      // isAssignable is not boxing-aware and false-negatives on Integer vs int,
      // yielding the self-contradictory "Function1[T,Int] expected, ... used"
      // when `map` is applied to a raw List. isAssignableWithBoxing keeps the
      // same acceptance for reference types while adding primitive<->boxed.
      TypeRelations.isAssignableWithBoxing(expected, actual, table)
  }

}
