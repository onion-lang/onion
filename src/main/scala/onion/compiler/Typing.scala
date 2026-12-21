/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler


import _root_.scala.jdk.CollectionConverters._
import _root_.onion.compiler.toolbox.{Paths, Systems}
import _root_.onion.compiler.typing.{NameResolver, TypeAliasEntry, TypeParam, TypeNodeResolution, TypeParamScope, TypingDiagnostics}
import _root_.onion.compiler.typing.session.{AstBindingIndex, ExtensionTable, TypeAliasRegistry, TypingGlobalState, TypingSession, TypingUnitContext}
import _root_.onion.compiler.TypedAST._
import collection.mutable.{Map}

/**
 * Type Checking Phase - Static Type Analysis and Type Inference
 *
 * This is the central phase of the Onion compiler, responsible for:
 *   - Type checking all expressions and statements
 *   - Type inference for local variables and closures
 *   - Method and constructor resolution with overloading
 *   - Access control verification
 *   - Symbol table construction
 *
 * == Four Sub-Phases ==
 *
 * The type checking is organized into four sequential sub-phases:
 *
 * '''1. Header Pass''' (`OnionHeaderPass.on`, through [[onion.compiler.typing.HeaderPass]])
 *   - Collects class/interface/record declarations
 *   - Builds the initial class table
 *   - Processes imports and module declarations
 *
 * '''2. Outline Pass''' ([[onion.compiler.typing.TypingOutlinePass]])
 *   - Processes class member declarations (fields, methods)
 *   - Resolves inheritance relationships
 *   - Builds method and field symbol tables
 *
 * '''3. Body Pass''' ([[onion.compiler.typing.TypingBodyPass]])
 *   - Type checks method and constructor bodies
 *   - Performs type inference
 *   - Resolves method calls and field accesses
 *   - Generates typed AST nodes
 *
 * '''4. Duplication Pass''' (`OnionDuplicationPass.on`, through [[onion.compiler.typing.DuplicationPass]])
 *   - Detects duplicate declarations
 *   - Validates method signatures (erasure collision detection)
 *
 * == Type System Features ==
 *
 *   - '''Subtyping''': Class inheritance, interface implementation
 *   - '''Generics''': Parameterized types with type bounds
 *   - '''Wildcards''': `? extends T` and `? super T`
 *   - '''Boxing''': Automatic primitive-to-object conversion
 *   - '''Closures''': First-class functions with type inference
 *
 * == Key Components ==
 *
 *   - [[ClassTable]]: Symbol table for class definitions
 *   - [[onion.compiler.typing.NameResolver]]: Resolves type names to types
 *   - [[LocalContext]]: Tracks local variable scopes
 *   - [[SemanticErrorReporter]]: Collects type errors
 *
 * == Phase Position in Pipeline ==
 *
 * {{{
 * Parsing → Rewriting → '''Typing''' → Code Generation
 * }}}
 *
 * @param config Compiler configuration options
 *
 * @see [[onion.compiler.Rewriting]] for the previous phase
 * @see [[onion.compiler.backend.asm.AsmCodeGeneration]] for the next phase
 * @see [[onion.compiler.TypedAST]] for the output AST types
 *
 * @author Kota Mizushima
 */
object Typing {
  /** Pseudo receiver name for extension methods on array types. */
  final val ArrayExtensionReceiver = "<array>"

