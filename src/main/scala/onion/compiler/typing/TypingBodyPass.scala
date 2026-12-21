package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.TypedAST.UnaryTerm.Kind as UnaryKind
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}


import TypeNarrowingAnalysis.NarrowingInfo

final class TypingBodyPass(private val typing: Typing, private val unitContext: TypingUnitContext) extends TypingBody {
  /** The typing this pass belongs to, for the Onion parts' [[BodyHost]]. */
  def owner: Typing = typing
  private val unit = unitContext.unit
  private val bodyContext = TypingBodyContext.fromTyping(typing, unitContext)
  private val methodCallTyping = new MethodCallTyping(typing, bodyContext, this)
  private val assignmentTyping = new AssignmentTyping(typing, bodyContext, this)
  val operators: Operators = Operators.create(new BodyHost(bodyContext, this))
  private val constructionTyping = new ConstructionTyping(typing, bodyContext, this)
  private val stringInterpolationTyping = new StringInterpolationTyping(bodyContext, this)
  private val casts: Casts = Casts.create(new BodyHost(bodyContext, this))
  private val elvises: Elvises = Elvises.create(new BodyHost(bodyContext, this))
  private val closures: Closures = Closures.create(new ClosureHost(typing, bodyContext, this))
  private val blockElementLowering = new BlockElementLowering(typing, bodyContext, this)
  val controlExpressionTyping = new ControlExpressionTyping(typing, bodyContext, this)
  private val additions: Additions = Additions.create(new BodyHost(bodyContext, this))
  private val lookups = MethodLookups.create(new LookupHost(typing, bodyContext))
  private val classInitializerSupport = new ClassInitializerSupport(typing, typed(_, _, _), processAssignable(_, _, _))
  private val methodBodySupport = new MethodBodySupport(typing, unitContext, bodyContext, typed(_, _, _), typedTerms, translate, addReturnNode, processAssignable(_, _, _),
    constructionTyping.resolveConstructorWithNamedArgs(_, _, _, _, _))
  private val entryPointSupport = new EntryPointSupport(typing, addReturnNode)
  private val assignabilitySupport = new AssignabilitySupport(bodyContext)
  private val dispatch: ExpressionDispatch = ExpressionDispatch.create(new ExpressionDispatchHost(this))
  private val patterns = PatternEquals.create(new PatternHost(bodyContext, (node, context) => typed(node, context), createEqualsForRef))
  private val simpleExpressionTypingSupport = new SimpleExpressionTypingSupport(
    bodyContext,
    typed(_, _, _),
    typeMemberSelection(_, _),
    typeCompoundAssignment(_, _, _, _, _),
    trySelfMethodQuiet(_, _),
    assignabilitySupport,
    CollectionLiterals.create(new BodyHost(bodyContext, this)),
    NameTyping.create(new BodyHost(bodyContext, this))
  )
  private val declarationBodySupport = new DeclarationBodySupport(
    typing,
    unitContext,
    bodyContext,
    classInitializerSupport,
    methodBodySupport,
    processMethodDeclaration,
    processConstructorDeclaration
  )
  private val topLevelTypingSupport = new TopLevelTypingSupport(
    typing,
    unitContext,
    entryPointSupport,
    translate,
    processClassDeclaration,
    processInterfaceDeclaration,
    processRecordDeclaration,
    processEnumDeclaration,
    processExtensionDeclaration,
    processFunctionDeclaration,
    processGlobalVariableDeclaration,
    processTopLevelVarDeclaration
  )
  private val typeBodiesInOnion: TypeBodies = TypeBodies.create(new TypeBodyHost(
    typing, unitContext, bodyContext, this, methodBodySupport, declarationBodySupport, assignabilitySupport))
  private def typeBodies: TypeBodies = typeBodiesInOnion

  def run(): Unit = runUnit()

  /** This unit's defaults; [[Typing.processBody]] schedules every unit's before any [[run]] (#2653). */
  def defaultJobs(): Seq[DefaultScheduling.Job] = declarationBodySupport.unitDefaultJobs(unit)

