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
  private def defaultsInOnion: ParameterDefaults = if (defaults == null || StandIns.forced) null else defaults
  private lazy val bodies: MethodBodies = MethodBodies.create(host)
  private def bodiesInOnion: MethodBodies = if (bodies == null || StandIns.forced) null else bodies
  private lazy val clauses: ContractClauseTyping = ContractClauseTyping.create(host)
  private def clausesInOnion: ContractClauseTyping = if (clauses == null || StandIns.forced) null else clauses

  /** Parameter binding for [[MethodBodyHost]]: the Onion version when there is one. */
  private[typing] def bindParametersOf(context: LocalContext, args: List[AST.Argument], types: Array[Type], body: AST.Node): Unit = {
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.bindParameters(context, args.toArray, types, body) else bindParameters(context, args, types, body)
  }
  private[typing] def prepareMethodContextOf(method: MethodDefinition, args: List[AST.Argument], block: AST.BlockExpression): LocalContext = {
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.prepareMethodContext(method, args.toArray, block) else prepareMethodContext(method, args, block)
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
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.processMethodLikeBody(method, args.toArray, block, requires.toArray, ensures.toArray)
    else standInProcessMethodLikeBody(method, args, block, requires, ensures)
  }

  private def standInProcessMethodLikeBody(
    method: MethodDefinition,
    args: List[AST.Argument],
    block: AST.BlockExpression,
    requires: List[AST.Expression],
    ensures: List[AST.Expression]
  ): Unit = {
    val context = prepareMethodContext(method, args, block)
    // Preconditions see the parameters and the object, before the body runs.
    if (requires.nonEmpty) {
      method.preconditions = typeContractClauses(requires, context, ContractScope.Pre)
      method.contractRequiresText = requires.flatMap(onion.compiler.contracts.ContractText.write)
    }
    val triesBefore = bodyContext.tryCount
    val translated = translate(block, context)
    method.mayContainTry = bodyContext.tryCount != triesBefore
    checkMissingReturn(method.returnType, translated, method.name, block)
    // Postconditions are typed in the same context once the body is, with `result` bound.
    if (ensures.nonEmpty) {
      method.postconditions = typePostconditions(method, ensures, context)
      method.contractEnsuresText = ensures.flatMap(onion.compiler.contracts.ContractText.write)
      method.assertsResult = ensures.exists { case AST.Id(_, "result") => true; case _ => false }
    }
    // `@Trusted` (RFC #2557): the contract is relied on and not verified. Every use is listed, because
    // each is a claim that nothing checked.
    if (method.annotations.contains("Trusted") && (requires.nonEmpty || ensures.nonEmpty))
      bodyContext.warningReporter.report(WarningCategory.ContractTrusted, block.location,
        onion.compiler.toolbox.Message("warning.W0027", method.name))
    val definition = method.classType match { case d: ClassDefinition => Some(d); case _ => None }
    val classClauses = definition.exists(d => d.invariantSources.nonEmpty || d.historySources.nonEmpty || inheritedHistorySources(d).nonEmpty)
    // A public instance method of a class with an `invariant` or a `history` is a place where it must
    // hold, so it is guarded too (RFC #2557, design 7.4). A constructor is not a method here.
    val isStatic = (method.modifier & AST.M_STATIC) != 0
    val needsGuard = ensures.nonEmpty || (classClauses && !isStatic && (method.modifier & AST.M_PUBLIC) != 0)
    val refusal = EnsuresGuardSupport.refusal(method, ensures)
    val splitGuards = bodyContext.contractMode == ContractMode.Runtime && needsGuard &&
      (ensures.isEmpty || method.postconditions.size == ensures.size) && refusal.isEmpty
    if (bodyContext.contractMode == ContractMode.Runtime && needsGuard && !splitGuards)
      warnNotGuarded(method, block, refusal.getOrElse(onion.compiler.toolbox.Message("warning.W0026.untyped")))
    // With an `ensures` the body moves to `m$body` and `m` becomes the guard; otherwise a `requires`
    // is guarded in place at the top of the body.
    val guarded = if (splitGuards) translated else withRequiresGuards(method, requires, translated, args, context)
    val translatedBlock = addReturnNode(withPrologue(context, guarded), method.returnType)
    if (splitGuards) splitIntoBodyAndGuard(method, args, block, requires, ensures, translatedBlock, context)
    else {
      method.setBlock(translatedBlock)
      method.setFrame(context.getContextFrame)
    }
    reportUnused(context)
  }

  /** The `history` clauses of the classes `definition` extends, nearest first, each with its term
   *  as typed in the class that declares it (#2731). A generic superclass is reached through its
   *  applied type (`extends Base[String]`), so the walk unwraps it to the definition. */
  private def inheritedHistories(definition: ClassDefinition): List[(AST.Expression, Term)] = {
    def declared(t: ClassType): ClassDefinition = t match {
      case d: ClassDefinition => d
      case a: AppliedClassType => declared(a.raw)
      case _ => null
    }
    val supers = Iterator.iterate(declared(definition.superClass))(d => declared(d.superClass)).takeWhile(_ != null).toList
    // An interface's `history` binds every implementation (#2735): the interfaces of this
    // class and of its superclasses, and the interfaces they extend.
    def interfacesOf(d: ClassDefinition, seen: Set[ClassDefinition]): List[ClassDefinition] =
      d.interfaces.toList.map(declared).filter(i => i != null && !seen.contains(i)).flatMap(i => i :: interfacesOf(i, seen + i))
    val ifaces = (definition :: supers).flatMap(d => interfacesOf(d, Set(d))).distinct
    (supers ++ ifaces).distinct.flatMap(d => d.historySources.zip(d.histories))
  }

  private[typing] def inheritedHistorySources(definition: ClassDefinition): List[AST.Expression] = {
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.inheritedHistorySources(definition).toList else inheritedHistories(definition).map(_._1)
  }

  /** The fields a clause's term reads, by declaring class and name. */
  private def fieldsRead(term: Term): Set[(String, String)] = {
    val named = Set.newBuilder[(String, String)]
    TermWalk.exists(term, intoClosures = true) {
      case r: RefField if r.field.affiliation != null => named += ((r.field.affiliation.name, r.field.name)); false
      case _ => false
    }
    named.result()
  }

  /** W0026: a clause that `--contracts runtime` does not enforce. Never silent. */
  private[typing] def warnNotGuarded(method: MethodDefinition, at: AST.Node, why: String): Unit = {
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.warnNotGuarded(method, at, why) else standInWarnNotGuarded(method, at, why)
  }

  private def standInWarnNotGuarded(method: MethodDefinition, at: AST.Node, why: String): Unit =
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.report(WarningCategory.ContractNotEnforced, at.location,
      onion.compiler.toolbox.Message("warning.W0026", method.name, why))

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
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.splitIntoBodyAndGuard(method, args.toArray, block, requires.toArray, ensures.toArray, body, context)
    else standInSplitIntoBodyAndGuard(method, args, block, requires, ensures, body, context)
  }

  private def standInSplitIntoBodyAndGuard(
    method: MethodDefinition,
    args: List[AST.Argument],
    block: AST.BlockExpression,
    requires: List[AST.Expression],
    ensures: List[AST.Expression],
    body: StatementBlock,
    context: LocalContext
  ): Unit = {
    val classType = method.classType
    val isStatic = (method.modifier & AST.M_STATIC) != 0
    val bodyMethod = new MethodDefinition(method.location, AST.M_PRIVATE | (if (isStatic) AST.M_STATIC else 0), classType, method.name + "$body",
      method.arguments, method.returnType, body, method.typeParameters, method.throwsTypes, method.isVararg)
    bodyMethod.mayContainTry = method.mayContainTry
    bodyMethod.setFrame(context.getContextFrame)
    bodyMethod.setArgumentsWithDefaults(method.argumentsWithDefaults)
    classType.asInstanceOf[ClassDefinition].add(bodyMethod)

    // The guard: a fresh context with the same parameters, so `requires` and `ensures` are typed over
    // its own frame (and `result` gets a slot of its own).
    val gctx = prepareMethodContext(method, args, block)
    val void = method.returnType == BasicType.VOID
    val argTerms: Array[Term] = args.map { a =>
      val b = gctx.lookup(a.name)
      new RefLocal(b.frameIndex, b.index, b.tp): Term
    }.toArray
    // A static method calls its body statically; there is no object, so no `this` to pass.
    val call: Term =
      if (isStatic) new CallStatic(method.location, classType, bodyMethod, argTerms)
      else new Call(method.location, new This(method.location, classType), bodyMethod, argTerms)
    val saves = scala.collection.mutable.ArrayBuffer.empty[(Int, Term)]
    val requiresTerms = if (requires.nonEmpty) typeContractClauses(requires, gctx, ContractScope.Pre) else Nil
    gctx.oldSaves = Some(saves)
    val (resultSlot, ensuresTerms) =
      if (void) (-1, typeContractClauses(ensures, gctx, ContractScope.Post))
      else gctx.openScope {
        val slot = gctx.add("result", method.returnType, false)
        (slot, typeContractClauses(ensures, gctx, ContractScope.Post))
      }
    val strings = bodyContext.load("java.lang.String")
    val violation = bodyContext.load("onion.ContractViolation")
    val ctor = violation.findConstructor(Array[Term](new StringValue(null, "", strings)))
    def guard(clause: Term, source: AST.Expression, what: String): ActionStatement = {
      val keyword = if (what == "precondition") "requires" else if (what == "postcondition") "ensures" else if (what.startsWith("invariant")) "invariant" else "history"
      val message = s"${classType.name}.${method.name}() $what failed: $keyword ${onion.compiler.contracts.ExpressionText.of(source)}"
      val values = if (what == "precondition") parameterValues(source, args, gctx, clause.location) else Nil
      val text = values.foldLeft[Term](new StringValue(clause.location, message, strings)) {
        case (acc, (name, value)) => concat(concat(acc, new StringValue(clause.location, s"    $name = ", strings)), value)
      }
      val fail = new Throw(clause.location, new NewObject(clause.location, ctor(0), Array[Term](text)))
      new IfStatement(clause.location, new UnaryTerm(clause.location, UnaryTerm.Kind.NOT, BasicType.BOOLEAN, clause), fail, null)
    }
    val definition = classType.asInstanceOf[ClassDefinition]
    // The class's `invariant`: no local in a typed clause, so the clauses typed once are shared. The
    // `history` is typed again over this frame, because its `old(field)` is saved at entry. That is
    // done before `saved` is built, since typing it adds to the saves.
    // A class's `invariant` and `history` speak about an object, so a static method has neither.
    val invariantTerms = if (isStatic) Seq.empty else definition.invariants.zip(definition.invariantSources)
    // Its names are the object's fields, so a parameter with a field's name is hidden from it (#2633).
    val historyTerms = if (isStatic) Nil else
      gctx.withHidden(args.map(_.name).toSet)(typeContractClauses(definition.historySources, gctx, ContractScope.History))
    // A superclass's `history` binds its subclasses too (#2731). It was written against the
    // superclass, so it is typed again here and kept only when it reads the same fields there.
    // It is left out when it cannot be read from here (a private field: a subclass method cannot
    // write what it cannot name), or when a field of this class shadows one it reads (its names
    // then mean this class's field, which the clause is not about).
    val inheritedTerms: Seq[ActionStatement] = if (isStatic) Nil else inheritedHistories(definition).flatMap { case (s, declaredTerm) =>
      val start = bodyContext.problemCount
      val savesStart = saves.length
      val terms = gctx.withHidden(args.map(_.name).toSet)(typeContractClauses(List(s), gctx, ContractScope.History))
      // A clause that is left out must not leave its `old(..)` saves behind: they run at entry.
      def dropSaves(): Unit = saves.remove(savesStart, saves.length - savesStart)
      if (bodyContext.problemCount != start) { bodyContext.dropProblemsSince(start); dropSaves(); Nil }
      else if (terms.exists(t => fieldsRead(t) != fieldsRead(declaredTerm))) { dropSaves(); Nil }
      // A clause that calls this very method (`x() >= old(x())` guarding `x`) would run its own guard
      // again and again; the method it observes through is left unguarded by it (#2735).
      else if (terms.exists(t => TermWalk.exists(t, intoClosures = true) {
        case c: Call => c.method.name == method.name && c.method.arguments.length == method.arguments.length
        case _ => false
      })) { dropSaves(); Nil }
      else terms.map(t => guard(t, s, "history"))
    }
    val pre: Seq[ActionStatement] = requiresTerms.zip(requires).map { case (t, s) => guard(t, s, "precondition") } ++
      invariantTerms.map { case (t, s) => guard(t, s, "invariant (on entry)") }
    val ensuresGuards: Seq[ActionStatement] = ensuresTerms.zip(ensures).map { case (t, s) => guard(t, s, "postcondition") }
    if (ensuresGuards.nonEmpty && !isStatic)
      definition.ensuresGuards((method.name, method.location)) = ensuresGuards.map(_.asInstanceOf[IfStatement])
    val post: Seq[ActionStatement] = ensuresGuards ++
      invariantTerms.map { case (t, s) => guard(t, s, "invariant (on exit)") } ++
      historyTerms.zip(if (isStatic) Nil else definition.historySources).map { case (t, s) =>
        val g = guard(t, s, "history")
        definition.historyGuards((method.name, onion.compiler.contracts.ExpressionText.of(s))) = g.asInstanceOf[IfStatement]
        g
      } ++ inheritedTerms
    // `old(e)` is e on entry: assigned after `requires` holds and before the body runs.
    val saved: Seq[ActionStatement] = saves.toSeq.map { case (slot, term) =>
      new ExpressionActionStatement(term.location, new SetLocal(0, slot, term.`type`, term))
    }
    val statements: Seq[ActionStatement] =
      if (void) pre ++ saved ++ Seq(new ExpressionActionStatement(method.location, call)) ++ post :+ new Return(method.location, null)
      else pre ++ saved ++ Seq(new ExpressionActionStatement(method.location, new SetLocal(0, resultSlot, method.returnType, call))) ++ post :+
        new Return(method.location, new RefLocal(0, resultSlot, method.returnType))
    method.setBlock(new StatementBlock(method.location, statements*))
    method.setFrame(gctx.getContextFrame)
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
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.withRequiresGuards(method, sources.toArray, body, args.toArray, context)
    else standInWithRequiresGuards(method, sources, body, args, context)
  }

  private def standInWithRequiresGuards(
    method: MethodDefinition,
    sources: List[AST.Expression],
    body: ActionStatement,
    args: List[AST.Argument],
    context: LocalContext
  ): ActionStatement =
    if (bodyContext.contractMode != ContractMode.Runtime || method.preconditions.isEmpty) body
    else {
      val stringType = bodyContext.load("java.lang.String")
      val violation = bodyContext.load("onion.ContractViolation")
      val ctor = violation.findConstructor(Array[Term](new StringValue(null, "", stringType)))
      val guards: Seq[ActionStatement] = method.preconditions.zip(sources).map { case (clause, source) =>
        // a top-level function lives in the script's synthesized class, whose name the reader never wrote (#3613)
        val owner = if (bodyContext.topLevelClass.exists(_ eq method.classType)) "" else s"${method.classType.name}."
        val message = s"${owner}${method.name}() precondition failed: requires ${onion.compiler.contracts.ExpressionText.of(source)}"
        // the values of the parameters the clause names, as the design's example shows (`x = 5`, #3613)
        val text = parameterValues(source, args, context, clause.location).foldLeft[Term](new StringValue(clause.location, message, stringType)) {
          case (acc, (name, value)) => concat(concat(acc, new StringValue(clause.location, s"    $name = ", stringType)), value)
        }
        val fail = new Throw(clause.location, new NewObject(clause.location, ctor(0), Array[Term](text)))
        new IfStatement(clause.location, new UnaryTerm(clause.location, UnaryTerm.Kind.NOT, BasicType.BOOLEAN, clause), fail, null)
      }
      new StatementBlock(body.location, (guards :+ body)*)
    }

  /** The parameters `clause` names, in declaration order, each read as `String.valueOf(p)`. */
  private def parameterValues(clause: AST.Expression, args: List[AST.Argument], context: LocalContext, location: Location): List[(String, Term)] = {
    val named = scala.collection.mutable.Set[String]()
    def walk(n: Any): Unit = n match {
      case AST.Id(_, name) => named += name
      case p: Product => p.productIterator.foreach(walk)
      case it: Iterable[?] => it.foreach(walk)
      case _ =>
    }
    walk(clause)
    args.filter(a => named(a.name)).flatMap { a =>
      typed(AST.Id(location, a.name), context, null).map(t => (a.name, valueOf(t)))
    }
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
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.processBodilessDefaults(method, args.toArray) else standInProcessBodilessDefaults(method, args)
  }

  private def standInProcessBodilessDefaults(method: MethodDefinition, args: List[AST.Argument]): Unit =
    if args.exists(_.defaultValue != null) && !predefinedDefaults.contains(method) then
      val context = new LocalContext
      if (method.modifier & AST.M_STATIC) != 0 then context.setStatic(true)
      context.setMethod(method)
      bindParameters(context, args, method.arguments, null)
      method.setArgumentsWithDefaults(
        buildArgumentsWithDefaults(args, method.arguments, context.recordUsage, DefaultOwner(method.name, method.modifier, method.typeParameters)))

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
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.processBodilessContracts(method, args.toArray, requires.toArray, ensures.toArray)
    else standInProcessBodilessContracts(method, args, requires, ensures)
  }

  private def standInProcessBodilessContracts(
    method: MethodDefinition,
    args: List[AST.Argument],
    requires: List[AST.Expression],
    ensures: List[AST.Expression]
  ): Unit = {
    val context = new LocalContext
    if (method.modifier & AST.M_STATIC) != 0 then context.setStatic(true)
    context.setMethod(method)
    bindParameters(context, args, method.arguments, null)
    if (requires.nonEmpty) method.preconditions = typeContractClauses(requires, context, ContractScope.Pre)
    if (ensures.nonEmpty) {
      method.postconditions = typePostconditions(method, ensures, context)
      method.assertsResult = ensures.exists { case AST.Id(_, "result") => true; case _ => false }
    }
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
    scope: ContractScope,
    keyword: String = null
  ): Seq[Term] = {
    val onionPart = clausesInOnion
    if (onionPart != null && keyword == null) onionPart.typeContractClauses(clauses.toArray, context, scope).toSeq
    else standInTypeContractClauses(clauses, context, scope, keyword)
  }

  private def standInTypeContractClauses(
    clauses: List[AST.Expression],
    context: LocalContext,
    scope: ContractScope,
    keyword: String
  ): Seq[Term] = {
    val word = if (keyword != null) keyword else scope match {
      case ContractScope.Pre       => "requires"
      case ContractScope.Post      => "ensures"
      case ContractScope.Invariant => "invariant"
      case ContractScope.History   => "history"
    }
    if (bodyContext.contractMode == ContractMode.Off) {
      clauses.foreach(c => bodyContext.report(CONTRACTS_NOT_ENABLED, c, word))
      Nil
    } else {
      val saved = context.contractScope
      context.contractScope = Some(scope)
      try clauses.flatMap {
        case c: AST.NullLiteral =>
          // `requires null` is rejected while typing against Boolean, with cast advice; no cast
          // makes `null` a condition, so it gets the clause hint too (#2605).
          bodyContext.report(INCOMPATIBLE_TYPE, c, BasicType.BOOLEAN, NullType.NULL, SemanticErrorReporter.ContractClauseHint(word))
          None
        case c =>
        typed(c, context, BasicType.BOOLEAN).flatMap { t =>
          if (isCondition(t.`type`)) Option(processAssignable(c, BasicType.BOOLEAN, t)).map { term =>
            typing.contractClauseSources.put(term, c)
            term
          }
          else {
            // Not a condition at all (`requires x` with `x: Int`): say what a clause is,
            // rather than "consider a cast" (#2605).
            bodyContext.report(INCOMPATIBLE_TYPE, c, BasicType.BOOLEAN, t.`type`, SemanticErrorReporter.ContractClauseHint(word))
            None
          }
        }
      } finally context.contractScope = saved
    }
  }

  /**
   * Whether a clause's type can be a condition: `Boolean`, a boxed `java.lang.Boolean`, either
   * one nullable (which then gets the null-safety error), or a type that never completes.
   * Anything else goes to the contract-clause hint.
   */
  private def isCondition(tpe: Type): Boolean = {
    val inner = tpe match {
      case n: NullableType => n.innerType
      case other => other
    }
    inner.isBottomType || inner.isNullType ||
      TypeRelations.isAssignableWithBoxing(BasicType.BOOLEAN, inner, bodyContext.table)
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
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.processTypeContracts(definition, invariants.toArray, histories.toArray)
    else standInProcessTypeContracts(definition, invariants, histories)
  }

  private def standInProcessTypeContracts(
    definition: ClassDefinition,
    invariants: List[AST.Expression],
    histories: List[AST.Expression]
  ): Unit = {
    if (invariants.nonEmpty || histories.nonEmpty) {
      val context = new LocalContext
      context.setStatic(false)
      definition.invariants = typeContractClauses(invariants, context, ContractScope.Invariant)
      definition.histories = typeContractClauses(histories, context, ContractScope.History)
      // A clause that failed to type has no term, so keep only the sources that have one: the two
      // lists are paired by position (#2797).
      def typedSources(terms: Seq[Term], sources: List[AST.Expression]): List[AST.Expression] = {
        val kept = new java.util.IdentityHashMap[AST.Expression, Unit]()
        terms.foreach(t => Option(typing.contractClauseSources.get(t)).foreach(kept.put(_, ())))
        sources.filter(kept.containsKey)
      }
      definition.invariantSources = typedSources(definition.invariants, invariants)
      definition.historySources = typedSources(definition.histories, histories)
      for (h <- histories) HistoryPreorder.classify(h) match {
        case HistoryPreorder.NotPreorder(reason) => bodyContext.report(SemanticError.HISTORY_NOT_PREORDER, h, reason)
        case _ =>
      }
    }
  }

  /** `ensures`: the parameters, the object, `old(e)`, and `result` unless the method is `void`. */
  private[typing] def typePostconditions(method: MethodDefinition, clauses: List[AST.Expression], context: LocalContext): Seq[Term] = {
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.typePostconditions(method, clauses.toArray, context).toSeq
    else standInTypePostconditions(method, clauses, context)
  }

  private def standInTypePostconditions(method: MethodDefinition, clauses: List[AST.Expression], context: LocalContext): Seq[Term] =
    if (method.returnType == BasicType.VOID || bodyContext.contractMode == ContractMode.Off)
      typeContractClauses(clauses, context, ContractScope.Post)
    else
      // `result` lives in a scope of its own, so it is gone again after the clauses.
      context.openScope {
        context.add("result", method.returnType, false)
        typeContractClauses(clauses, context, ContractScope.Post)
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
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.prepareConstructorContext(constructor, args.toArray, block) else standInPrepareConstructorContext(constructor, args, block)
  }

  private def standInPrepareConstructorContext(constructor: ConstructorDefinition, args: List[AST.Argument], block: AST.Node): LocalContext = {
    val context = new LocalContext
    context.setConstructor(constructor)
    val paramTypes = constructor.getArgs
    block match
      case b: AST.BlockExpression => markCapturedVariables(context, args, b)
      case _ =>
    bindParameters(context, args, paramTypes, block)
    predefinedConstructorDefaults.get(constructor) match
      case Some((withDefaults, used)) =>
        used.foreach(context.recordUsage)
        constructor.setArgumentsWithDefaults(withDefaults)
      case None =>
        constructor.setArgumentsWithDefaults(
          buildArgumentsWithDefaults(args, paramTypes, context.recordUsage, constructorDefaultOwner(constructor)))
    context
  }

  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit = {
    val onionPart = if (constructorBodies == null || StandIns.forced) null else constructorBodies
    if (onionPart != null) onionPart.processConstructorDeclaration(node) else standInProcessConstructorDeclaration(node)
  }

  private def standInProcessConstructorDeclaration(node: AST.ConstructorDeclaration): Unit =
    typing.kernelNodeOf[ConstructorDefinition](node).foreach { constructor =>
      val context = prepareConstructorContext(constructor, node.args, node.block)
      val targetClass = if node.selfDelegation then bodyContext.definition else bodyContext.definition.superClass
      // The object does not exist while its super/self initializer arguments are being
      // evaluated. A field read there -- `def this : this(seed)` where `seed` is a field,
      // or an explicit `this` -- is a GETFIELD on `uninitializedThis`, which the JVM
      // verifier rejects; it used to surface as an internal error at class load. Closure
      // bodies are exempt: they capture `this` and run later, when it does exist.
      def reportThisBeforeDelegation(terms: Array[Term], sources: Seq[AST.Node]): Unit =
        terms.zip(sources).collectFirst {
          case (term, source) if term != null && source != null &&
            TermWalk.exists(term) { case _: This => true; case _ => false } => source
        }.foreach(source => bodyContext.report(THIS_BEFORE_CONSTRUCTOR_DELEGATION, source, bodyContext.definition))
      // `extends A(b = 7, a = 3)` / `: this(b = 8)`, and `extends A(7)` with `b`
      // omitted: bind by name and fill defaults, exactly as `new A(...)` does.
      def delegateFillingDefaults(positional: Array[Term]): Unit =
        context.withArgumentSlots(resolveConstructorWithNamedArgs(node, node.superInits, targetClass, context, positional)).foreach {
          case (ctor, _, _) if !superConstructorAccessible(node, ctor) =>
            reportInaccessibleSuperConstructor(node, ctor)
          case (ctor, params, sources) =>
            reportThisBeforeDelegation(params, sources.toSeq)
            // Run the named arguments in written order (#2801), as `new A(...)` does.
            val ordered = ArgumentHelpers.evaluateInWrittenOrder(node.superInits, ctor.argumentsWithDefaults.toSeq.map(_.name), params, context)
            val init = new Super(targetClass, ctor.getArgs, ordered, node.selfDelegation)
            finishConstructorBody(constructor, init, node.block, context, if node.primary then node.primaryAssignments else 0)
        }
      if ArgumentHelpers.hasNamedArguments(node.superInits) then
        // The positional path below would put 7 into `a` (#2659).
        delegateFillingDefaults(null)
      else
        val params0 = context.withArgumentSlots(typedTerms(node.superInits.toArray, context))
        if params0 != null then reportThisBeforeDelegation(params0, node.superInits)
        // Same own-view guard as `new` (#2649): `: Base(b)` with `b: JInteger` into
        // `def this(c: Comparable[String])` must not match by erasure.
        val matched0 = if params0 == null then targetClass.findConstructor(params0) else
          targetClass.findConstructor(params0).filter { c =>
            val formals = c.getArgs
            formals.length != params0.length || formals.indices.forall { i =>
              params0(i) == null || !TypeRelations.ownViewRejects(bodyContext.table, formals(i), params0(i).`type`)
            }
          }
        // Exact matching is substitution-blind: an applied Box[Int] still exposes
        // the constructor as Box(T) over the erased bound (Object), so a primitive
        // argument (Int) does not match. Retry against the type-argument-
        // substituted signatures with primitive boxing so that
        // `class IntBox(v: Int) : Box[Int](v)` boxes v into T, mirroring what the
        // `new Box[Int](42)` path already does (ConstructionTyping.findConstructorWithBoxing).
        val (matched1, params1) =
          if matched0.nonEmpty || params0 == null then (matched0, params0)
          else findSuperConstructorWithBoxing(targetClass, params0)
        // The rule for a slot that mentions the parent's type variables (#2840, #3003):
        // the constructor is chosen exactly as before; then each argument that does not
        // fit its substituted slot is typed again with that slot as its expected type, as
        // `new C[T](..)` types its arguments. A program is rejected only when that retyping
        // still does not fit. So `extends C[T](ys)` with `ys: List[Number]` is E0021, while
        // `Collections::emptyList()`, `() -> null` or `[]` take the slot's type.
        val (matched, params) =
          if matched1.length != 1 || params0 == null || params0.contains(null) then (matched1, params1)
          else fitSuperTypeVariableSlots(targetClass, matched1(0), node.superInits, params0, params1, context)
        // A constructor with defaults takes fewer positional arguments than it
        // declares: `extends A(7)` / `: this(4)` into `def this(a: Int = 1, b: Int = 2)`
        // fills `b`, as `new A(7)` does (#2660).
        def defaultsCandidate: Boolean = targetClass.constructors.exists {
          case cd: ConstructorDefinition =>
            cd.argumentsWithDefaults != null &&
              params0.length < cd.argumentsWithDefaults.length &&
              params0.length >= cd.minArguments
          case _ => false
        }
        lazy val varargMatch =
          if params0 == null || params0.contains(null) then Seq.empty
          else superVarargCandidates(targetClass, params0)
        if matched.length == 0 && params0 != null && !params0.contains(null) && defaultsCandidate then
          delegateFillingDefaults(params0)
        else if matched.length == 0 && varargMatch.length == 1 then
          // `extends V[String](s, s)` into `def this(xs: T...)` spreads the trailing
          // arguments into the array, as `new V[String](s, s)` does (#3006).
          val (ctor, args) = varargMatch.head
          if !superConstructorAccessible(node, ctor) then reportInaccessibleSuperConstructor(node, ctor)
          else
            val init = new Super(targetClass, ctor.getArgs, args, node.selfDelegation)
            finishConstructorBody(constructor, init, node.block, context, if node.primary then node.primaryAssignments else 0)
        else if matched.length == 0 && varargMatch.length > 1 then
          val c1 = varargMatch(0)._1
          val c2 = varargMatch(1)._1
          bodyContext.report(AMBIGUOUS_CONSTRUCTOR, node, Array[AnyRef](c1.affiliation, c1.getArgs), Array[AnyRef](c2.affiliation, c2.getArgs))
        else if matched.length == 0 then
          bodyContext.report(CONSTRUCTOR_NOT_FOUND, node, targetClass, termTypes(params), targetClass.constructors)
        else if matched.length > 1 then
          bodyContext.report(AMBIGUOUS_CONSTRUCTOR, node, Array[AnyRef](targetClass, termTypes(params)), Array[AnyRef](targetClass, termTypes(params)))
        else if !superConstructorAccessible(node, matched(0)) then
          reportInaccessibleSuperConstructor(node, matched(0))
        else
          warnNullSuperArguments(targetClass, matched(0), node.superInits, params)
          val init = new Super(targetClass, matched(0).getArgs, Boxing.adaptArguments(bodyContext.table, params, matched(0).getArgs), node.selfDelegation)
          finishConstructorBody(constructor, init, node.block, context, if node.primary then node.primaryAssignments else 0)
      reportConstructorOnly(context)
    }

  /** A private parent constructor resolved for `extends A(..)` used to compile, then fail
   *  with IllegalAccessError (#2662). `: this(..)` reaches the class's own constructors. */
  private def superConstructorAccessible(node: AST.ConstructorDeclaration, ctor: ConstructorRef): Boolean =
    node.selfDelegation || MemberAccess.isMemberAccessible(ctor, bodyContext.definition)

  private def reportInaccessibleSuperConstructor(node: AST.ConstructorDeclaration, ctor: ConstructorRef): Unit =
    bodyContext.report(METHOD_NOT_ACCESSIBLE, node, ctor.affiliation, "new", ctor.getArgs, bodyContext.definition)

  /** W0012 for a `null` argument to an Onion-declared super/self constructor's
   *  non-null parameter, as `new P(null)` already warns (#2477). A Java
   *  constructor's parameter nullness is unknown, so it stays silent (#2116).
   *  The parent's type arguments are substituted first, so `extends G[String?](null)`
   *  is silent and `extends G[String](null)` names `String`; a type variable that
   *  admits null (a bare `[T]`, as in `: this(null)` inside `class D[T]`) is silent too. */
  private def warnNullSuperArguments(targetClass: ClassType, ctor: ConstructorRef, args: List[AST.Expression], params: Array[Term]): Unit =
    if ctor.isInstanceOf[ConstructorDefinition] then
      val classSubst = TypeSubstitution.classSubstitution(targetClass)
      val formals = ctor.getArgs.map(t =>
        TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
      def admitsNull(f: Type): Boolean = f match
        case tv: TypeVariableType => tv.acceptsNullable
        case _ => f.isNullable || f.isNullType
      args.zip(params).zip(formals).foreach { case ((arg, p), f) =>
        if p != null && p.`type`.isNullType && !f.isBasicType && !admitsNull(f) then
          bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
          bodyContext.warningReporter.nullToNonNullable(arg.location, f.displayName)
      }

  /** Whether one argument fits a slot of the parent's constructor that is still a type variable,
   *  or mentions one, after `extends C[T](..)` substitutes the parent's type arguments: the
   *  assignment rule, as `new C[T](..)` applies it (#2677, #2840). A `List[Number]` is not a
   *  `List[T]`, and a primitive boxes to an `Integer`, which fits no abstract `T`. */
  private def superSlotFits(formal: Type, param: Term): Boolean = {
    val primitiveIntoVar = param != null && param.`type` != null && param.`type`.isBasicType &&
      (formal match {
        case _: TypedAST.TypeVariableType => true
        case n: TypedAST.NullableType => n.innerType.isInstanceOf[TypedAST.TypeVariableType]
        case _ => false
      })
    // A slot the parent's type arguments made concrete (`extends C[Integer](..)` turns
    // `List[T]` into `List[Integer]`) gets the check `new C[Integer](..)` gives it; the
    // erased match alone let a `List[Double]` in (#3016).
    def concreteSlotFits: Boolean =
      TypeCheckingHelpers.containsTypeVariable(formal) || param == null || param.`type` == null ||
        TypeRelations.isConstructorArgAssignable(formal, param.`type`, bodyContext.table)
    formal == null ||
      (!primitiveIntoVar && concreteSlotFits && AssignabilitySupport.typeVariableSlotFits(formal, param, bodyContext.table))
  }

  /** Checks the constructor that `extends C[T](..)` resolved against its type-variable slots.
   *  An argument that does not fit is typed again with its substituted slot as the expected
   *  type, whatever kind of expression it is (a generic call, a literal, a lambda). The
   *  constructor stays when every argument then fits; otherwise nothing matches (E0021).
   *  A parent that is not applied (`extends Box(..)`) has no substituted slots to check. */
  private def fitSuperTypeVariableSlots(
    targetClass: ClassType,
    ctor: ConstructorRef,
    args: List[AST.Expression],
    params0: Array[Term],
    resolved: Array[Term],
    context: LocalContext
  ): (Array[ConstructorRef], Array[Term]) =
    targetClass match {
      case applied: TypedAST.AppliedClassType if ctor.getArgs.length == params0.length =>
        val classSubst = TypeSubstitution.classSubstitution(applied)
        val formals = ctor.getArgs.map(t =>
          TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
        val misfits = formals.indices.filterNot(i => superSlotFits(formals(i), params0(i)))
        if misfits.isEmpty then (Array(ctor), resolved)
        else
          val retyped = params0.clone()
          misfits.foreach { i =>
            if !formals(i).isBasicType then
              typing.withSuppressedReporting(typed(args(i), context, TypeCheckingHelpers.wildcardsAtBounds(formals(i)))).foreach { term =>
                if term.`type` != null then retyped(i) = term
              }
          }
          // A lambda is judged by the assignment rule too, except one whose result is free
          // (it never returns, or its only value is `null`) and takes the slot's type (#3003, #3018).
          val fits = misfits.forall { i =>
            (superSlotFits(formals(i), retyped(i)) || AssignabilitySupport.lambdaResultIsFree(retyped(i))) &&
              TypeRelations.isConstructorArgAssignable(formals(i), retyped(i).`type`, bodyContext.table)
          }
          if fits then (Array(ctor), Boxing.adaptArguments(bodyContext.table, retyped, formals))
          else (Array.empty[ConstructorRef], params0)
      case _ => (Array(ctor), resolved)
    }

  /**
   * Boxing-aware super-constructor fallback: substitutes the parent's class type
   * arguments into each constructor signature, matches with primitive boxing,
   * and (for the unique match) boxes the primitive argument terms so a primitive
   * type argument (Box[Int]) resolves the erased-Object parent constructor.
   * Mirrors ConstructionTyping.findConstructorWithBoxing for the super path.
   */
  private def findSuperConstructorWithBoxing(
    targetClass: ClassType,
    params: Array[Term]
  ): (Array[ConstructorRef], Array[Term]) = {
    val classSubst = TypeSubstitution.classSubstitution(targetClass)
    def substitutedArgs(c: ConstructorRef): Array[Type] =
      c.getArgs.map(t => TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
    val candidates = targetClass.constructors.filter { c =>
      val formals = substitutedArgs(c)
      formals.length == params.length &&
        formals.indices.forall(i => TypeRelations.isConstructorArgAssignable(formals(i), params(i).`type`, bodyContext.table))
    }
    if (candidates.length != 1) (candidates, params)
    else {
      val formals = substitutedArgs(candidates(0))
      // Adapt against the substituted formals: the erased ones (`Object` for
      // `Box[Long?]`) would box `5` as an Integer, not a Long.
      (candidates, Boxing.adaptArguments(bodyContext.table, params, formals))
    }
  }

  /**
   * The varargs constructors of `targetClass` that take `params` with the trailing ones
   * spread into the array, each with its packed arguments. Mirrors the `new` path
   * (ConstructionTyping.varargCandidates) for `extends B(..)` / `: this(..)` (#3006).
   */
  private def superVarargCandidates(targetClass: ClassType, params: Array[Term]): Seq[(ConstructorRef, Array[Term])] =
    val table = bodyContext.table
    val classSubst = TypeSubstitution.classSubstitution(targetClass)
    val applied = targetClass.isInstanceOf[TypedAST.AppliedClassType]
    def primitiveIntoTypeVariable(formal: Type, arg: Term): Boolean =
      applied && arg.`type`.isBasicType && (formal match
        case _: TypeVariableType => true
        case n: NullableType => n.innerType.isInstanceOf[TypeVariableType]
        case _ => false)
    def fits(formal: Type, arg: Term): Boolean =
      TypeRelations.isAssignableWithBoxing(formal, arg.`type`, table) &&
        AssignabilitySupport.typeVariableSlotFits(formal, arg, table) &&
        !primitiveIntoTypeVariable(formal, arg)
    targetClass.constructors.toSeq.filter(_.isVararg).flatMap { c =>
      val formals = c.getArgs.map(t =>
        TypeSubstitution.substituteType(t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))
      val fixed = formals.length - 1
      formals.lastOption match
        case Some(arrayType: ArrayType) if params.length >= fixed &&
            (0 until fixed).forall(i => fits(formals(i), params(i))) &&
            params.drop(fixed).forall(p => fits(arrayType.base, p)) =>
          val fixedArgs = Boxing.adaptArguments(table, params.take(fixed), formals.take(fixed))
          val elements = params.drop(fixed).map { p =>
            val unboxed = arrayType.base match
              case _: BasicType if !p.isBasicType =>
                Boxing.unboxedType(table, p.`type`).map(Boxing.unboxing(table, p, _)).getOrElse(p)
              case _ => p
            Boxing.adaptArgument(table, unboxed, arrayType.base)
          }
          Some((c, fixedArgs :+ (new NewArrayWithValues(arrayType, elements): Term)))
        case _ => None
    }

  def finishConstructorBody(
    constructor: ConstructorDefinition,
    initializer: Super,
    block: AST.BlockExpression,
    context: LocalContext,
    primaryAssignments: Int = 0
  ): Unit = {
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.finishConstructorBody(constructor, initializer, block, context, primaryAssignments)
    else standInFinishConstructorBody(constructor, initializer, block, context, primaryAssignments)
  }

  private def standInFinishConstructorBody(
    constructor: ConstructorDefinition,
    initializer: Super,
    block: AST.BlockExpression,
    context: LocalContext,
    primaryAssignments: Int
  ): Unit = {
    constructor.superInitializer = initializer
    val body = translate(block, context)
    // A constructor has no `requires` or `ensures`, but the class's `invariant` must hold once the object
    // is built (RFC #2557, design 7.4). It is checked after the body, so a body with a `return` of its own
    // is not guarded: that path would leave without the check, and a check that silently does not run is
    // worse than none. It is named by the warning W0026 instead.
    val checked = constructor.classType match {
      case d: ClassDefinition if bodyContext.contractMode == ContractMode.Runtime && d.invariantSources.nonEmpty =>
        if (containsReturn(block)) {
          bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
          bodyContext.warningReporter.report(WarningCategory.ContractNotEnforced, block.location,
            onion.compiler.toolbox.Message("warning.W0026.constructorReturn", d.name))
          body
        } else {
          val guards = d.invariants.zip(d.invariantSources).map { case (t, s) =>
            invariantGuard(d, "<init>", t, s, "invariant (after construction)")
          }
          new StatementBlock(body.location, (body +: guards)*)
        }
      case _ => body
    }
    constructor.block = addReturnNode(withPrologue(context, checked), BasicType.VOID)
    constructor.frame = context.getContextFrame
    constructor.primaryAssignments = primaryAssignments
  }

  /** Whether a `return` appears anywhere in the body, in a nested statement or not. */
  private def containsReturn(block: AST.BlockExpression): Boolean = {
    var found = false
    def visit(n: AST.Node): Unit = {
      n match {
        case _: AST.ReturnExpression => found = true
        case _ =>
      }
      if (!found) ASTWalk.visitChildren(n)(visit)
    }
    visit(block)
    found
  }

  /** `if !(clause) throw new ContractViolation("Class.method() <what> failed: invariant <clause>")`. */
  private[typing] def invariantGuard(classType: ClassType, methodName: String, clause: Term, source: AST.Expression, what: String): ActionStatement = {
    val onionPart = clausesInOnion
    if (onionPart != null) onionPart.invariantGuard(classType, methodName, clause, source, what)
    else standInInvariantGuard(classType, methodName, clause, source, what)
  }

  private def standInInvariantGuard(classType: ClassType, methodName: String, clause: Term, source: AST.Expression, what: String): ActionStatement = {
    val strings = bodyContext.load("java.lang.String")
    val violation = bodyContext.load("onion.ContractViolation")
    val ctor = violation.findConstructor(Array[Term](new StringValue(null, "", strings)))
    val message = s"${classType.name}.$methodName() $what failed: invariant ${onion.compiler.contracts.ExpressionText.of(source)}"
    val fail = new Throw(clause.location, new NewObject(clause.location, ctor(0), Array[Term](new StringValue(clause.location, message, strings))))
    new IfStatement(clause.location, new UnaryTerm(clause.location, UnaryTerm.Kind.NOT, BasicType.BOOLEAN, clause), fail, null)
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
    val onionPart = bodiesInOnion
    if (onionPart != null) onionPart.processExtensionMethodDeclaration(node, receiverType, definition) else standInProcessExtensionMethodDeclaration(node, receiverType, definition)
  }

  private def standInProcessExtensionMethodDeclaration(
    node: AST.MethodDeclaration,
    receiverType: Type,
    definition: ClassDefinition
  ): Unit =
    if node.block != null then
      typing.kernelNodeOf[ExtensionMethodDefinition](node).foreach { extMethod =>
        val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
        typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) {
          val staticMethod = findStaticExtensionMethod(definition, node, extMethod, receiverType)
          if staticMethod != null then
            processExtensionMethodBody(extMethod, staticMethod, node, receiverType)
        }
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
    val onionPart = defaultsInOnion
    if (onionPart != null) onionPart.predefineDefaults(method, args.toArray) else standInPredefineDefaults(method, args)
  }

  private def standInPredefineDefaults(method: MethodDefinition, args: List[AST.Argument]): Unit =
    if !args.exists(_.defaultValue != null) then
      // No defaults to type, but a call written above the method may name its parameters (#3105).
      method.setArgumentsWithDefaults(
        args.zipWithIndex.map { case (arg, i) => TypedAST.MethodArgument(arg.name, method.arguments(i), None) }.toArray)
    else if !predefinedDefaults.contains(method) then
      val used = scala.collection.mutable.Set.empty[String]
      val withDefaults = buildArgumentsWithDefaults(args, method.arguments, used += _, DefaultOwner(method.name, method.modifier, method.typeParameters))
      method.setArgumentsWithDefaults(withDefaults)
      predefinedDefaults(method) = (withDefaults, used.toSet)

  private[typing] val predefinedConstructorDefaults = scala.collection.mutable.HashMap.empty[ConstructorDefinition, (Array[TypedAST.MethodArgument], Set[String])]

  private def constructorDefaultOwner(constructor: ConstructorDefinition): DefaultOwner =
    DefaultOwner("init", constructor.modifier | AST.M_STATIC, Array())

  /**
   * Types a constructor's defaults before any body of its class is typed, so a delegation
   * written above it (`def this() : this(z = 1)` with the primary `(z: Int, w: Int = 2)`)
   * already sees them, as [[predefineDefaults]] does for methods.
   */
  def predefineConstructorDefaults(constructor: ConstructorDefinition, args: List[AST.Argument]): Unit = {
    val onionPart = defaultsInOnion
    if (onionPart != null) onionPart.predefineConstructorDefaults(constructor, args.toArray) else standInPredefineConstructorDefaults(constructor, args)
  }

  private def standInPredefineConstructorDefaults(constructor: ConstructorDefinition, args: List[AST.Argument]): Unit =
    if args.exists(_.defaultValue != null) && !predefinedConstructorDefaults.contains(constructor) then
      val used = scala.collection.mutable.Set.empty[String]
      val withDefaults = buildArgumentsWithDefaults(args, constructor.getArgs, used += _, constructorDefaultOwner(constructor))
      constructor.setArgumentsWithDefaults(withDefaults)
      predefinedConstructorDefaults(constructor) = (withDefaults, used.toSet)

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
    val onionPart = defaultsInOnion
    if (onionPart != null) onionPart.predefineExtensionDefaults(node, receiverType, definition) else standInPredefineExtensionDefaults(node, receiverType, definition)
  }

  private def standInPredefineExtensionDefaults(node: AST.MethodDeclaration, receiverType: Type, definition: ClassDefinition): Unit =
    if node.block != null && node.args.exists(_.defaultValue != null) then
      typing.kernelNodeOf[ExtensionMethodDefinition](node).foreach { extMethod =>
        val methodTypeParams = typing.declaredTypeParams_.getOrElse(node, Seq())
        typing.openTypeParams(unitContext.currentTypeParams ++ methodTypeParams) {
          val staticMethod = findStaticExtensionMethod(definition, node, extMethod, receiverType)
          if staticMethod != null && !predefinedDefaults.contains(staticMethod) then
            val used = scala.collection.mutable.Set.empty[String]
            val withDefaults = buildArgumentsWithDefaults(
              receiverArgument(node, receiverType) :: node.args, staticMethod.arguments, used += _, extensionDefaultOwner(staticMethod))
            staticMethod.setArgumentsWithDefaults(withDefaults)
            predefinedDefaults(staticMethod) = (withDefaults, used.toSet)
        }
      }

  /** Names an extension method's backing static method (`this`, then the parameters) before
   *  any body is typed, so a named call above the `extension` block resolves (#3248). */
  def predefineExtensionParameterNames(node: AST.MethodDeclaration): Unit = {
    val onionPart = defaultsInOnion
    if (onionPart != null) onionPart.predefineExtensionParameterNames(node) else standInPredefineExtensionParameterNames(node)
  }

  private def standInPredefineExtensionParameterNames(node: AST.MethodDeclaration): Unit =
    typing.kernelNodeOf[ExtensionMethodDefinition](node).foreach { extMethod =>
      extMethod.containerClass match {
        case definition: ClassDefinition =>
          definition.methods(node.name).collectFirst {
            case m: MethodDefinition if (m.modifier & AST.M_STATIC) != 0 &&
                m.arguments.length == node.args.length + 1 && extMethod.arguments.length == node.args.length &&
                m.arguments(0) == extMethod.receiverType &&
                extMethod.arguments.indices.forall(i => m.arguments(i + 1) == extMethod.arguments(i)) => m
          }.foreach { staticMethod =>
            staticMethod.setArgumentsWithDefaults(
              ("this" :: node.args.map(_.name)).zipWithIndex.map { case (name, i) =>
                TypedAST.MethodArgument(name, staticMethod.arguments(i), None)
              }.toArray)
          }
        case _ =>
      }
    }

  private[typing] def findStaticExtensionMethod(
    definition: ClassDefinition,
    node: AST.MethodDeclaration,
    extMethod: ExtensionMethodDefinition,
    receiverType: Type
  ): MethodDefinition = {
    val onionPart = defaultsInOnion
    if (onionPart != null) onionPart.findStaticExtensionMethod(definition, node, extMethod, receiverType)
    else standInFindStaticExtensionMethod(definition, node, extMethod, receiverType)
  }

  private def standInFindStaticExtensionMethod(
    definition: ClassDefinition,
    node: AST.MethodDeclaration,
    extMethod: ExtensionMethodDefinition,
    receiverType: Type
  ): MethodDefinition =
    definition
      .methods(node.name)
      .find { method =>
        (method.modifier & AST.M_STATIC) != 0 &&
        method.arguments.length == extMethod.arguments.length + 1 &&
        method.arguments(0) == receiverType &&
        extMethod.arguments.indices.forall(i => method.arguments(i + 1) == extMethod.arguments(i))
      }
      .map(_.asInstanceOf[MethodDefinition])
      .orNull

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
    val onionPart = defaultsInOnion
    if (onionPart != null)
      onionPart.buildArgumentsWithDefaults(args.toArray, types, n => recordUsage(n), owner.name, owner.modifier, owner.typeParameters, owner.cls)
    else standInBuildArgumentsWithDefaults(args, types, recordUsage, owner)
  }

  private def standInBuildArgumentsWithDefaults(
    args: List[AST.Argument],
    types: Array[Type],
    recordUsage: String => Unit,
    owner: DefaultOwner
  ): Array[TypedAST.MethodArgument] =
    args.zipWithIndex.map { case (arg, i) =>
      // A default is checked like `val x: T = e` (issue #2541): an out-of-range `200` for a
      // `Byte` or a `3.7` for a `Short` is E0000 here, not a truncated value or a VerifyError.
      val defaultTerm = Option(arg.defaultValue).flatMap { expr =>
        synthesizeDefault(args, types, recordUsage, owner, i, expr)
      }
      TypedAST.MethodArgument(arg.name, types(i), defaultTerm)
    }.toArray

  private def synthesizeDefault(
    args: List[AST.Argument],
    types: Array[Type],
    recordUsage: String => Unit,
    owner: DefaultOwner,
    i: Int,
    expr: AST.Expression
  ): Option[Term] = {
    val definition = if owner.cls != null then owner.cls else bodyContext.definition
    val isStatic = (owner.modifier & AST.M_STATIC) != 0
    val access = owner.modifier & (AST.M_PUBLIC | AST.M_PROTECTED | AST.M_PRIVATE)
    val prefixTypes = types.take(i)
    // The declaring class is part of the name, so no subclass method ever overrides a default
    // (#2548): a call uses the default of the method it resolves to at compile time.
    val classTag = definition.name.replace('.', '$')
    val name = defaultMethodName(definition, s"${owner.name}$$default$$${i + 1}$$$classTag", prefixTypes)
    val method = new MethodDefinition(
      // Synthetic: Java reflection and Java callers do not see it as a member of the class.
      expr.location, access | (if isStatic then AST.M_STATIC else 0) | Modifier.SYNTHETIC, definition, name,
      prefixTypes, types(i), null, owner.typeParameters)
    val context = new LocalContext
    if isStatic then context.setStatic(true)
    context.setMethod(method)
    context.setReassignedNames(bodyContext.assignedNames(expr))
    context.addClosureAssignedNames(CapturedVariableScanner.assignedInClosures(expr, bodyContext.assignedNames))
    // A closure in the default shares a `var` it captures, as in a method body (#3308).
    // Captured names are boxed by binding: an earlier parameter is added unboxed, so a block
    // `var` that shadows it is still boxed (#3362).
    context.markAsBoxed(CapturedVariableScanner.scanElements(List(expr)))
    args.take(i).zip(prefixTypes).foreach { (a, t) => context.addUnboxed(a.name, t, isMutable = false) }
    context.laterParameterNames = args.drop(i).map(_.name).toSet
    val triesBefore = bodyContext.tryCount
    val problemsBefore = bodyContext.problemCount
    val value = typed(expr, context, types(i)).map(term => processAssignable(expr, types(i), term)).filter(_ != null)
    // A parameter read only by a later default is used (no W0006).
    context.usedNames.foreach(recordUsage)
    value match
      case Some(term) =>
        method.mayContainTry = bodyContext.tryCount != triesBefore
        method.setBlock(new StatementBlock(expr.location, new Return(expr.location, term)))
        method.setFrame(context.getContextFrame)
        definition.add(method)
        Some(new DefaultArgument(expr.location, types(i), method, i))
      case None if bodyContext.problemCount != problemsBefore =>
        // The default's own error is reported; still count the parameter as defaulted, so
        // each call that omits it is not also rejected with E0005 (it never reaches codegen).
        Some(new DefaultArgument(expr.location, types(i), method, i))
      case None => None
  }

  /** `base`, or `base$2`, `base$3`, ... when an overload already took `base` for the same parameter types. */
  private def defaultMethodName(definition: ClassDefinition, base: String, params: Array[Type]): String = {
    // Compared by erasure: `Int -> Int` and `String -> Int` are both `onion.Function1`, so two
    // overloads over them would otherwise share one helper signature (E0035, #3168).
    def erased(ts: Array[Type]) = ts.map(t => onion.compiler.generics.Erasure.asmType(t).getDescriptor).toList
    def taken(n: String) = definition.methods(n).exists(m => erased(m.arguments) == erased(params))
    if !taken(base) then base
    else Iterator.from(2).map(k => s"$base$$$k").find(n => !taken(n)).get
  }

  private def reportUnused(context: LocalContext): Unit =
    typing.reportUnusedVariables(context)

  private def termTypes(terms: Array[Term]): Array[Type] =
    if terms == null then Array.empty else terms.map(_.`type`)
}