  /**
   * The bundled collection utilities' static helpers, as extension methods keyed by the
   * FQCN of their first parameter's type -- so scripts write `list.map { x -> ... }`
   * instead of `Colls::map(list) { x -> ... }`.
   *
   * Built once per process, on first use, against the shared class table: the containers
   * are `onion.*` runtime classes, so their `ClassType`s and every type they mention are
   * the shared instances, and the resulting definitions are safe to hand to every
   * compilation. (A builtin definition has no body and no frame; only user-declared
   * extensions ever have those set.) Before this, the same reflective scan over ten
   * classes ran inside each compilation that resolved an extension call.
   *
   * Where two containers overlap (Colls and the prelude both declare toList(Set)), a given
   * receiver+name+erased-signature is registered once, first container wins, so
   * `s.toList()` is not ambiguous. Explicit static calls are unaffected.
   */
  lazy val builtinExtensions: scala.collection.immutable.Map[String, List[ExtensionMethodDefinition]] = {
    val table = ClassTable.shared
    def boxed(bt: BasicType): ClassType = bt match
      case BasicType.BOOLEAN => table.loadRequired("java.lang.Boolean")
      case BasicType.BYTE => table.loadRequired("java.lang.Byte")
      case BasicType.SHORT => table.loadRequired("java.lang.Short")
      case BasicType.CHAR => table.loadRequired("java.lang.Character")
      case BasicType.INT => table.loadRequired("java.lang.Integer")
      case BasicType.LONG => table.loadRequired("java.lang.Long")
      case BasicType.FLOAT => table.loadRequired("java.lang.Float")
      case _ => table.loadRequired("java.lang.Double")
    val registered = scala.collection.mutable.HashSet[String]()
    val out = scala.collection.mutable.LinkedHashMap[String, scala.collection.mutable.ListBuffer[ExtensionMethodDefinition]]()
    for {
      containerName <- _root_.onion.compiler.typing.ExtensionMethodFallbackSupport.BuiltinExtensionContainers
      container <- table.load(containerName)
      method <- container.methods
      if Modifier.isStatic(method.modifier) && Modifier.isPublic(method.modifier) && method.arguments.nonEmpty
    } {
      // A nullable first parameter (`text: String?`, as an Onion-written container declares
      // one that takes null) is still an extension of `String`.
      val firstParameter = method.arguments(0) match {
        case nullable: TypedAST.NullableType => nullable.innerType
        case other => other
      }
      val receiverName = firstParameter match {
        case applied: AppliedClassType => applied.raw.name
        case ct: ClassType => ct.name
        case _: ArrayType => ArrayExtensionReceiver
        case bt: BasicType if bt != BasicType.VOID => boxed(bt).name
        case _ => null
      }
      if (receiverName != null) {
        val signature = receiverName + "#" + method.name +
          method.arguments.map(a => onion.compiler.generics.Erasure.asmType(a).getDescriptor).mkString
        if (registered.add(signature))
          out.getOrElseUpdate(receiverName, scala.collection.mutable.ListBuffer()) += new ExtensionMethodDefinition(
            null, method.modifier, method.arguments(0), container, method.name,
            method.arguments.drop(1), method.returnType, null, method.typeParameters)
      }
    }
    out.view.mapValues(_.toList).toMap
  }
}

class Typing(config: CompilerConfig) extends AnyRef with Processor[Seq[AST.CompilationUnit], Seq[ClassDefinition]] {
  class TypingEnvironment
  private[compiler] val emptyTypeParams = TypeParamScope(Map.empty)

  private[compiler] def boxedClass(`type`: BasicType): ClassType =
    `type` match
      case BasicType.BOOLEAN => loadRequired("java.lang.Boolean")
      case BasicType.BYTE => loadRequired("java.lang.Byte")
      case BasicType.SHORT => loadRequired("java.lang.Short")
      case BasicType.CHAR => loadRequired("java.lang.Character")
      case BasicType.INT => loadRequired("java.lang.Integer")
      case BasicType.LONG => loadRequired("java.lang.Long")
      case BasicType.FLOAT => loadRequired("java.lang.Float")
      case BasicType.DOUBLE => loadRequired("java.lang.Double")
      case _ => throw new IllegalArgumentException(s"Not a boxable primitive type: ${`type`.name}")

  private[compiler] def boxedTypeArgument(arg: Type): Type =
    arg match
      case bt: BasicType if bt != BasicType.VOID => boxedClass(bt)
      case _ => arg

  type Continuable = Boolean
  type Environment = TypingEnvironment
  type Dimension = Int
  private[compiler] def split(descriptor: AST.TypeDescriptor): (AST.TypeDescriptor, Dimension) = {
    def loop(target: AST.TypeDescriptor, dimension: Int): (AST.TypeDescriptor, Int) = target match {
      case AST.ArrayType(component) => loop(component, dimension + 1)
      case otherwise => (otherwise, dimension)
    }
    loop(descriptor, 0)
  }
  private val globalState = TypingGlobalState(
    table = new ClassTable(classpath(config.classPath), if (ClassTable.classpathFirst) None else Some(ClassTable.shared)),
    bindings = new AstBindingIndex,
    mappers = Map[String, NameResolver](),
    // Identity-keyed for the same reason as AstBindingIndex: a structural key hashes the
    // whole declaration subtree on every lookup.
    declaredTypeParams = new java.util.IdentityHashMap[AST.Node, Seq[TypeParam]]().asScala,
    typeAliases = new TypeAliasRegistry,
    extensions = ExtensionTable.create(),
    diagnostics = new SemanticErrorReporter(config.maxErrorReports),
    warnings = new WarningReporter(config.warningLevel, config.suppressedWarnings)
  )
  private[compiler] val session = new TypingSession(config, globalState, emptyTypeParams)
  /** (trait FQCN, type argument FQCN) -> the instance class declared for it, across
    * every unit of this run; a second one is E0097 (the duplication pass, #2770). */
  private[compiler] val traitInstances = scala.collection.mutable.HashMap.empty[(String, String), String]
  /** Names of classes registered from a lowered `instance` (`OnionHeaderPass.on`). */
  private[compiler] val loweredInstanceNames = scala.collection.mutable.Set.empty[String]
  /** Whether contract clauses are accepted (RFC #2557). */
  private[compiler] def contractMode: ContractMode = config.contracts

