package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import TypeNarrowingAnalysis.NarrowingInfo

/**
 * Blocks, `if` and the branch helpers `select` and `try` share, typed.
 * `OnionControlExpressions.on` implements it.
 * A result of null means the expression failed (its error is reported).
 */
trait ControlExpressions {
  def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type): Term
  def typeIfExpression(node: AST.IfExpression, context: LocalContext, expected: Type): Term
  def ensureBoolean(node: AST.Node, term: Term): Term
  def termToStatement(node: AST.Node, term: Term): ActionStatement
  def checkErasedJoinAgainst(expected: Type, join: Type, branchTypes: Array[Type]): Type
  def assignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement
  /** The join of all `types`; null when there are none or two have no join (reported). */
  def foldLub(node: AST.Node, types: Array[Type]): Type
}

/**
 * What `OnionControlExpressions` reaches of the typing in progress: typing an element or a
 * subexpression, the narrowing facts of a condition, scopes, and the typed tree's statement
 * classes (built here through their Scala constructors, as the stand-in builds them).
 */
final class ControlHost(typing: Typing, bodyContext: TypingBodyContext, body: TypingBody) {
  /** `node` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement = body.translate(node, context)
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = body.processAssignable(node, expected, term)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def rootClass: ClassType = bodyContext.rootClass

  /** `typeIt` run in a new scope of `context`. */
  def inScope(context: LocalContext, typeIt: java.util.function.Supplier[Term]): Term = context.openScope(typeIt.get())
  /** `typeIt` run for one block element, ending a flow narrowing the element reassigns. */
  def guarded[A](element: AST.Node, context: LocalContext, typeIt: java.util.function.Supplier[A]): A =
    FlowNarrowingGuard.typeElement(element, context, AssignedVariableScanner.scan(_))(typeIt.get())
  def isDeclaration(element: AST.BlockElement): Boolean = element match {
    case _: AST.LocalVariableDeclaration | _: AST.DestructuringDeclaration => true
    case _ => false
  }

  /** The facts `condition` gives each branch; opaque to Onion. */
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

  def narrowing(condition: AST.Expression, context: LocalContext): AnyRef =
    extractNarrowing(condition, context)
  /**
   * The facts of one branch added to `context`: every immutable one, and each one about a
   * `var` the condition itself does not reassign (#288, #289).
   */
  def addBranchNarrowings(context: LocalContext, narrowing: AnyRef, whenTrue: Boolean, condition: AST.Expression): Unit = {
    val facts = narrowing.asInstanceOf[NarrowingInfo]
    val condReassigned = AssignedVariableScanner.scan(condition)
    (if (whenTrue) facts.positive else facts.negative).foreach { case (name, tp) => context.addNarrowing(name, tp) }
    val mutable = if (whenTrue) facts.mutablePositive else facts.mutableNegative
    if (mutable.nonEmpty)
      mutable.filter { case (name, _) => !condReassigned.contains(name) }.foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }
  }
  def saveNarrowings(context: LocalContext): AnyRef = context.saveNarrowings()
  def restoreNarrowings(context: LocalContext, saved: AnyRef): Unit =
    context.restoreNarrowings(saved.asInstanceOf[context.NarrowingSnapshot])

  /** The join of two types; null when they have none (reported as E0000 at `node`). */
  def leastUpperBound(node: AST.Node, left: Type, right: Type): Type =
    TypeCheckingHelpers.leastUpperBound(bodyContext.table, node, left, right, bodyContext.rootClass,
      (n, l, r) => bodyContext.report(SemanticError.INCOMPATIBLE_TYPE, n, l, r))
  def tryUnboxToBoolean(term: Term): Term = onion.compiler.toolbox.Boxing.tryUnboxToBoolean(bodyContext.table, term)
  def checkDiscardedBuilderResult(node: AST.Node, term: Term): Unit = DiscardedBuilderResultCheck.check(typing, bodyContext, node, term)
  def suppressedErrorCount: Long = typing.suppressedErrorCount
  /** `node` typed against `expected` with nothing reported; null when it fails. */
  def typedQuietly(node: AST.Expression, context: LocalContext, expected: Type): Term =
    typing.withSuppressedReporting(body.typed(node, context, expected)).orNull
  def sameClass(left: ClassType, right: ClassType): Boolean = TypeRelations.sameClass(left, right)
  def hasNoLowerBound(w: WildcardType): Boolean = w.lowerBound.isEmpty
  def isSinglePinnable(element: AST.BlockElement): Boolean = element match {
    case _: AST.StaticMethodCall | _: AST.UnqualifiedMethodCall | _: AST.ListLiteral | _: AST.MapLiteral => true
    case _ => false
  }

  def nop(location: Location): ActionStatement = new NOP(location)
  def ifStatement(condition: Term, thenStatement: ActionStatement, elseStatement: ActionStatement): ActionStatement =
    new IfStatement(condition, thenStatement, elseStatement)
  def begin(location: Location, terms: Array[Term]): Term = new Begin(location, terms)
  def resultRef(binding: ClosureLocalBinding): Term = new ResultRefLocal(binding)
  def expressionStatement(location: Location, term: Term): ActionStatement = new ExpressionActionStatement(location, term)
  def setLocalStatement(binding: ClosureLocalBinding, value: Term): ActionStatement =
    new ExpressionActionStatement(new SetLocal(binding, value))
  def statementTerm(statement: ActionStatement, termType: Type, location: Location): Term =
    new StatementTerm(location, statement, termType)

  def voidType: Type = BasicType.VOID
  def booleanType: Type = BasicType.BOOLEAN
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
}
