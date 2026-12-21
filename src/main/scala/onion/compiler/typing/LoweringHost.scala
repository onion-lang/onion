package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import TypeNarrowingAnalysis.NarrowingInfo

/**
 * A block element (a statement, a declaration, a loop) lowered to a typed statement.
 * `OnionBlockElements.on` implements it; [[BlockElementLowering]] keeps the stand-in.
 */
trait BlockElements {
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement
}

object BlockElements {
  private val chosen: Class[?] =
    if (System.getProperty("onion.lowering", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionBlockElements")
      catch { case _: ClassNotFoundException => null }
  def create(host: LoweringHost): BlockElements =
    if (chosen == null) null
    else chosen.getConstructor(classOf[LoweringHost]).newInstance(host).asInstanceOf[BlockElements]
}

/**
 * What `OnionBlockElements` reaches of the typing in progress: typing a subexpression or a
 * nested element, scopes and loops opened with a by-name block, the narrowing facts of a
 * condition (Scala maps), and the typed tree's statement classes, built here through their
 * Scala constructors as the stand-in builds them.
 */
final class LoweringHost(typing: Typing, bodyContext: TypingBodyContext, body: TypingBodyPass) {
  // Typing.
  /** `node` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  /** `node` typed with nothing reported; null when it fails. */
  def typedQuietly(node: AST.Expression, context: LocalContext): Term =
    typing.withSuppressedReporting(body.typed(node, context, null)).orNull
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement = body.translate(node, context)
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = body.processAssignable(node, expected, term)
  def defaultValue(tp: Type): Term = body.defaultValue(tp)
  /** A type in a local declaration position (raw generics refused); null when it does not resolve (reported). */
  def mapFromDeclared(node: AST.TypeNode): Type = typing.mapFromDeclared(node).orNull
  /** A foreach element's annotation (a raw `Map$Entry` allowed); null when it does not resolve (reported). */
  def mapFrom(node: AST.TypeNode): Type = typing.mapFrom(node).orNull
  def addArgument(arg: AST.Argument, context: LocalContext): Type = body.addArgument(arg, context)
  def findMethod(node: AST.Node, target: ObjectType, name: String): Method = body.findMethod(node, target, name)
  def isValidCast(source: Type, destination: Type): Boolean = body.isValidCast(source, destination)
  def castTerm(term: Term, destination: Type): Term = body.castTerm(term, destination)
  def ensureBoolean(node: AST.Node, term: Term): Term = body.controlExpressionTyping.ensureBoolean(node, term)
  def termToStatement(node: AST.Node, term: Term): ActionStatement = body.controlExpressionTyping.termToStatement(node, term)
  /** A `select` in statement position; null when it fails. */
  def typeSelectStatement(node: AST.SelectExpression, context: LocalContext): Term =
    body.controlExpressionTyping.typeSelectExpression(node, context, asStatement = true).orNull
  def put(node: AST.Node, term: Term): Unit = typing.put(node, term)
  def checkAndReportShadowing(name: String, location: Location, context: LocalContext): Unit =
    typing.checkAndReportShadowing(name, location, context)
  def knownNonNullBoxed(term: Term): Boolean = body.knownNonNullBoxed(term)
  def onionMadeCollection(term: Term): Boolean = body.onionMadeCollection(term)
  /** An element read counts as non-null only from a collection Onion made (RFC #3612); true when it is no element read. */
  def elementReadFromOnionCollection(term: Term): Boolean = body.elementReadReceiver(term).forall(body.onionMadeCollection)
  def load(name: String): ClassType = bodyContext.load(name)
  /** A class by name; null when it is not on the class path. */
  def loadOrNull(name: String): ClassType = bodyContext.table.load(name).orNull
  def loadArray(component: Type, dimension: Int): Type = bodyContext.table.loadArray(component, dimension)
  def rootClass: ClassType = bodyContext.rootClass
  def effectiveType(tp: Type): Type = TypeCheckingHelpers.effectiveType(tp)
  /** A collection's element type through its `java.lang.Iterable` view; null when it has none. */
  def iterableViewArgument(ct: ClassType): Type =
    bodyContext.table.appliedViewsOf(ct)(AppliedTypeViews.collectAppliedViewsFrom(ct)).collectFirst {
      case (raw, applied) if raw.name == "java.lang.Iterable" && applied.typeArguments.nonEmpty =>
        applied.typeArguments.head
    }.orNull
  def withCast(term: Term, target: Type): Term = TypeSubst.withCast(term, target)
  def withClassOnly(tp: Type, target: Type): Type = TypeSubst.withClassOnly(tp, target)
  /** The names of a record's components, in order; null when the class is not a record. */
  def recordComponentNames(d: ClassDefinition): Array[String] = d.recordComponents.map(_.map(_._1)).orNull
  def isNullableTypeVariable(tv: TypeVariableType): Boolean = tv.nullability == Nullability.Nullable

  // Reporting.
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def reportLoopJumpOutsideLoop(error: SemanticError, node: AST.Node): Unit = bodyContext.reportLoopJumpOutsideLoop(error, node)
  def acceptLoopJump(node: AST.Node): Unit = bodyContext.acceptLoopJump(node)
  def warnUnreachable(location: Location): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.unreachableCode(location)
  }
  def checkUnreachableCatchClause(node: AST.TryExpression, catchTypes: Array[Type], valid: Array[Boolean], i: Int,
                                  argument: AST.Argument, argType: Type, catchBody: AST.BlockExpression): Unit =
    DuplicationChecks.checkUnreachableCatchClause(bodyContext, node.recClauses, catchTypes, valid, i, argument, argType, catchBody)
  def voidInitializerHint(node: AST.LocalVariableDeclaration): AnyRef =
    SemanticErrorReporter.VoidInitializerHint(node.name, BlockElementLowering.isCallExpression(node.init))

  // Scopes, loops and narrowing.
  def inScope(context: LocalContext, lower: java.util.function.Supplier[ActionStatement]): ActionStatement = context.openScope(lower.get())
  def inLoop(context: LocalContext, lower: java.util.function.Supplier[ActionStatement]): ActionStatement = context.openLoop(lower.get())
  def inLabeledLoop(context: LocalContext, name: String, lower: java.util.function.Supplier[ActionStatement]): ActionStatement =
    context.openLabeledLoop(name)(lower.get())
  /** `lower` run for one element of a block, ending a flow narrowing the element reassigns. */
  def guarded(element: AST.Node, context: LocalContext, lower: java.util.function.Supplier[ActionStatement]): ActionStatement =
    FlowNarrowingGuard.typeElement(element, context, bodyContext.assignedNames)(lower.get())
  def isAssigned(node: AST.Node, name: String): Boolean = bodyContext.assignedNames(node).contains(name)
  def saveNarrowings(context: LocalContext): AnyRef = context.saveNarrowings()
  def restoreNarrowings(context: LocalContext, saved: AnyRef): Unit =
    context.restoreNarrowings(saved.asInstanceOf[context.NarrowingSnapshot])
  /** The facts `condition` gives when it holds and when it does not; opaque to Onion. */
  def narrowing(condition: AST.Expression, context: LocalContext): AnyRef = body.extractNarrowing(condition, context)
  /** The facts about immutable names (a `val`, an unassigned parameter) added outright. */
  def addNarrowings(context: LocalContext, narrowing: AnyRef, whenTrue: Boolean): Unit = {
    val facts = narrowing.asInstanceOf[NarrowingInfo]
    (if (whenTrue) facts.positive else facts.negative).foreach { case (name, tp) => context.addNarrowing(name, tp) }
  }
  /**
   * The facts about `var`s added flow-sensitively, leaving out a `var` that `condition` or
   * `update` (either may be null) reassigns: it is not reliably narrowed when the body starts.
   */
  def addFlowNarrowings(context: LocalContext, narrowing: AnyRef, whenTrue: Boolean, condition: AST.Node, update: AST.Node): Unit = {
    val facts = narrowing.asInstanceOf[NarrowingInfo]
    val mutable = if (whenTrue) facts.mutablePositive else facts.mutableNegative
    if (mutable.nonEmpty) {
      val condReassigned = bodyContext.assignedNames(condition)
      val updateReassigned = if (update != null) bodyContext.assignedNames(update) else Set.empty[String]
      mutable.filter { case (name, _) => !condReassigned.contains(name) && !updateReassigned.contains(name) }
        .foreach { case (name, tp) => context.addFlowNarrowing(name, tp) }
    }
  }
  def addFlowNarrowing(context: LocalContext, name: String, tp: Type): Unit = context.addFlowNarrowing(name, tp)

  // The typed tree, built as the stand-in builds it.
  def nop(location: Location): ActionStatement = new NOP(location)
  def block(statements: Array[ActionStatement]): ActionStatement = new StatementBlock(statements.toIndexedSeq*)
  def blockAt(location: Location, statements: Array[ActionStatement]): ActionStatement = new StatementBlock(location, statements.toIndexedSeq*)
  def breakStatement(location: Location, label: String): ActionStatement = new Break(location, label)
  def continueStatement(location: Location, label: String): ActionStatement = new Continue(location, label)
  def ifStatement(condition: Term, thenStatement: ActionStatement, elseStatement: ActionStatement): ActionStatement =
    new IfStatement(condition, thenStatement, elseStatement)
  def expressionStatement(location: Location, term: Term): ActionStatement = new ExpressionActionStatement(location, term)
  def expressionStatement(term: Term): ActionStatement = new ExpressionActionStatement(term)
  def setLocal(location: Location, index: Int, tp: Type, value: Term): ActionStatement =
    new ExpressionActionStatement(new SetLocal(location, 0, index, tp, value))
  def assign(binding: ClosureLocalBinding, value: Term): ActionStatement = new ExpressionActionStatement(new SetLocal(binding, value))
  def ref(binding: ClosureLocalBinding): Term = new RefLocal(binding)
  def refSlot(index: Int, tp: Type): Term = new RefLocal(0, index, tp)
  def indexRef(binding: ClosureLocalBinding, index: Term): Term = new RefArray(new RefLocal(binding), index)
  def returnStatement(location: Location, term: Term): ActionStatement = new Return(location, term)
  def throwStatement(location: Location, term: Term): ActionStatement = new Throw(location, term)
  def synchronizedStatement(location: Location, lock: Term, statement: ActionStatement): ActionStatement =
    new Synchronized(location, lock, statement)
  def loop(location: Location, condition: Term, statement: ActionStatement, isPostTest: Boolean, label: String,
           update: ActionStatement): ActionStatement =
    new ConditionalLoop(location, condition, statement, isPostTest, label, update)
  def nullValue(location: Location): Term = new NullValue(location)
  def intValue(value: Int): Term = new IntValue(value)
  def trueValue(location: Location): Term = new BoolValue(location, true)
  def call(target: Term, method: Method, args: Array[Term]): Term = new Call(target, method, args)
  def asInstanceOf(term: Term, tp: Type): Term = new AsInstanceOf(term, tp)
  def lessThanLength(counter: ClosureLocalBinding, array: ClosureLocalBinding): Term =
    new BinaryTerm(BinaryTerm.Kind.LESS_THAN, BasicType.BOOLEAN, new RefLocal(counter), new ArrayLength(new RefLocal(array)))
  def plusOne(counter: ClosureLocalBinding): Term =
    new BinaryTerm(BinaryTerm.Kind.ADD, BasicType.INT, new RefLocal(counter), new IntValue(1))
  def tryStatement(location: Location, bindings: Array[ClosureLocalBinding], inits: Array[Term], tryStatement: ActionStatement,
                   catchBindings: Array[ClosureLocalBinding], catchStatements: Array[ActionStatement], finallyStatement: ActionStatement): ActionStatement =
    new Try(location, bindings.zip(inits), tryStatement, catchBindings, catchStatements, finallyStatement)

  // The source, read where Scala patterns are easier.
  def isDoBinding(modifiers: Int): Boolean = AST.hasModifier(modifiers, AST.M_DO_BINDING)
  def isLocalDef(modifiers: Int): Boolean = AST.hasModifier(modifiers, AST.M_LOCAL_DEF)
  def isFinal(modifiers: Int): Boolean = Modifier.isFinal(modifiers)
  def isStatic(modifiers: Int): Boolean = Modifier.isStatic(modifiers)
  def catchCount(node: AST.TryExpression): Int = node.recClauses.length
  def catchArgument(node: AST.TryExpression, i: Int): AST.Argument = node.recClauses(i)._1
  def catchBody(node: AST.TryExpression, i: Int): AST.BlockExpression = node.recClauses(i)._2
  /** `x` of `foreach (k, v) in x`, which the parser made `x.entrySet()`; null for any other foreach. */
  def pairForeachTarget(node: AST.ForeachExpression): AST.Expression =
    (node.arg.name == AST.ForeachEntryName, node.collection) match {
      case (true, AST.MethodCall(_, target, "entrySet", Nil, _)) if target != null => target
      case _ => null
    }
  /** `name.entrySet()`, written where the foreach's collection was. */
  def entrySetCall(node: AST.ForeachExpression, name: String): AST.Expression = {
    val location = node.collection.location
    new AST.MethodCall(location, AST.Id(location, name), "entrySet", Nil)
  }
  /** `v` of `(v = e) != null` or `null != (v = e)`; null for any other condition (#289). */
  def assignInConditionTarget(condition: AST.Expression): String = {
    def targetOf(e: AST.Expression): String = e match {
      case AST.Assignment(_, id: AST.Id, _) => id.name
      case _ => null
    }
    condition match {
      case AST.NotEqual(_, lhs, AST.NullLiteral(_)) => targetOf(lhs)
      case AST.NotEqual(_, AST.NullLiteral(_), rhs) => targetOf(rhs)
      case _ => null
    }
  }

  def voidType: Type = BasicType.VOID
  def intType: Type = BasicType.INT
  def BREAK_OUTSIDE_LOOP: SemanticError = SemanticError.BREAK_OUTSIDE_LOOP
  def CONTINUE_OUTSIDE_LOOP: SemanticError = SemanticError.CONTINUE_OUTSIDE_LOOP
  def LABEL_NOT_FOUND: SemanticError = SemanticError.LABEL_NOT_FOUND
  def DUPLICATE_LOCAL_VARIABLE: SemanticError = SemanticError.DUPLICATE_LOCAL_VARIABLE
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def VAL_REQUIRES_INITIALIZER: SemanticError = SemanticError.VAL_REQUIRES_INITIALIZER
  def CANNOT_RETURN_VALUE: SemanticError = SemanticError.CANNOT_RETURN_VALUE
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def NOT_A_RECORD_TYPE: SemanticError = SemanticError.NOT_A_RECORD_TYPE
  def WRONG_BINDING_COUNT: SemanticError = SemanticError.WRONG_BINDING_COUNT
  def MAP_NOT_DIRECTLY_ITERABLE: SemanticError = SemanticError.MAP_NOT_DIRECTLY_ITERABLE
  def FOREACH_PAIR_NOT_MAP: SemanticError = SemanticError.FOREACH_PAIR_NOT_MAP
}