  /**
   * The effect table this compilation consults: the built-in table plus the tables that
   * jars on the classpath ship at `META-INF/onion/effect-table.txt` (see
   * [[onion.compiler.effects.EffectTable]]). Loaded on first use — only a program with a
   * `tool` needs it — and the libraries' table problems are reported as warnings then
   * (W0017 malformed, W0018 a class outside the jar), naming the jar and line.
   */
  private[compiler] lazy val effectTable: onion.compiler.effects.EffectTable.Table = {
    import onion.compiler.effects.EffectTable.ProblemKind
    val loaded = onion.compiler.effects.EffectTable.forClasspath(config.classPath)
    for (p <- loaded.problems) {
      val at = Location(p.line, 1)
      p.kind match {
        case ProblemKind.Malformed    => globalState.warnings.libraryEffectTableMalformed(p.source, at, p.message)
        case ProblemKind.ForeignClass => globalState.warnings.libraryEffectTableForeignClass(p.source, at, p.message)
      }
    }
    loaded.table
  }
  private val diagnostics = new TypingDiagnostics(this, session)
  /** Classes and interfaces the outline pass reported E0016 for, in source order. */
  private[compiler] val cyclicDefinitions = scala.collection.mutable.Buffer[ClassDefinition]()

  /** Once E0016 is reported, cut each cyclic supertype edge, so that every later walk
   *  over supertypes (method lookup, extension lookup, subtyping) terminates (#2975).
   *  An edge `d -> p` is cut when `p` leads back to `d`: a superclass becomes `Object`,
   *  an interface is dropped. Only definitions E0016 was reported for are touched, so a
   *  program that compiles is never changed, and the compile fails anyway. */
  private def cutInheritanceCycles(): Unit = cyclicDefinitions.distinct.foreach { definition =>
    def rawOf(t: ClassType): ClassType = t match {
      case applied: AppliedClassType => applied.raw
      case other => other
    }
    def reaches(from: ClassType): Boolean = {
      val seen = scala.collection.mutable.Set[ClassType]()
      def walk(t: ClassType): Boolean = t != null && {
        val raw = rawOf(t)
        (raw eq definition) || (seen.add(raw) && (walk(raw.superClass) || raw.interfaces.exists(walk)))
      }
      walk(from)
    }
    if (reaches(definition.superClass)) definition.setSuperClass(rootClass)
    val kept = definition.interfaces.filterNot(reaches)
    if (kept.length != definition.interfaces.length) definition.setInterfaces(kept.toArray)
  }
  private val typeNodes: TypeNodeResolution = TypeNodeResolution.create(this)

  def newEnvironment(source: Seq[AST.CompilationUnit]) = new TypingEnvironment
  /** Under `--contracts runtime` a proved `ensures` needs no guard: take it out of the guarded method. */
  private def dropProvedEnsuresGuard(className: String, methodName: String, location: Location): Unit =
    if (config.contracts == ContractMode.Runtime)
      Option(table_.classes.getOrNull(className)).foreach { definition =>
        definition.ensuresGuards.remove((methodName, location)).foreach { guards =>
          definition.methods.collect { case m: MethodDefinition if m.name == methodName && m.location == location => m }.foreach { m =>
            val kept = m.block.statements.filterNot(st => guards.exists(_ eq st))
            if (kept.length != m.block.statements.length) m.setBlock(new StatementBlock(m.block.location, kept*))
          }
        }
      }

  private[compiler] var unitCount: Int = 1

