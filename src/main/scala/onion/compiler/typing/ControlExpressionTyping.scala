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
 * `select` is typed by `OnionSelectExpressions.on` (through [[SelectExpressions]]); `try`/`synchronized` are
 * handled by [[TryExpressionTyping]]; shared branch-building helpers live here.
 *
 * Blocks, `if` and the branch helpers are typed by Onion code (`OnionControlExpressions.on`,
 * see [[ControlExpressions]]).
 */
final class ControlExpressionTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val selectTyping = SelectExpressions.create(typing, bodyContext, body, this)
  private val tryTyping = new TryExpressionTyping(typing, bodyContext, body, this)

  private val inOnion: ControlExpressions = ControlExpressions.create(new ControlHost(typing, bodyContext, body))
  private def onion: ControlExpressions = inOnion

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
    Option(onion.typeBlockExpression(node, context, expected))

  def typeIfExpression(node: AST.IfExpression, context: LocalContext, expected: Type = null): Option[Term] =
    Option(onion.typeIfExpression(node, context, expected))

  def typeSelectExpression(node: AST.SelectExpression, context: LocalContext, asStatement: Boolean = false, expected: Type = null): Option[Term] =
    Option(selectTyping.typeSelect(node, context, asStatement, expected))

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
    onion.ensureBoolean(node, term)

  private[typing] def termToStatement(node: AST.Node, term: Term): ActionStatement =
    onion.termToStatement(node, term)

  /**
   * Branches whose type arguments differ join as their raw class (`[t]` and
   * `[u]` join as `List`). A raw value passes any `List[T]` target, so when
   * there is an applied target each branch is checked against it instead: `[u]`
   * returned as a `List[T]`, or an `Option[String]` branch assigned to an
   * `Option[Int]` (#3241), stays an error, at that branch.
   */
  private[typing] def checkErasedJoinAgainst(expected: Type, join: Type, branchTypes: Seq[Type]): Type =
    onion.checkErasedJoinAgainst(expected, join, branchTypes.toArray)

  private[typing] def assignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement =
    onion.assignBranch(node, term, resultVar, resultType)

  private[typing] def statementTerm(statement: ActionStatement, termType: Type, location: Location): Term =
    new StatementTerm(location, statement, termType)

  private def leastUpperBound(node: AST.Node, left: Type, right: Type): Type =
    TypeCheckingHelpers.leastUpperBound(bodyContext.table, node, left, right, bodyContext.rootClass,
      (n, l, r) => bodyContext.report(INCOMPATIBLE_TYPE, n, l, r))

  private[typing] def foldLub(node: AST.Node, types: Seq[Type]): Option[Type] =
    Option(onion.foldLub(node, types.toArray))

}