  def createEqualsForRef(lhs: Term, rhs: Term): Term =
    operators.createEquals(EQUAL, lhs, rhs)

  /** Extract smart cast narrowing info from a condition expression. */
  def extractNarrowing(condition: AST.Expression, context: LocalContext): NarrowingInfo =
    controlExpressionTyping.extractNarrowing(condition, context)

  def processNodes(nodes: Array[AST.Expression], typeRef: Type, bind: ClosureLocalBinding, context: LocalContext): Term =
    patterns.processNodes(nodes, typeRef, bind, context)

  def knownNonNullBoxed(actual: Term): Boolean = assignabilitySupport.knownNonNullBoxed(actual)
  def assignability: AssignabilitySupport = assignabilitySupport
  def onionMadeCollection(term: Term): Boolean = assignabilitySupport.onionMadeCollection(term)
  def elementReadReceiver(term: Term): Option[Term] = assignabilitySupport.elementReadReceiver(term)

  def processAssignable(node: AST.Node, expected: Type, actual: Term, suppressNullWarning: Boolean): Term =
    assignabilitySupport.processAssignable(node, expected, actual, suppressNullWarning)
  def openClosure[A](context: LocalContext)(block: => A): A = {
    val wasInClosure = context.isClosure
    val savedMethodContext = context.saveMethodContext()
    val collecting = context.hasReturnTypeCollector
    if (collecting) context.pushReturnTypeCollectionDepth()
    try {
      context.setClosure(true)
      // A flow-sensitive var narrowing (issues #288/#289) is only valid on the
      // straight-line path that installed it; a closure may run later, after the
      // captured var has been reassigned, so suppress them inside the body.
      context.withoutFlowNarrowings(context.withoutLoopContext(block))
    }finally{
      if (collecting) context.popReturnTypeCollectionDepth()
      context.setClosure(wasInClosure)
      context.restoreMethodContext(savedMethodContext)
    }
  }
  def openFrame[A](context: LocalContext)(block: => A): A = context.openFrame(block)

  def processMethodDeclaration(node: AST.MethodDeclaration): Unit =
    typeBodies.processMethodDeclaration(node)

  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit =
    methodBodySupport.processConstructorDeclaration(node)
  def processClassDeclaration(node: AST.ClassDeclaration, context: LocalContext): Unit = {
    declarationBodySupport.processClassDeclaration(node)
  }
  def processRecordDeclaration(node: AST.RecordDeclaration, context: LocalContext): Unit =
    typeBodies.processRecordDeclaration(node)

  def processInterfaceDeclaration(node: AST.InterfaceDeclaration, context: LocalContext): Unit =
    typeBodies.processInterfaceDeclaration(node)

  def processEnumDeclaration(node: AST.EnumDeclaration, context: LocalContext): Unit =
    typeBodies.processEnumDeclaration(node)

  def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit =
    declarationBodySupport.processExtensionDeclaration(node)
  def processFunctionDeclaration(node: AST.FunctionDeclaration, context: LocalContext): Unit =
    typeBodies.processFunctionDeclaration(node)