  def processBody(source: Seq[AST.CompilationUnit], environment: TypingEnvironment): Seq[ClassDefinition] = {
    unitCount = source.size
    for(unit <- source) processHeader(unit)
    for(unit <- source) {
      onion.compiler.typing.HeaderPass.inOnion.checkImports(this, session.activate(unit))
    }
    val heldBoundChecks = processTypeParameters(source)
    // A bound inside a member type (a method bound, a field type, a superclass argument) also
    // waits for every unit's outline: `MyNum2 extends Number` is known only once its own unit
    // has been outlined, which may come after the member that names it (#3087).
    val heldMemberChecks = for(unit <- source) yield {
      session.activate(unit)
      unit -> holdBoundChecks(processOutline(unit))
    }
    cutInheritanceCycles()
    for((unit, checks) <- heldMemberChecks) { session.activate(unit); checks.foreach(_()) }
    // A bound inside a type-parameter bound (`[T extends Num[String]]`) is checked only now:
    // `Num` may be declared later, so its own bounds were placeholders then, and an argument's
    // supertypes (`MyNum extends Number`) are known only after the outline (#2967).
    for((unit, checks) <- heldBoundChecks) { session.activate(unit); checks.foreach(_()) }
    // Every unit's defaults are typed before any body, so a call may omit a default
    // declared later in its file or in another file (#2653).
    val bodyPasses = source.map(unit => unit -> new onion.compiler.typing.TypingBodyPass(this, session.activate(unit)))
    val defaultJobs = bodyPasses.flatMap { case (unit, pass) => pass.defaultJobs().map(unit -> _) }
    onion.compiler.typing.DefaultScheduling.run(defaultJobs)(u => session.activate(u))
    for((unit, pass) <- bodyPasses) { session.activate(unit); pass.run() }
    for(unit <- source) processDuplication(unit)
    // Pass 5 (issue #357): capability boundaries. Needs every unit typed first —
    // effect inference is cross-unit — and runs before finishOrThrow so violations
    // surface as ordinary semantic errors. Effects are erased at this line: nothing
    // downstream (optimizers, backend) sees them.
    new onion.compiler.typing.CapabilityCheckPass(this).run(table_.classes.values.asScala.toSeq)
    // Pass 6 (RFC #2557): a contract expression must be pure. Same reason to run here.
    new onion.compiler.typing.ContractPurityPass(this).run(table_.classes.values.asScala.toSeq)
    // RFC #2557: a write that breaks a `history`, decided from the syntax alone.
    new onion.compiler.typing.HistoryWritePass(this, typedOf = lookupKernelNode).run(source)
    // RFC #2557 design 4: an override's body against the effective contract.
    new onion.compiler.typing.OverrideContractPass((file, location, message) => {
      warningReporter_.setSourceFile(file)
      warningReporter_.report(WarningCategory.OverrideBreaksContract, location, message)
    }).run(source)
    // RFC #2557 design 6: the `ensures` of every method, proved against its body. Under
    // `--contracts off` a clause is already an error, so nothing is proved (#2748).
    if (config.contracts != ContractMode.Off) new onion.compiler.typing.EnsuresVerifyPass(
      (file, location, message) => {
        warningReporter_.setSourceFile(file)
        warningReporter_.report(WarningCategory.EnsuresNotProved, location, message)
      },
      p => if (config.verbose) System.err.println(s"[ensures] proved: $p"),
      (className, methodName, location) => dropProvedEnsuresGuard(className, methodName, location)
    ).run(source)
    // RFC #2557 3.2: an invariant or history may name only value-typed fields.
    new onion.compiler.typing.ContractFramingPass(this).run(table_.classes.values.asScala.toSeq)
    reportMutedRetiredSelf()
    reportMutedLoopJumps()
    diagnostics.finishOrThrow()
    table_.classes.values.asScala.toSeq
  }

  def processHeader(unit: AST.CompilationUnit): Unit = {
    val unitContext = session.activate(unit)
    onion.compiler.typing.HeaderPass.inOnion.run(this, unitContext)
  }
  def processOutline(unit: AST.CompilationUnit): Unit =
    new onion.compiler.typing.TypingOutlinePass(this, session.activate(unit)).run()
  /** Every unit's type parameters, before any unit's outline, so file order does not matter (#2853). */
  private def processTypeParameters(source: Seq[AST.CompilationUnit]): Seq[(AST.CompilationUnit, List[() => Unit])] = {
    for (unit <- source) new onion.compiler.typing.TypingOutlinePass(this, session.activate(unit)).registerTypeParameterPlaceholders()
    for (unit <- source) yield {
      val pass = new onion.compiler.typing.TypingOutlinePass(this, session.activate(unit))
      unit -> holdBoundChecks(pass.registerTypeParameters())
    }
  }
  def processTyping(unit: AST.CompilationUnit): Unit = {
    val pass = new onion.compiler.typing.TypingBodyPass(this, session.activate(unit))
    onion.compiler.typing.DefaultScheduling.run(pass.defaultJobs().map(unit -> _))(u => session.activate(u))
    session.activate(unit)
    pass.run()
  }

  // Typing body pass moved to onion.compiler.typing.TypingBodyPass


  def processDuplication(node: AST.CompilationUnit): Unit =
    onion.compiler.typing.DuplicationPass.inOnion.run(this, session.activate(node))

  /**
   * How many errors were reported, and dropped, while reporting was suppressed. A speculative
   * typing whose result is kept compares it before and after, so it can tell a clean typing
   * from one whose errors were only muted (#3067).
   */
  private[compiler] var suppressedErrorCount: Long = 0L

  /**
   * E0117, a retired `self` (RFC #2788), is about spelling, so it holds however the code around
   * it is typed. It is reported once per place, and a place met only by a speculative typing,
   * with reporting suppressed, is reported when typing ends. It never counts as a muted error,
   * so `self` types exactly as `this` does, and `onion migrate` finds no other error.
   */
  private val retiredSelfReported = scala.collection.mutable.Set[(String, Int, Int)]()
  private val retiredSelfMuted = scala.collection.mutable.LinkedHashMap[(String, Int, Int), Location]()

