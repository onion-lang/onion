package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.collection.mutable.Buffer
import scala.util.boundary, boundary.break

import TypeNarrowingAnalysis.NarrowingInfo

/**
 * Types control-flow expressions: blocks, if, loops and jump expressions.
 * `select` and `try`/`synchronized` are handled by [[SelectExpressionTyping]]
 * and [[TryExpressionTyping]]; shared branch-building helpers live here.
 *
 * Blocks, `if` and the branch helpers are typed by Onion code (`OnionControlExpressions.on`,
 * see [[ControlExpressions]]); the bodies here are its stand-in, `-Donion.control=scala`.
 */
final class ControlExpressionTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val selectTyping = new SelectExpressionTyping(typing, bodyContext, body, this)
  private val tryTyping = new TryExpressionTyping(typing, bodyContext, body, this)

  private val inOnion: ControlExpressions = ControlExpressions.create(new ControlHost(typing, bodyContext, body))
  private def onion: ControlExpressions = if (inOnion == null || StandIns.forced) null else inOnion

  /**
   * Extracts type narrowing information from a condition expression.
   * Delegates to TypeNarrowingAnalysis with the type resolver.
   */
  private[typing] def extractNarrowing(condition: AST.Expression, context: LocalContext): NarrowingInfo =
    TypeNarrowingAnalysis.extractNarrowing(condition, context, typing.mapFrom, fieldNullNarrow, topLevelVarNullNarrow)

  /** The non-null type of an immutable (`val`) nullable field of the current
    * class, for smart-casting an implicitly-accessed field after a null check.
    * Only final fields are eligible — they cannot change between check and use. */
  private def fieldNullNarrow(name: String): Option[TypedAST.Type] = {
    val field = bodyContext.definition.findField(name)
    if (field != null && Modifier.isFinal(field.modifier)) {
      field.`type` match {
        case n: TypedAST.NullableType => Some(n.innerType)
        case _ => None
      }
    } else None
  }

  /** The non-null type of a top-level script `var` that no `def`, class or lambda assigns, so a
    * null check on it can be flow-narrowed (RFC #2031 option 2). The caller still requires that
    * the guarded region does not reassign it. */
  private def topLevelVarNullNarrow(name: String): Option[TypedAST.Type] =
    bodyContext.topLevelClass.flatMap { tc =>
      val field = tc.field(name)
      if (field == null || Modifier.isFinal(field.modifier) || (field.modifier & AST.M_STATIC) == 0
          || bodyContext.deferredAssignedNames.contains(name)) None
      else field.`type` match {
        case n: TypedAST.NullableType => Some(n.innerType)
        case _ => None
      }
    }

  def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type = null): Option[Term] =
    if (onion != null) Option(onion.typeBlockExpression(node, context, expected)) else standInTypeBlockExpression(node, context, expected)

  private def standInTypeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type): Option[Term] =
    context.openScope {
      if (node.elements.isEmpty) {
        Some(statementTerm(new NOP(node.location), BasicType.VOID, node.location))
      } else {
        val terms = Buffer[Term]()
        var failed = false
        val lastIndex = node.elements.length - 1
        for (i <- node.elements.indices) {
          val element = node.elements(i)
          if (i < lastIndex) {
            val stmt = FlowNarrowingGuard.typeElement(element, context, AssignedVariableScanner.scan(_))(translate(element, context))
            terms += statementTerm(stmt, BasicType.VOID, element.location)
          } else FlowNarrowingGuard.typeElement(element, context, AssignedVariableScanner.scan(_)) {
            element match {
              case _: AST.LocalVariableDeclaration | _: AST.DestructuringDeclaration =>
                val stmt = translate(element, context)
                terms += statementTerm(stmt, BasicType.VOID, element.location)
              case expr: AST.Expression =>
                // Thread the block's expected type to its final (value) expression
                // only. This lets a generic call there (e.g. `Result::ok(x)` as a
                // closure body against `Result[Int, String]`) pin its type
                // arguments from the expected type instead of defaulting to Object.
                typed(expr, context, expected) match {
                  case Some(term) => terms += term
                  case None => failed = true
                }
            }
          }
        }
        if (failed) None else Some(sequenceTerms(node.location, terms.toSeq))
      }
    }

  def typeIfExpression(node: AST.IfExpression, context: LocalContext, expected: Type = null): Option[Term] =
    if (onion != null) Option(onion.typeIfExpression(node, context, expected)) else standInTypeIfExpression(node, context, expected)

  private def standInTypeIfExpression(node: AST.IfExpression, context: LocalContext, expected: Type): Option[Term] = boundary {
    context.openScope {
      val conditionRaw = typed(node.condition, context).getOrElse(break(None))
      val condition = ensureBoolean(node.condition, conditionRaw)
      if (condition == null) break(None)

      val narrowing = extractNarrowing(node.condition, context)
      val savedNarrowings = context.saveNarrowings()

      // Flow-sensitive narrowing for a reassignable `var` (issues #288/#289):
      // safe at the start of a branch when the condition does not reassign the
      // var. Inside the branch it lasts until the var is reassigned
      // (FlowNarrowingGuard, applied per block element).
      val condReassigned = AssignedVariableScanner.scan(node.condition)
      def safeMutableNarrowings(m: Map[String, Type], branch: AST.BlockExpression): Map[String, Type] =
        if (m.isEmpty) Map.empty
        else m.filter { case (name, _) => !condReassigned.contains(name) }

      narrowing.positive.foreach { case (name, narrowedType) =>
        context.addNarrowing(name, narrowedType)
      }
      safeMutableNarrowings(narrowing.mutablePositive, node.thenBlock).foreach { case (name, narrowedType) =>
        context.addFlowNarrowing(name, narrowedType)
      }
      val thenTerm0 = typeBlockExpression(node.thenBlock, context, expected).getOrElse {
        context.restoreNarrowings(savedNarrowings)
        break(None)
      }
      context.restoreNarrowings(savedNarrowings)

      if (node.elseBlock == null) {
        val thenStmt = termToStatement(node.thenBlock, thenTerm0)
        Some(statementTerm(new IfStatement(condition, thenStmt, null), BasicType.VOID, node.location))
      } else {
        narrowing.negative.foreach { case (name, narrowedType) =>
          context.addNarrowing(name, narrowedType)
        }
        safeMutableNarrowings(narrowing.mutableNegative, node.elseBlock).foreach { case (name, narrowedType) =>
          context.addFlowNarrowing(name, narrowedType)
        }
        var elseTerm = typeBlockExpression(node.elseBlock, context, expected).getOrElse {
          context.restoreNarrowings(savedNarrowings)
          break(None)
        }
        context.restoreNarrowings(savedNarrowings)

        // With no target, an empty `Option::none()`, `[]` or `[:]` branch takes the other
        // branch's type, so the join stays `Option[Int]` rather than `Option[?]` (#3255).
        var thenTerm = thenTerm0
        if (expected == null) {
          pinUnpinnedBranch(node.elseBlock, elseTerm, thenTerm.`type`, context).foreach(elseTerm = _)
          pinUnpinnedBranch(node.thenBlock, thenTerm, elseTerm.`type`, context).foreach(thenTerm = _)
        }

        var resultType = leastUpperBound(node, thenTerm.`type`, elseTerm.`type`)
        if (resultType == null) break(None)

        // Target-type the branches: if their join is wider than the expected type
        // (e.g. distinct subtypes join to Object) but each branch fits the expected
        // type, adopt it, so `val e: Event = if b { new Click() } else { new Key() }`
        // produces an Event rather than an unassignable Object.
        if (expected != null && !expected.isBottomType && expected != BasicType.VOID
            && !TypeRules.isAssignable(expected, resultType)
            && TypeRules.isAssignable(expected, thenTerm.`type`)
            && TypeRules.isAssignable(expected, elseTerm.`type`)) {
          resultType = expected
        }

        resultType = checkErasedJoinAgainst(expected, resultType, Seq(thenTerm.`type`, elseTerm.`type`))

        if (resultType.isBottomType || resultType == BasicType.VOID) {
          val thenStmt = termToStatement(node.thenBlock, thenTerm)
          val elseStmt = termToStatement(node.elseBlock, elseTerm)
          Some(statementTerm(new IfStatement(condition, thenStmt, elseStmt), resultType, node.location))
        } else {
          val resultVar = new ClosureLocalBinding(0, context.add(context.newName, resultType, isMutable = true), resultType, isMutable = true)
          val thenStmt = assignBranch(node.thenBlock, thenTerm, resultVar, resultType)
          val elseStmt = assignBranch(node.elseBlock, elseTerm, resultVar, resultType)
          Some(new Begin(node.location, Array[Term](statementTerm(new IfStatement(condition, thenStmt, elseStmt), BasicType.VOID, node.location), new ResultRefLocal(resultVar))))
        }
      }
    }
  }

  def typeSelectExpression(node: AST.SelectExpression, context: LocalContext, asStatement: Boolean = false, expected: Type = null): Option[Term] =
    selectTyping.typeSelectExpression(node, context, asStatement, expected)

  def typeTryExpression(node: AST.TryExpression, context: LocalContext, expected: Type = null): Option[Term] =
    tryTyping.typeTryExpression(node, context, expected)

  def typeSynchronizedExpression(node: AST.SynchronizedExpression, context: LocalContext): Option[Term] =
    tryTyping.typeSynchronizedExpression(node, context)

  def typeWhileExpression(node: AST.WhileExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BasicType.VOID, node.location))

  def typeLoopStatement(node: AST.Expression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BasicType.VOID, node.location))

  def typeForExpression(node: AST.ForExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BasicType.VOID, node.location))

  def typeForeachExpression(node: AST.ForeachExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BasicType.VOID, node.location))

  def typeReturnExpression(node: AST.ReturnExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BottomType.BOTTOM, node.location))

  def typeThrowExpression(node: AST.ThrowExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BottomType.BOTTOM, node.location))

  def typeBreakExpression(node: AST.BreakExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BottomType.BOTTOM, node.location))

  def typeContinueExpression(node: AST.ContinueExpression, context: LocalContext): Option[Term] =
    Some(statementTerm(translate(node, context), BottomType.BOTTOM, node.location))

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def translate(node: AST.BlockElement, context: LocalContext): ActionStatement =
    body.translate(node, context)

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  /** Ensures the term is boolean, unboxing if needed. Returns the term (possibly unboxed). */
  private[typing] def ensureBoolean(node: AST.Node, term: Term): Term =
    if (onion != null) onion.ensureBoolean(node, term) else standInEnsureBoolean(node, term)

  private def standInEnsureBoolean(node: AST.Node, term: Term): Term =
    TypeCheckingHelpers.ensureBoolean(bodyContext.table, node, term,
      (n, actual) => reportNonBooleanCondition(n, actual))

  /**
   * A nullable condition (e.g. `if b { }` where `b: Boolean?`) unboxes it
   * exactly like a nullable operand in a unary/binary operator does, so it
   * gets the same null-safety diagnostic (E0070) those already report,
   * instead of the generic "type Boolean is expected" (E0000) a genuinely
   * incompatible, non-nullable type gets.
   */
  private def reportNonBooleanCondition(node: AST.Node, actual: Type): Unit = actual match {
    case nullable: NullableType =>
      bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName, "condition")
    case _ =>
      bodyContext.report(INCOMPATIBLE_TYPE, node, BasicType.BOOLEAN, actual)
  }

  private[typing] def termToStatement(node: AST.Node, term: Term): ActionStatement =
    if (onion != null) onion.termToStatement(node, term) else standInTermToStatement(node, term)

  private def standInTermToStatement(node: AST.Node, term: Term): ActionStatement = term match {
    case stmtTerm: StatementTerm => stmtTerm.statement
    case _ =>
      DiscardedBuilderResultCheck.check(typing, bodyContext, node, term)
      new ExpressionActionStatement(node.location, term)
  }

  /**
   * Branches whose type arguments differ join as their raw class (`[t]` and
   * `[u]` join as `List`). A raw value passes any `List[T]` target, so when
   * there is an applied target each branch is checked against it instead: `[u]`
   * returned as a `List[T]`, or an `Option[String]` branch assigned to an
   * `Option[Int]` (#3241), stays an error, at that branch.
   */
  private[typing] def checkErasedJoinAgainst(expected: Type, join: Type, branchTypes: Seq[Type]): Type =
    if (onion != null) onion.checkErasedJoinAgainst(expected, join, branchTypes.toArray)
    else standInCheckErasedJoinAgainst(expected, join, branchTypes)

  private def standInCheckErasedJoinAgainst(expected: Type, join: Type, branchTypes: Seq[Type]): Type = {
    def strip(t: Type): Type = t match {
      case n: NullableType => n.innerType
      case other => other
    }
    // A join of different type arguments is `Option[?]` (#3255); it is checked here
    // as the raw join was, so the error stays on the branch that does not fit.
    val joinClass = strip(join) match {
      case ap: AppliedClassType if ap.typeArguments.nonEmpty && ap.typeArguments.forall {
            case w: WildcardType => w.lowerBound.isEmpty
            case _ => false
          } => ap.raw
      case other => other
    }
    (strip(expected), joinClass) match {
      case (target: AppliedClassType, raw: ClassType)
          if !raw.isInstanceOf[AppliedClassType] && raw.typeParameters.nonEmpty &&
            branchTypes.map(strip).exists {
              case ap: AppliedClassType =>
                TypeRelations.sameClass(ap.raw, raw) ||
                  (TypeCheckingHelpers.containsTypeVariable(target) && TypeCheckingHelpers.containsTypeVariable(ap))
              case _ => false
            } => expected
      case _ => join
    }
  }

  /**
   * A branch that is only a generic call or a collection literal (`Option::none()`, `[]`,
   * `[:]`) with nothing to pin its type arguments, so they are all `Object`: re-typed
   * against the other branch's applied type of the same class. Kept only when that
   * re-type reports nothing and gives exactly that type.
   */
  private def pinUnpinnedBranch(block: AST.BlockExpression, term: Term, other: Type, context: LocalContext): Option[Term] = {
    val single = block.elements match {
      case List(e @ (_: AST.StaticMethodCall | _: AST.UnqualifiedMethodCall | _: AST.ListLiteral | _: AST.MapLiteral)) => e
      case _ => return None
    }
    (term.`type`, other) match {
      case (mine: AppliedClassType, target: AppliedClassType)
          if TypeRelations.sameClass(mine.raw, target.raw) && !(mine eq target) &&
            mine.typeArguments.nonEmpty && mine.typeArguments.forall(_ eq bodyContext.rootClass) &&
            !TypeCheckingHelpers.containsTypeVariable(target) &&
            !target.typeArguments.exists(_.isInstanceOf[WildcardType]) =>
        val errorsBefore = typing.suppressedErrorCount
        val retyped = typing.withSuppressedReporting(typed(single, context, target))
        retyped.filter(t => typing.suppressedErrorCount == errorsBefore && t.`type` != null &&
          TypeRules.isAssignable(target, t.`type`) && TypeRules.isAssignable(t.`type`, target))
      case _ => None
    }
  }

  private[typing] def assignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement =
    if (onion != null) onion.assignBranch(node, term, resultVar, resultType) else standInAssignBranch(node, term, resultVar, resultType)

  private def standInAssignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement =
    if (term.`type`.isBottomType) {
      termToStatement(node, term)
    } else {
      val assigned = processAssignable(node, resultType, term)
      if (assigned == null) new NOP(node.location)
      else new ExpressionActionStatement(new SetLocal(resultVar, assigned))
    }

  private def sequenceTerms(location: Location, terms: Seq[Term]): Term =
    terms match {
      case Seq() => statementTerm(new NOP(location), BasicType.VOID, location)
      case Seq(single) => single
      case _ => new Begin(location, terms.toArray)
    }

  private[typing] def statementTerm(statement: ActionStatement, termType: Type, location: Location): Term =
    new StatementTerm(location, statement, termType)

  private def leastUpperBound(node: AST.Node, left: Type, right: Type): Type =
    TypeCheckingHelpers.leastUpperBound(bodyContext.table, node, left, right, bodyContext.rootClass,
      (n, l, r) => bodyContext.report(INCOMPATIBLE_TYPE, n, l, r))

  private[typing] def foldLub(node: AST.Node, types: Seq[Type]): Option[Type] =
    if (onion != null) Option(onion.foldLub(node, types.toArray)) else standInFoldLub(node, types)

  private def standInFoldLub(node: AST.Node, types: Seq[Type]): Option[Type] = boundary {
    types.reduceOption { (acc, t) =>
      val result = leastUpperBound(node, acc, t)
      if (result == null) break(None)
      result
    }
  }
}