  def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration, context: LocalContext): Option[ActionStatement] =
    Option(typeBodies.processGlobalVariableDeclaration(node, context))

  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term =
    assignmentTyping.processLocalAssign(node, context)
  // Removed: processThisFieldAssign - use this.field or self.field instead
  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term =
    assignmentTyping.processArrayAssign(node, context)
  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term =
    assignmentTyping.processMemberAssign(node, context)
  def processEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operators.processEquals(kind, node, context)

  def processShiftExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operators.processShiftExpression(kind, node, context)

  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    operators.processComparableExpression(node, context)

  def processBitExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operators.processBitExpression(kind, node, context)

  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    operators.processLogicalExpression(node, context)

  def processRefEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    operators.processRefEquals(kind, node, context)
  def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term] = {
    var failed = false
    val result = nodes.map{node => typed(node, context).getOrElse{failed = true; null}}(using onion.compiler.TypedAST.termTag)
    if(failed) null else result
  }

  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Option[Term] =
    methodCallTyping.typeMemberSelection(node, context)

  /**
   * A bare identifier that isn't a local/field falls back to a zero-arg
   * method of the enclosing instance (`greet` resolving like `self.greet`),
   * mirroring the parens-optional convention an explicit receiver already
   * gets (#2013). Static context has no implicit receiver to probe, but a
   * zero-arg static sibling needs none: `greet` calls it like `greet()` (#2299).
   */
  def trySelfMethodQuiet(node: AST.Id, context: LocalContext): Option[Term] =
    if (context.isStatic) {
      val hasStaticSibling = bodyContext.definition.methods(node.name)
        .exists(m => (m.modifier & AST.M_STATIC) != 0 && m.arguments.isEmpty)
      if (hasStaticSibling)
        methodCallTyping.typeUnqualifiedMethodCall(AST.UnqualifiedMethodCall(node.location, node.name, Nil), context)
      else None
    }
    else methodCallTyping.tryMemberSelectionQuiet(
      AST.MemberSelection(node.location, AST.CurrentInstance(node.location), node.name),
      context
    )

  def typeMethodCall(node: AST.MethodCall, context: LocalContext, expected: Type): Option[Term] =
    methodCallTyping.typeMethodCall(node, context, expected)

  def typeSafeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Option[Term] =
    methodCallTyping.typeSafeMemberSelection(node, context)

  def typeSafeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type): Option[Term] =
    methodCallTyping.typeSafeMethodCall(node, context, expected)

  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type): Option[Term] =
    methodCallTyping.typeUnqualifiedMethodCall(node, context, expected)

  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term] =
    methodCallTyping.typeStaticMemberSelection(node).flatMap {
      case ref: RefStaticField if !MemberAccess.isMemberAccessible(ref.field, bodyContext.definition) =>
        bodyContext.report(FIELD_NOT_ACCESSIBLE, node, ref.target, node.name, bodyContext.definition)
        None
      case term => Some(term)
    }

  def typeClassLiteral(node: AST.ClassLiteral): Option[Term] =
    methodCallTyping.typeClassLiteral(node)

  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type): Option[Term] =
    methodCallTyping.typeStaticMethodCall(node, context, expected)

  def typeSuperMethodCall(node: AST.SuperMethodCall, context: LocalContext, expected: Type): Option[Term] =
    methodCallTyping.typeSuperMethodCall(node, context, expected)

  def typeIndexing(node: AST.Indexing, context: LocalContext): Option[Term] =
    constructionTyping.typeIndexing(node, context)

  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Option[Term] =
    constructionTyping.typeSafeIndexing(node, context)

  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Option[Term] =
    Option(casts.typeNotNullAssertion(node, context))

  def typeNewArray(node: AST.NewArray, context: LocalContext): Option[Term] =
    constructionTyping.typeNewArray(node, context)

  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Option[Term] =
    constructionTyping.typeNewArrayWithValues(node, context)

  def typeNewObject(node: AST.NewObject, context: LocalContext, expected: Type): Option[Term] =
    constructionTyping.typeNewObject(node, context, expected)

  def typeStringInterpolation(node: AST.StringInterpolation, context: LocalContext): Option[Term] =
    stringInterpolationTyping.typeStringInterpolation(node, context)

  def typeNumericBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    Option(operators.typeNumericBinary(node, kind, context))

  def typeLogicalBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    Option(operators.typeLogicalBinary(node, kind, context))

  def typeComparableBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    Option(operators.typeComparableBinary(node, kind, context))

  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    Option(operators.typeUnaryIntegral(node, symbol, kind, context))

  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    Option(operators.typeUnaryNumeric(node, symbol, kind, context))

  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    Option(operators.typeUnaryBoolean(node, symbol, kind, context))

  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, binaryKind: BinaryKind, context: LocalContext): Option[Term] =
    Option(operators.typePostUpdate(node, termNode, symbol, binaryKind, context))

  def typeAssignment(node: AST.Assignment, context: LocalContext): Option[Term] =
    assignmentTyping.typeAssignment(node, context)

  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, binaryKind: BinaryKind, context: LocalContext): Option[Term] =
    assignmentTyping.typeCompoundAssignment(node, lhs, rhs, binaryKind, context)

  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type): Option[Term] =
    Option(elvises.typeElvis(node, context, expected))

  def typeCast(node: AST.Cast, context: LocalContext): Option[Term] =
    Option(casts.typeCast(node, context))

  /** Whether `source as destination` is accepted, the relation `as` checks. */
  def isValidCast(source: Type, destination: Type): Boolean =
    casts.isValidCast(source, destination)

  def castTerm(term: Term, destination: Type): Term =
    casts.castTerm(term, destination)

  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Option[Term] =
    Option(casts.typeIsInstance(node, context))

  def typeAdditionNode(node: AST.Addition, context: LocalContext): Option[Term] =
    Option(additions.typeAddition(node, context))

  def typed(node: AST.Expression, context: LocalContext, expected: Type): Option[Term] = {
    val mark = typing.mutedBoundErrorMark
    val result = Option(dispatch.typed(node, context, expected))
    result.foreach(term => typing.put(node, term))
    // A bound error muted while this call was typed belongs to its result; once a typing
    // with reporting on keeps that term, its bound errors are reported (#2538).
    typing.claimMutedBoundErrors(mark, node, result)
    result.foreach(typing.reportBoundErrorsKeptIn)
    result
  }
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement =
    blockElementLowering.translate(node, context)

  /**
   * Promote a top-level `val`/`var` declaration to a field of the script's
   * synthetic class so that top-level functions (and later statements) can see
   * it -- a bare local would be invisible outside the generated `start` method.
   * Returns the in-order field-initialisation statement, or None to fall back
   * to a plain local (no initializer). The field is non-final so `start` can
   * assign it; immutability of a top-level `val` is not strictly enforced.
   */
  def processTopLevelVarDeclaration(
    node: AST.LocalVariableDeclaration,
    klass: ClassDefinition,
    context: LocalContext
  ): Option[ActionStatement] =
    Option(typeBodies.processTopLevelVarDeclaration(node, klass, context))

  def defaultValue(typeRef: Type): Term = Term.defaultValue(typeRef)
  def addReturnNode(node: ActionStatement, returnType: Type): StatementBlock = {
    new StatementBlock(node, new Return(defaultValue(returnType)))
  }

  def findMethod(node: AST.Node, target: ObjectType, name: String): Method =
    lookups.findMethod(node, target, name, Array.empty)
  def findMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    lookups.findMethod(node, target, name, params)
  def types(terms: Array[Term]): Array[Type] =
    lookups.types(terms)
  def typeNames(types: Array[Type]): Array[String] =
    lookups.typeNames(types)
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type): Either[typing.Continuable, Method] =
    lookups.tryFindMethod(node, target, name, params, receiver) match {
      case found: Method => Right(found)
      case missing: java.lang.Boolean => Left(missing.booleanValue)
      case other => throw new IllegalStateException(s"tryFindMethod answered $other")
    }
  def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term, expected: Type): Option[Term] =
    methodCallTyping.tryExtensionOperatorMethod(node, name, target, targetType, param, expected)

  def addArgument(arg: AST.Argument, context: LocalContext): Type =
    lookups.addArgument(arg, context)
  def typeClosureNode(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term] =
    Option(closures.typeClosure(node, context, expected))
  def closureMatchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] =
    closures.matchesSam(node, context, target) match {
      case 1 => Some(true)
      case 0 => Some(false)
      case _ => None
    }
  def typeLocalVariableDeclarationNode(node: AST.LocalVariableDeclaration, context: LocalContext): Option[Term] = {
    val statement = blockElementLowering.translate(node, context)
    Some(new StatementTerm(node.location, statement, BasicType.VOID))
  }
  def typeSimpleExpression(node: AST.Expression, context: LocalContext, expected: Type): Option[Term] =
    simpleExpressionTypingSupport.typeSimple(node, context, expected)

  private def runUnit(): Unit = {
    val prepared = topLevelTypingSupport.prepareUnit(unit)
    topLevelTypingSupport.processToplevels(unit.toplevels, prepared)
    topLevelTypingSupport.finishUnit(prepared)
  }
}