  private[compiler] def reportRetiredSelf(node: AST.Node): Unit = {
    val location = node.location
    val key = (unit_.sourceFile, location.line, location.column)
    if (reportingEnabled) { if (retiredSelfReported.add(key)) report(SemanticError.SELF_RETIRED, node) }
    else if (!retiredSelfReported.contains(key)) retiredSelfMuted.getOrElseUpdate(key, location)
  }

  private def reportMutedRetiredSelf(): Unit =
    retiredSelfMuted.foreach { case (key @ (file, _, _), location) =>
      if (retiredSelfReported.add(key)) diagnostics.reportIn(file, SemanticError.SELF_RETIRED, location, Seq())
    }

  /**
   * E0048/E0049, a `break` or `continue` outside a loop, depend only on where they are written:
   * a lambda body never sees a loop around the lambda. A lambda passed to a call is typed with
   * reporting suppressed and that typing is kept, so the error was muted and the jump compiled
   * to nothing (#3113). Like E0117, a place met only while reporting is suppressed is reported
   * when typing ends, unless a typing with reporting on accepted or reported it there.
   */
  private val loopJumpSettled = scala.collection.mutable.Set[(String, Int, Int)]()
  private val loopJumpMuted = scala.collection.mutable.LinkedHashMap[(String, Int, Int), (SemanticError, Location)]()

  private def loopJumpKey(node: AST.Node): (String, Int, Int) =
    (unit_.sourceFile, node.location.line, node.location.column)

  /** Reports E0048/E0049 at `node`, or keeps it to report at the end while reporting is suppressed. */
  private[compiler] def reportLoopJumpOutsideLoop(error: SemanticError, node: AST.Node): Unit = {
    val key = loopJumpKey(node)
    if (reportingEnabled) loopJumpSettled += key
    else if (!loopJumpSettled.contains(key)) loopJumpMuted.getOrElseUpdate(key, (error, node.location))
    report(error, node)
  }

  /** A `break`/`continue` at `node` was typed inside a loop with reporting on: nothing to report there. */
  private[compiler] def acceptLoopJump(node: AST.Node): Unit =
    if (reportingEnabled) loopJumpSettled += loopJumpKey(node)

  private def reportMutedLoopJumps(): Unit =
    loopJumpMuted.foreach { case (key @ (file, _, _), (error, location)) =>
      if (loopJumpSettled.add(key)) diagnostics.reportIn(file, error, location, Seq())
    }

  def withSuppressedReporting[A](block: => A): A = {
    val unitContext = currentUnitContext
    unitContext.reportingSuppressed += 1
    try block
    finally unitContext.reportingSuppressed -= 1
  }

  /**
   * Reports a generic call's bound error, or, while reporting is suppressed, keeps it with
   * the term that call produces (#2538). A bound error does not fail typing, so a
   * speculative typing whose result is kept would otherwise lose it, and the program would
   * fail at run time instead. The rule: a kept term reports its bound errors.
   * [[claimMutedBoundErrors]] ties the kept errors to the term, and
   * [[reportBoundErrorsKeptIn]] reports those of every term that reaches a final typing.
   */
  private[compiler] def reportBoundError(call: AST.Node, error: SemanticError, node: AST.Node, items: AnyRef*): Unit =
    if (reportingEnabled) report(error, node, items*)
    else currentUnitContext.mutedBoundErrors += (call -> (() => report(error, node, items*)))

  private[compiler] def mutedBoundErrorMark: Int = currentUnitContext.mutedBoundErrors.length

  /**
   * Ties the bound errors muted since `mark` for the call `node` itself to `term`, its
   * result. The rest were found by a typing whose result was not returned here, such as a
   * speculative re-type the caller judged on its own, and are dropped as before.
   */
  private[compiler] def claimMutedBoundErrors(mark: Int, node: AST.Node, term: Option[TypedAST.Term]): Unit = {
    val ctx = currentUnitContext
    if (ctx.mutedBoundErrors.length > mark) {
      val own = ctx.mutedBoundErrors.drop(mark).collect { case (call, report) if call eq node => report }.toList
      ctx.mutedBoundErrors.dropRightInPlace(ctx.mutedBoundErrors.length - mark)
      for (t <- term if own.nonEmpty) {
        val prior = Option(ctx.boundErrorsByTerm.get(t)).getOrElse(Nil)
        ctx.boundErrorsByTerm.put(t, prior ++ own)
      }
    }
  }

  /** Reports, once, the bound errors kept with `term` or any term beneath it. */
  private[compiler] def reportBoundErrorsKeptIn(term: TypedAST.Term): Unit = {
    val kept = currentUnitContext.boundErrorsByTerm
    if (!kept.isEmpty && reportingEnabled) {
      TermWalk.exists(term, intoClosures = true, intoResources = true) { node =>
        val errors = kept.remove(node)
        if (errors != null) errors.foreach(_())
        kept.isEmpty
      }
    }
  }

