package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

private[compiler] final class MethodBodySupport(
  typing: Typing,
  unitContext: TypingUnitContext,
  bodyContext: TypingBodyContext,
  typed: (AST.Expression, LocalContext, Type) => Option[Term],
  typedTerms: (Array[AST.Expression], LocalContext) => Array[Term],
  translate: (AST.BlockElement, LocalContext) => ActionStatement,
  addReturnNode: (ActionStatement, Type) => StatementBlock,
  processAssignable: (AST.Node, Type, Term) => Term,
  resolveConstructorWithNamedArgs: (AST.Node, List[AST.Expression], ClassType, LocalContext, Array[Term]) =>
    Option[(ConstructorDefinition, Array[Term], Array[AST.Node])]
) {
  private lazy val host = new MethodBodyHost(typing, unitContext, bodyContext, this, typed, processAssignable, typedTerms, resolveConstructorWithNamedArgs, translate, addReturnNode)
  private lazy val defaults: ParameterDefaults = ParameterDefaults.create(host)
  private lazy val constructorBodies: ConstructorBodies = ConstructorBodies.create(host)
  private lazy val bodies: MethodBodies = MethodBodies.create(host)
  private lazy val clauses: ContractClauseTyping = ContractClauseTyping.create(host)

  /** Parameter binding for [[MethodBodyHost]]. */
  private[typing] def bindParametersOf(context: LocalContext, args: List[AST.Argument], types: Array[Type], body: AST.Node): Unit = {
    bodies.bindParameters(context, args.toArray, types, body)
  }
  private[typing] def prepareMethodContextOf(method: MethodDefinition, args: List[AST.Argument], block: AST.BlockExpression): LocalContext = {
    bodies.prepareMethodContext(method, args.toArray, block)
  }

  /** A method's arguments with their defaults, owned by the method (for [[MethodBodyHost]]). */
  private[typing] def argumentsWithDefaultsOfMethod(method: MethodDefinition, args: List[AST.Argument], types: Array[Type], context: LocalContext): Array[TypedAST.MethodArgument] =
    buildArgumentsWithDefaults(args, types, context.recordUsage, DefaultOwner(method.name, method.modifier, method.typeParameters))
  private[typing] def argumentsWithDefaultsOfConstructor(constructor: ConstructorDefinition, args: List[AST.Argument], context: LocalContext): Array[TypedAST.MethodArgument] =
    buildArgumentsWithDefaults(args, constructor.getArgs, context.recordUsage, constructorDefaultOwner(constructor))
  private[typing] def argumentsWithDefaultsOfExtension(staticMethod: MethodDefinition, args: List[AST.Argument], context: LocalContext): Array[TypedAST.MethodArgument] =
    buildArgumentsWithDefaults(args, staticMethod.arguments, context.recordUsage, extensionDefaultOwner(staticMethod))

  def processMethodLikeBody(
    method: MethodDefinition,
    args: List[AST.Argument],
    block: AST.BlockExpression,
    requires: List[AST.Expression] = Nil,
    ensures: List[AST.Expression] = Nil
  ): Unit = {
    bodies.processMethodLikeBody(method, args.toArray, block, requires.toArray, ensures.toArray)
  }

  private[typing] def inheritedHistorySources(definition: ClassDefinition): List[AST.Expression] = {
    clauses.inheritedHistorySources(definition).toList
  }

  /** W0026: a clause that `--contracts runtime` does not enforce. Never silent. */
  private[typing] def warnNotGuarded(method: MethodDefinition, at: AST.Node, why: String): Unit = {
    clauses.warnNotGuarded(method, at, why)
  }

  /**
   * The body keeps `context`'s frame and becomes the private method `name$body`. The method itself
   * gets a new frame with the same parameters in the same slots, and the guard as its body.
   */
  private[typing] def splitIntoBodyAndGuard(
    method: MethodDefinition,
    args: List[AST.Argument],
    block: AST.BlockExpression,
    requires: List[AST.Expression],
    ensures: List[AST.Expression],
    body: StatementBlock,
    context: LocalContext
  ): Unit = {
    clauses.splitIntoBodyAndGuard(method, args.toArray, block, requires.toArray, ensures.toArray, body, context)
  }

  /**
   * `--contracts runtime` (RFC #2557, design 7.4): each `requires` clause becomes a guard at the
   * top of the body, `if !(clause) throw new ContractViolation("...")`. A violation is the caller's
   * fault, so it is thrown before any of the body runs. With any other mode the body is unchanged,
   * so a program compiled without the flag is byte-for-byte what it was.
   */
  private[typing] def withRequiresGuards(
    method: MethodDefinition,
    sources: List[AST.Expression],
    body: ActionStatement,
    args: List[AST.Argument],
    context: LocalContext
  ): ActionStatement = {
    clauses.withRequiresGuards(method, sources.toArray, body, args.toArray, context)
  }

  private def valueOf(term: Term): Term = {
    val stringType = bodyContext.load("java.lang.String")
    val boxed = if (term.isBasicType) Boxing.boxing(bodyContext.table, term) else term
    val arg: Term = new AsInstanceOf(boxed, bodyContext.rootClass)
    new CallStatic(stringType, stringType.findMethod("valueOf", Array[Term](arg))(0), Array[Term](arg))
  }

  private def concat(left: Term, right: Term): Term = {
    val stringType = bodyContext.load("java.lang.String")
    new Call(left, stringType.findMethod("concat", Array[Term](right))(0), Array[Term](right))
  }

  /**
   * An abstract or interface method has no body, but a parameter may still declare a default
   * (#2638): the default is a method of the declaring class, so a call that omits the argument
   * works through a receiver typed as the declaring class or interface. A call through a
   * subclass that overrides without a default still needs the argument, as for a concrete method.
   */
  def processBodilessDefaults(method: MethodDefinition, args: List[AST.Argument]): Unit = {
    bodies.processBodilessDefaults(method, args.toArray)
  }

  /**
   * The clauses of a method with no body: an interface method or an `abstract def` (RFC #2557,
   * #2577). They are typed in a context holding only the parameters and the object, the same
   * scopes a concrete method's clauses see, and kept on the method so the purity pass checks
   * them too. Nothing else about the method changes: it still has no body or frame.
   */
  def processBodilessContracts(
    method: MethodDefinition,
    args: List[AST.Argument],
    requires: List[AST.Expression],
    ensures: List[AST.Expression]
  ): Unit = {
    clauses.processBodilessContracts(method, args.toArray, requires.toArray, ensures.toArray)
  }

  /**
   * Types contract clauses as Boolean expressions in `context`, marked with `scope` so that
   * `old(e)` and `result` resolve only where they are allowed (RFC #2557). A clause that fails
   * to type is reported and dropped. With `--contracts off` a clause is an error (E0105)
   * instead of being ignored, and nothing is typed.
   */
  private[typing] def typeContractClauses(
    clauses: List[AST.Expression],
    context: LocalContext,
    scope: ContractScope
  ): Seq[Term] = {
    this.clauses.typeContractClauses(clauses.toArray, context, scope).toSeq
  }

  /**
   * The `invariant` and `history` clauses of a type body (RFC #2557), typed in a context that
   * has `this`, so a bare field name is a field of the object. A `history` also sees `old(e)`
   * for the earlier state. With contracts off, each clause is E0105 instead.
   */
  def processTypeContracts(
    definition: ClassDefinition,
    invariants: List[AST.Expression],
    histories: List[AST.Expression]
  ): Unit = {
    clauses.processTypeContracts(definition, invariants.toArray, histories.toArray)
  }

  /** `ensures`: the parameters, the object, `old(e)`, and `result` unless the method is `void`. */
  private[typing] def typePostconditions(method: MethodDefinition, clauses: List[AST.Expression], context: LocalContext): Seq[Term] = {
    this.clauses.typePostconditions(method, clauses.toArray, context).toSeq
  }

  /**
   * Reports MISSING_RETURN when a value-returning method body can complete
   * normally without returning. Onion block bodies use an explicit `return`
   * (the `= expr` form is the expression body); a body that neither returns on
   * every path nor throws silently yields the JVM default (0 / null), so we
   * reject it. [[definitelyReturns]] is conservative (true only when certain),
   * so a method that really does return on all paths is never rejected.
   */
  private def checkMissingReturn(returnType: Type, translated: ActionStatement, name: String, at: AST.Node): Unit =
    if (returnType != BasicType.VOID && !returnType.isBottomType && !definitelyReturns(translated))
      bodyContext.report(MISSING_RETURN, at, name, returnType, lastValueLine(returnType, translated))

  /**
   * The line of the body's last statement when it is an expression whose value fits the
   * declared return type (#3605): the author expected it to be returned, as a lambda's
   * last expression is. `null` (no hint) otherwise.
   */
  private def lastValueLine(returnType: Type, body: ActionStatement): Integer =
    val last = body match
      case b: StatementBlock => b.statements.lastOption
      case s => Some(s)
    last match
      case Some(e: ExpressionActionStatement)
          if e.term.`type` != null && e.term.`type` != BasicType.VOID &&
             TypeRules.isAssignable(returnType, e.term.`type`) && e.location != null =>
        Integer.valueOf(e.location.line)
      case _ => null

  private def definitelyReturns(stmt: ActionStatement): Boolean = StatementReachability.definitelyReturns(stmt)

  def prepareConstructorContext(constructor: ConstructorDefinition, args: List[AST.Argument], block: AST.Node): LocalContext = {
    bodies.prepareConstructorContext(constructor, args.toArray, block)
  }

  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit = {
    constructorBodies.processConstructorDeclaration(node)
  }

  def finishConstructorBody(
    constructor: ConstructorDefinition,
    initializer: Super,
    block: AST.BlockExpression,
    context: LocalContext,
    primaryAssignments: Int = 0
  ): Unit = {
    bodies.finishConstructorBody(constructor, initializer, block, context, primaryAssignments)
  }

  /** `if !(clause) throw new ContractViolation("Class.method() <what> failed: invariant <clause>")`. */
  private[typing] def invariantGuard(classType: ClassType, methodName: String, clause: Term, source: AST.Expression, what: String): ActionStatement = {
    clauses.invariantGuard(classType, methodName, clause, source, what)
  }

  def reportConstructorOnly(context: LocalContext): Unit =
    reportUnused(context)

  def processExtensionMethodBody(
    extMethod: ExtensionMethodDefinition,
    staticMethod: MethodDefinition,
    node: AST.MethodDeclaration,
    receiverType: Type
  ): Unit = {
    val context = prepareExtensionContext(staticMethod, node, receiverType)
    // An extension method's clauses see the receiver as `this` and the parameters, as a
    // class method's do (#2577); before, they were parsed and then dropped.
    if (node.requires.nonEmpty) staticMethod.preconditions = typeContractClauses(node.requires, context, ContractScope.Pre)
    val triesBefore = bodyContext.tryCount
    val extTranslated = translate(node.block, context)
    staticMethod.mayContainTry = bodyContext.tryCount != triesBefore
    checkMissingReturn(staticMethod.returnType, extTranslated, staticMethod.name, node.block)
    if (node.ensures.nonEmpty) staticMethod.postconditions = typePostconditions(staticMethod, node.ensures, context)
    val translatedBlock = addReturnNode(withPrologue(context, extTranslated), staticMethod.returnType)
    staticMethod.setBlock(translatedBlock)
    staticMethod.setFrame(context.getContextFrame)
    extMethod.setBlock(translatedBlock)
    extMethod.setFrame(context.getContextFrame)
    reportUnused(context)
  }

  def processExtensionMethodDeclaration(
    node: AST.MethodDeclaration,
    receiverType: Type,
    definition: ClassDefinition
  ): Unit = {
    bodies.processExtensionMethodDeclaration(node, receiverType, definition)
  }

  private def prepareMethodContext(
    method: MethodDefinition,
    args: List[AST.Argument],
    block: AST.BlockExpression
  ): LocalContext = {
    val context = new LocalContext
    if (method.modifier & AST.M_STATIC) != 0 then
      context.setStatic(true)
    context.setMethod(method)
    val arguments = method.arguments
    markCapturedVariables(context, args, block)
    bindParameters(context, args, arguments, block)
    predefinedDefaults.get(method) match
      case Some((withDefaults, used)) =>
        used.foreach(context.recordUsage)
        method.setArgumentsWithDefaults(withDefaults)
      case None =>
        method.setArgumentsWithDefaults(
          buildArgumentsWithDefaults(args, arguments, context.recordUsage, DefaultOwner(method.name, method.modifier, method.typeParameters)))
    context
  }

  /** Methods whose defaults were typed ahead of the bodies, with the parameter names those defaults read. */
  private[typing] val predefinedDefaults = scala.collection.mutable.HashMap.empty[MethodDefinition, (Array[TypedAST.MethodArgument], Set[String])]

  /**
   * Types a method's defaults before any body of its class is typed, so a call written above the
   * method (`def run() = g()` ... `def g(n: Int = 5)`) already sees them (#2637).
   */
  def predefineDefaults(method: MethodDefinition, args: List[AST.Argument]): Unit = {
    defaults.predefineDefaults(method, args.toArray)
  }

  private[typing] val predefinedConstructorDefaults = scala.collection.mutable.HashMap.empty[ConstructorDefinition, (Array[TypedAST.MethodArgument], Set[String])]

  private def constructorDefaultOwner(constructor: ConstructorDefinition): DefaultOwner =
    DefaultOwner("init", constructor.modifier | AST.M_STATIC, Array())

  /**
   * Types a constructor's defaults before any body of its class is typed, so a delegation
   * written above it (`def this() : this(z = 1)` with the primary `(z: Int, w: Int = 2)`)
   * already sees them, as [[predefineDefaults]] does for methods.
   */
  def predefineConstructorDefaults(constructor: ConstructorDefinition, args: List[AST.Argument]): Unit = {
    defaults.predefineConstructorDefaults(constructor, args.toArray)
  }

  private def prepareExtensionContext(
    staticMethod: MethodDefinition,
    node: AST.MethodDeclaration,
    receiverType: Type
  ): LocalContext = {
    val context = new LocalContext
    context.setStatic(true)
    context.setMethod(staticMethod)

    val extArgs = receiverArgument(node, receiverType) :: node.args
    markCapturedVariables(context, extArgs, node.block)
    // `this`/`self` can never be reassigned, so bind it immutable like any val --
    // the 2-arg `add` defaults to isMutable = true, which would otherwise route a
    // null check on a nullable `self` (extension T? { ... }) into the mutable-var
    // narrowing path, whose flow-sensitive result the guard-clause early-return
    // narrowing in BlockElementLowering never consults.
    context.add("this", receiverType, isMutable = false)

    val arguments = staticMethod.arguments
    val assigned = if (node.block == null) node.args.map(_.name).toSet else bodyContext.assignedNames(node.block)
    context.setReassignedNames(assigned)
    context.addClosureAssignedNames(CapturedVariableScanner.assignedInClosures(node.block, bodyContext.assignedNames))
    val shared = CapturedVariableScanner.sharedParameters(node.args.map(_.name), node.block, assigned)
    context.markAsBoxed(shared)
    for ((arg, i) <- node.args.zipWithIndex) {
      if shared.contains(arg.name) then context.add(arg.name + "#arg", arguments(i + 1), isMutable = false)
      else context.add(arg.name, arguments(i + 1), isMutable = assigned.contains(arg.name))
    }
    addSharedParameterCopies(context, node.args, arguments.tail, shared)

    predefinedDefaults.get(staticMethod) match
      case Some((withDefaults, used)) =>
        used.foreach(context.recordUsage)
        staticMethod.setArgumentsWithDefaults(withDefaults)
      case None =>
        staticMethod.setArgumentsWithDefaults(
          buildArgumentsWithDefaults(extArgs, arguments, context.recordUsage, extensionDefaultOwner(staticMethod)))
    context
  }

  private def extensionDefaultOwner(staticMethod: MethodDefinition): DefaultOwner =
    DefaultOwner(staticMethod.name, staticMethod.modifier, staticMethod.typeParameters, staticMethod.classType.asInstanceOf[ClassDefinition])

  /** Types an extension method's defaults before any body is typed, as [[predefineDefaults]] does for a method (#2653). */
  def predefineExtensionDefaults(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit = {
    defaults.predefineExtensionDefaults(node, receiverType, definition)
  }

  /** Names an extension method's backing static method (`this`, then the parameters) before
   *  any body is typed, so a named call above the `extension` block resolves (#3248). */
  def predefineExtensionParameterNames(node: AST.MethodDeclaration): Unit = {
    defaults.predefineExtensionParameterNames(node)
  }

  private[typing] def findStaticExtensionMethod(
    definition: ClassDefinition,
    node: AST.MethodDeclaration,
    extMethod: ExtensionMethodDefinition,
    receiverType: Type
  ): MethodDefinition = {
    defaults.findStaticExtensionMethod(definition, node, extMethod, receiverType)
  }

  private def receiverArgument(node: AST.MethodDeclaration, receiverType: Type): AST.Argument =
    AST.Argument(
      node.location,
      "this",
      AST.TypeNode(node.location, AST.ReferenceType(receiverType.name, true), false)
    )

  private def bindParameters(context: LocalContext, args: List[AST.Argument], types: Array[Type], body: AST.Node): Unit = {
    // Parameters never assigned in the body behave like vals, so smart
    // casts (is / null checks) can narrow them
    val assigned =
      if (body == null) args.map(_.name).toSet
      else bodyContext.assignedNames(body)
    // Share the reassigned-name set with local `var` declarations so a var
    // never reassigned in this body can be smart-cast (issue #273).
    context.setReassignedNames(assigned)
    context.addClosureAssignedNames(CapturedVariableScanner.assignedInClosures(body, bodyContext.assignedNames))
    val shared = CapturedVariableScanner.sharedParameters(args.map(_.name), body, assigned)
    context.markAsBoxed(shared)
    var i = 0
    args.foreach { arg =>
      addParameter(context, arg, types(i), assigned, shared)
      i += 1
    }
    addSharedParameterCopies(context, args, types, shared)
  }

  /**
   * Parameters that a closure captures while the body also assigns them. The closure and the
   * method must see one variable, so these live in a box (issue #2335), like a captured `var`.
   */
  private def addParameter(
    context: LocalContext,
    arg: AST.Argument,
    tp: Type,
    assigned: Set[String],
    shared: Set[String]
  ): Unit =
    if shared.contains(arg.name) then
      // The argument slot stays under a name no source can spell; the boxed copy below takes the real name.
      context.add(arg.name + "#arg", tp, isMutable = false)
    else
      context.add(arg.name, tp, isMutable = assigned.contains(arg.name))
    context.recordDeclaration(arg.name, arg.location, isParameter = true)

  /** Declares the boxed local for each shared parameter and records the statements that fill it. */
  private def addSharedParameterCopies(
    context: LocalContext,
    args: List[AST.Argument],
    types: Array[Type],
    shared: Set[String]
  ): Unit =
    args.zipWithIndex.foreach { case (arg, i) =>
      if shared.contains(arg.name) then
        val from = context.lookupOnlyCurrentScope(arg.name + "#arg")
        val index = context.add(arg.name, types(i), isMutable = true)
        context.addParameterPrologue(
          new ExpressionActionStatement(
            new SetLocal(arg.location, 0, index, types(i), new RefLocal(arg.location, 0, from.index, types(i)))))
    }

  private def withPrologue(context: LocalContext, body: ActionStatement): ActionStatement =
    val prologue = context.parameterPrologue
    if prologue.isEmpty then body else new StatementBlock(prologue :+ body*)

  private def markCapturedVariables(context: LocalContext, args: List[AST.Argument], block: AST.BlockExpression): Unit = {
    val paramNames = args.map(_.name).toSet
    val capturedVars = CapturedVariableScanner.scan(block, paramNames)
    context.markAsBoxed(capturedVars)
  }

  /** What a default argument's synthesized method copies from its callee: the name it is derived from, the modifiers (access and static-ness), and the method's type parameters. */
  private final case class DefaultOwner(name: String, modifier: Int, typeParameters: Array[TypeParameter], cls: ClassDefinition = null)

  /**
   * The callee's arguments, each with its default, if any. A default is not spliced into
   * the call site, where `this` is the caller and the callee's parameters do not exist
   * (#2358, #2375): it becomes the body of a method of the callee's own class that takes
   * the parameters before it, so it is typed exactly as the callee's body would see it,
   * minus the parameters not yet bound. A call that omits the argument calls that method
   * on the same receiver (see `DefaultArgument`). A constructor's defaults are static,
   * since no object exists yet.
   */
  private def buildArgumentsWithDefaults(
    args: List[AST.Argument],
    types: Array[Type],
    recordUsage: String => Unit,
    owner: DefaultOwner
  ): Array[TypedAST.MethodArgument] = {
    defaults.buildArgumentsWithDefaults(args.toArray, types, n => recordUsage(n), owner.name, owner.modifier, owner.typeParameters, owner.cls)
  }

  private def reportUnused(context: LocalContext): Unit =
    typing.reportUnusedVariables(context)

}