  /**
   * The source expression of each typed contract clause, by identity. A typed clause and the
   * calls in it mostly carry no location, so a check over the typed clause (E0106) looks its
   * diagnostic's position up here instead of falling back to the owning `def` (#2605).
   */
  private[compiler] val contractClauseSources = new java.util.IdentityHashMap[TypedAST.Term, AST.Expression]()
  private[compiler] def reportingEnabled: Boolean = currentUnitContext.reportingSuppressed == 0

  /**
   * Runs `block` with generic type-argument bound checks deferred, then runs the
   * collected checks (in order). While deferring is active, a bound check that
   * would otherwise fire during type-node resolution is queued instead; flushing
   * afterwards lets a self/forward F-bound (`class Sub : Base[Sub]`,
   * `Base[T extends Base[T]]`) be validated only once Sub's supertype chain is in
   * place. Bound violations that are genuinely wrong (`Base[String]`) still fail
   * when flushed. Nested deferral is a no-op wrapper: only the outermost flushes.
   */
  private[compiler] def withDeferredBoundChecks[A](block: => A): A = {
    val ctx = currentUnitContext
    ctx.deferringBoundChecks += 1
    val outermost = ctx.deferringBoundChecks == 1
    try {
      val result = block
      if (outermost) {
        val pending = ctx.deferredBoundChecks.toList
        ctx.deferredBoundChecks.clear()
        pending.foreach(_())
      }
      result
    } finally ctx.deferringBoundChecks -= 1
  }

  /**
   * Runs `block` with bound checks deferred like [[withDeferredBoundChecks]], but returns the
   * collected checks instead of running them, for the caller to run once later (#2967).
   */
  private[compiler] def holdBoundChecks(block: => Unit): List[() => Unit] = {
    val ctx = currentUnitContext
    ctx.deferringBoundChecks += 1
    try {
      block
      if (ctx.deferringBoundChecks == 1) {
        val pending = ctx.deferredBoundChecks.toList
        ctx.deferredBoundChecks.clear()
        pending
      } else Nil
    } finally ctx.deferringBoundChecks -= 1
  }

  /** True while inside [[withDeferredBoundChecks]]; bound checks queue instead of run. */
  private[compiler] def boundChecksDeferred: Boolean = currentUnitContext.deferringBoundChecks > 0

  /** Queues a bound check to run when the current [[withDeferredBoundChecks]] flushes. */
  private[compiler] def deferBoundCheck(check: () => Unit): Unit =
    currentUnitContext.deferredBoundChecks += check

  def report(error: SemanticError, node: AST.Node, items: AnyRef*): Unit = {
    report(error, node.location, items*)
  }
  def report(error: SemanticError, location: Location, items: AnyRef*): Unit =
    if (!cascadesFromCycle(error, items)) diagnostics.report(error, location, items)

  /** After E0016, the cut supertype edges make `I` lose `J`'s methods and its conversion to
   *  `J`, so a correct call or assignment across the cycle gets a wrong E0005/E0000 (#3048).
   *  Only such an error is dropped: a missing method that some type in the cycle declares, on
   *  a receiver that is or extends a cyclic type; or a mismatch between two types that are or
   *  extend cyclic types. Any other error is kept. */
  private def cascadesFromCycle(error: SemanticError, items: Seq[AnyRef]): Boolean =
    cyclicDefinitions.nonEmpty && {
      val cyclic = cyclicDefinitions.toSet[AnyRef]
      def reachesCycle(x: Any, seen: Set[AnyRef]): Boolean = x match {
        case t: AppliedClassType => reachesCycle(t.raw, seen)
        case t: NullableType => reachesCycle(t.innerType, seen)
        case t: ClassType if !seen.contains(t) =>
          cyclic.contains(t) || {
            val next = seen + t
            (Option(t.superClass).toSeq ++ t.interfaces.toSeq).exists(reachesCycle(_, next))
          }
        case _ => false
      }
      def touches(x: Any) = reachesCycle(x, Set.empty)
      if (error == SemanticError.METHOD_NOT_FOUND) items match {
        case Seq(receiver, name: String, args*) =>
          // a lookup through the cut supertype edge: the cycle declares the method
          (touches(receiver) && cyclicDefinitions.exists(_.methods.exists(_.name == name))) ||
          // or an argument fails only the cut conversion: a same-arity candidate whose
          // mismatched parameters are all cyclic, given arguments that reach the cycle
          (receiver match {
            case r: ClassType =>
              val argTypes: Seq[Any] = args.headOption match {
                case Some(xs: Array[?]) => xs.toSeq
                case Some(xs: Iterable[?]) => xs.toSeq
                case _ => Seq.empty
              }
              r.methods(name).exists { m =>
                val ps = m.arguments.toSeq
                ps.size == argTypes.size && ps.zip(argTypes).exists((p, a) => touches(p) && touches(a)) &&
                  ps.zip(argTypes).forall((p, a) => p == a || (touches(p) && touches(a)))
              }
            case _ => false
          })
        case _ => false
      }
      else if (error == SemanticError.INCOMPATIBLE_TYPE) items.size == 2 && items.forall(touches)
      else false
    }
  /** Like [[report]], in the file `sourceFile` rather than the unit being typed. */
  def reportIn(sourceFile: String, error: SemanticError, node: AST.Node, items: AnyRef*): Unit =
    diagnostics.reportIn(sourceFile, error, node.location, items)

  def reportUnusedVariables(context: LocalContext): Unit =
    diagnostics.reportUnusedVariables(context)

  /**
   * Reports a variable shadowing warning if the given name shadows an outer variable.
   */
  def checkAndReportShadowing(name: String, location: Location, context: LocalContext): Unit =
    diagnostics.checkAndReportShadowing(name, location, context)

  def createFQCN(moduleName: String, simpleName: String): String =
    if (moduleName != null) moduleName + "." + simpleName else simpleName // no copy for the common module-less case
  def load(name: String): Option[ClassType] = table_.load(name)
  /** Loads a class the compiler itself depends on; throws if the classpath is broken. */
  def loadRequired(name: String): ClassType = table_.loadRequired(name)
  /** The top-level container class; absent when the unit has only type declarations. */
  /** The top-level containers of the other source files compiled together with this one (#1931). */
  def otherTopLevelClasses: List[ClassType] =
    topLevelContainerOwners.keys.filter(_ != topClass).toList.sorted.flatMap(n => table_.load(n))

  def loadTopClass: Option[ClassType] = if (ownsTopClass) table_.load(topClass) else None
  /** Which unit's top-level code became each container class (`xMain`). */
  private[compiler] val topLevelContainerOwners = scala.collection.mutable.Map[String, AST.CompilationUnit]()
  /** The file that declared each class, by name (full path, for E0008 notes). */
  private[compiler] val classDeclaringFiles = scala.collection.mutable.Map[String, String]()
  /** Container names a script lost to a user class (E0008 already reported; no cascades, #3060). */
  private[compiler] val scriptOverClassNames = scala.collection.mutable.Set[String]()
  /** Units with top-level code whose container name another unit took (already E0008, #2690). */
  private[compiler] val duplicateScriptUnits =
    java.util.Collections.newSetFromMap(new java.util.IdentityHashMap[AST.CompilationUnit, java.lang.Boolean]())
  /**
   * False when another file with the same name owns `topClass`: a class-only `e1/y.on`
   * must not take `e2/y.on`'s `yMain` as its own (#2956). A duplicate script still types
   * against the other file's container, so it reports its E0008 and nothing else.
   */
  private[compiler] def ownsTopClass: Boolean =
    topLevelContainerOwners.get(topClass).forall(_ eq unit_) || duplicateScriptUnits.contains(unit_)
  /** The name resolver of this unit's own container, if it has one. */
  private[compiler] def findTopClassMapper: Option[NameResolver] = if (ownsTopClass) find(topClass) else None
  def loadArray(base: Type, dimension: Int): ArrayType = table_.loadArray(base, dimension)
  def rootClass: ClassType = table_.rootClass
  def problems: Array[CompileError] = diagnostics.problems
  /** Error count so far; used to checkpoint speculative closure-body typing (issue #316). */
  private[compiler] def problemCount: Int = diagnostics.problemCount
  def warnings: Seq[CompileWarning] = diagnostics.warnings
  def typedBindings: scala.collection.immutable.Map[AST.Node, TypedAST.Node] = session.global.bindings.allTypedBindings
  def sourceClasses: Array[ClassDefinition] = table_.classes.values.asScala.toArray
  def topClass: String = {
    val module = unit_.module
    val moduleName = if (module != null) module.name else null
    createName(moduleName, Paths.cutExtension(unit_.sourceFile) + "Main")
  }
  private[compiler] def put(astNode: AST.Node, kernelNode: Node): Unit = {
    session.global.bindings.bind(astNode, kernelNode)
  }
  private[compiler] def lookupAST(kernelNode: Node): Option[AST.Node] = session.global.bindings.astOf(kernelNode)
  private[compiler] def lookupKernelNode(astNode: AST.Node): Option[Node] = session.global.bindings.typedOf(astNode)
  /** Typed lookup: returns the typed node bound to `astNode` if it exists and has type `A`. */
  private[compiler] def kernelNodeOf[A <: Node : scala.reflect.ClassTag](astNode: AST.Node): Option[A] =
    lookupKernelNode(astNode).collect { case a: A => a }
  def typedNodeOf(astNode: AST.Node): Option[TypedAST.Node] = lookupKernelNode(astNode)
  private[compiler] def add(className: String, mapper: NameResolver): Unit = session.global.mappers(className) = mapper
  private[compiler] def find(className: String): Option[NameResolver] = session.global.mappers.get(className)
  // Extension method registration
  private[compiler] def registerExtensionDeclaration(decl: AST.ExtensionDeclaration, container: ClassDefinition): Unit = {
    session.global.extensions.registerDeclaration(decl, container)
  }
  private[compiler] def claimExtensionReceiver(resolvedReceiver: String, container: ClassDefinition): Boolean =
    session.global.extensions.claimReceiver(resolvedReceiver, container)
  private[compiler] def registerExtensionMethod(receiverFqcn: String, method: ExtensionMethodDefinition): Unit = {
    session.global.extensions.registerMethod(receiverFqcn, method)
  }
  private[compiler] def lookupExtensionMethods(receiverFqcn: String): Seq[ExtensionMethodDefinition] =
    session.global.extensions.methodsFor(receiverFqcn)
  private def createName(moduleName: String, simpleName: String): String = (if (moduleName != null) moduleName + "." else "") + simpleName
  private def classpath(paths: Seq[String]): String =
    paths.mkString(Systems.pathSeparator)
  private[compiler] def typesOf(arguments: List[AST.Argument]): Option[List[Type]] =
    Option(typeNodes.typesOf(arguments.asJava)).map(_.toList)

  private[compiler] def checkInferredTypeArgumentBounds(typeNode: AST.TypeNode, applied: AppliedClassType): Unit =
    typeNodes.checkInferredTypeArgumentBounds(typeNode, applied)

  private[compiler] def mapFrom(typeNode: AST.TypeNode): Option[Type] =
    Option(typeNodes.mapFrom(typeNode, mapper_, false))

  private[compiler] def mapFrom(typeNode: AST.TypeNode, mapper: NameResolver): Option[Type] =
    Option(typeNodes.mapFrom(typeNode, mapper, false))

  /** Like [[mapFrom]] but for an `extension` block's receiver type specifically: adds a
    * dedicated hint when the receiver looks like `List[T]` with `T` meant as a fresh type
    * parameter (`extension` has no such syntax). See `OnionTypeNodes.on`. */
  private[compiler] def mapFromExtensionReceiver(typeNode: AST.TypeNode): Option[Type] =
    Option(typeNodes.mapFromExtensionReceiver(typeNode, mapper_))

  /** Like [[mapFrom]] but forbids raw generic types (declared/created positions). */
  private[compiler] def mapFromDeclared(typeNode: AST.TypeNode): Option[Type] =
    Option(typeNodes.mapFrom(typeNode, mapper_, true))

  private[compiler] def mapFromDeclared(typeNode: AST.TypeNode, mapper: NameResolver): Option[Type] =
    Option(typeNodes.mapFrom(typeNode, mapper, true))

  private[compiler] inline def openTypeParams[A](scope: TypeParamScope)(inline block: A): A = {
    val prev = typeParams_
    // Most openings add nothing (a method without type parameters inside a class without
    // them); `++` then returns the same scope, and there is nothing to switch.
    if (scope eq prev) block
    else {
      setTypeParams(scope)
      try block
      finally setTypeParams(prev)
    }
  }

  private[compiler] def createTypeParams(nodes: List[AST.TypeParameter]): Seq[TypeParam] =
    typeNodes.createTypeParams(nodes.asJava).asScala.toSeq

  // Accessors below read/write the *active* unit context (session.currentContext); they exist for
  // collaborators that must observe whichever unit is being processed at call time
  // (TypingDiagnostics, NameResolutionContext). Pass-local state is accessed
  // directly through each pass's TypingUnitContext instead.
  private[compiler] def table_ : ClassTable = session.global.table
  private[compiler] def currentDefinition: ClassDefinition = currentUnitContext.currentDefinition
  private[compiler] def mapper_ : NameResolver = currentUnitContext.currentMapper
  private[compiler] def unit_ : AST.CompilationUnit = currentUnitContext.unit
  private[compiler] def typeParams_ : TypeParamScope = currentUnitContext.currentTypeParams
  private[compiler] def setTypeParams(value: TypeParamScope): Unit = currentUnitContext.currentTypeParams = value
  private[compiler] def declaredTypeParams_ : collection.mutable.Map[AST.Node, Seq[TypeParam]] = session.global.declaredTypeParams
  private[compiler] def typeAliases_ : collection.mutable.Map[String, TypeAliasEntry] = session.global.typeAliases.entries
  private[compiler] def typeAliasResolutionStack_ : collection.mutable.Set[String] = session.global.typeAliases.resolutionStack
  private[compiler] def reporter_ : SemanticErrorReporter = diagnostics.reporter
  private[compiler] def warningReporter_ : WarningReporter = diagnostics.warningReporter

  private def currentUnitContext: TypingUnitContext = session.currentContext


}
