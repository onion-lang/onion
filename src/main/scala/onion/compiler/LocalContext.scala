/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler

import toolbox.SymbolGenerator
import scala.collection.mutable

/**
 * Local Variable Context for Type Checking
 *
 * This class manages local variable scopes during type checking, providing:
 *   - Variable lookup and binding
 *   - Scope nesting (frames and scopes)
 *   - Closure variable tracking
 *   - Usage tracking for unused variable warnings
 *   - Return type inference for closures
 *
 * == Scope Management ==
 *
 * LocalContext manages two levels of scoping:
 *   - '''Frames''': Major scope boundaries (methods, closures)
 *   - '''Scopes''': Minor scope boundaries (blocks, loops)
 *
 * == Null-Safe Variants ==
 *
 * Methods that may return null have Option-returning variants:
 *   - `lookup` → `lookupOpt`
 *   - `lookupOnlyCurrentScope` → `lookupOnlyCurrentScopeOpt`
 *
 * New code should prefer the *Opt variants for safer null handling.
 *
 * @author Kota Mizushima
 */
class LocalContext {
  private var contextFrame = new LocalFrame(null)
  private val generator = new SymbolGenerator("symbol#")
  private val boxedVariables = scala.collection.mutable.Set[String]()
  private val usageTracker = new VariableUsageTracker()
  private var returnTypeCollector: mutable.Buffer[TypedAST.Type] = null

  // Smart cast: type narrowing information
  // Maps variable names to their narrowed types (only for immutable variables)
  private var narrowings: Map[String, TypedAST.Type] = Map.empty

  // Flow-sensitive smart cast for MUTABLE (`var`) locals. Unlike `narrowings`
  // (which applies only to effectively-final bindings and is ignored for a
  // mutable binding), a flow narrowing applies even to a reassignable var,
  // because the caller has already verified that the var is not reassigned
  // between the check and the guarded region (issues #288/#289). It must be
  // dropped as soon as the var is reassigned on the path (see clearFlowNarrowing,
  // called from assignment typing) and is bounded to a region by save/restore.
  private var flowNarrowings: Map[String, TypedAST.Type] = Map.empty
  private var returnTypeCollectionDepth: Int = 0
  var isClosure: Boolean                     = false
  /** Set while a contract clause is typed; None everywhere else (RFC #2557). */
  var contractScope: Option[ContractScope]   = None
  /**
   * Set only while the guard of a method is typed under `--contracts runtime` (RFC #2557): every
   * `old(e)` in an `ensures` is then evaluated once at entry into a local of its own, and the clause
   * refers to that local. The pairs are the slot and the typed `e`, in the order they were met.
   */
  var oldSaves: Option[scala.collection.mutable.ArrayBuffer[(Int, TypedAST.Term)]] = None
  var isStatic: Boolean                      = false
  var isGlobal: Boolean                      = false
  // Top-level `val`/`var` declarations become static fields (which get a
  // constructor/JVM default), so an uninitialized top-level `val` is allowed.
  // Inside a method/closure body a `val` with no initializer can never be
  // usefully assigned (reassignment is E0036), so it is rejected (issue #280).
  // The top-level typing context sets this to true.
  var allowUninitializedLocal: Boolean       = false
  var method: TypedAST.Method                     = _
  var constructor: TypedAST.ConstructorDefinition = _
  private var isMethod: Boolean = false
  private var loopDepth: Int = 0

  // Names that are reassigned (`=`, compound-assign, `++`/`--`) somewhere in the
  // enclosing body. Computed once from the whole method/closure/top-level body
  // via AssignedVariableScanner. A `var` local whose name is NOT in this set is
  // never reassigned and can therefore be treated as effectively-final for
  // smart-cast purposes (issue #273), mirroring the parameter/foreach (#253)
  // treatment. `null` means "unknown" — the conservative default that keeps
  // every `var` mutable, preserving prior behavior.
  private var reassignedNames: Set[String] = null

  // Statements run before the body: copy a shared (boxed) parameter out of its argument slot.
  private val prologue = scala.collection.mutable.ListBuffer[TypedAST.ActionStatement]()
  def addParameterPrologue(statement: TypedAST.ActionStatement): Unit = prologue += statement
  def parameterPrologue: List[TypedAST.ActionStatement] = prologue.toList

  def setReassignedNames(names: Set[String]): Unit = {
    reassignedNames = names
  }

  /**
   * True when the local name may be reassigned, so smart casts must not narrow
   * it. When the reassignment set has not been computed (null), every name is
   * treated as reassignable — the safe, behavior-preserving default.
   */
  def isReassigned(name: String): Boolean =
    reassignedNames == null || reassignedNames.contains(name)

  def setGlobal(isGlobal: Boolean): Unit = {
    this.isGlobal = isGlobal
  }

  def setClosure(isClosure: Boolean): Unit = {
    this.isClosure = isClosure
  }

  def setStatic(isStatic: Boolean): Unit = {
    this.isStatic = isStatic
  }

  def newName: String = {
    generator.generate
  }

  def returnType: TypedAST.Type = {
    if (isMethod) {
      method.returnType
    } else {
      TypedAST.BasicType.VOID
    }
  }

  /** True while typing a closure body whose result was inferred as `void` but whose synthesized
   *  method returns a reference type: a bare `return` then returns `null` (#3041). */
  var bareReturnYieldsNull: Boolean = false

  def setMethod(method: TypedAST.Method): Unit = {
    this.method = method
    this.isMethod = true
  }

  def setConstructor(constructor: TypedAST.ConstructorDefinition): Unit = {
    this.constructor = constructor
    this.isMethod = false
  }

  /**
   * A fresh context for the same method or constructor, with none of its parameters bound.
   * A default argument is spliced into each call site, where the callee's parameters do not
   * exist, so it must not see them.
   */
  def withoutParameters: LocalContext = {
    val fresh = new LocalContext
    fresh.isStatic = isStatic
    fresh.method = method
    fresh.constructor = constructor
    fresh.isMethod = isMethod
    fresh
  }

  /** Save current method context for later restoration */
  def saveMethodContext(): (TypedAST.Method, Boolean) = (method, isMethod)

  /** Restore method context from saved state */
  def restoreMethodContext(saved: (TypedAST.Method, Boolean)): Unit = {
    this.method = saved._1
    this.isMethod = saved._2
  }

  def openFrame[A](block: => A): A = try {
    contextFrame = new LocalFrame(contextFrame)
    block
  } finally {
    contextFrame = contextFrame.parent
  }

  def depth: Int = {
    if (contextFrame == null) {
      -1
    } else {
      contextFrame.depth
    }
  }

  def getContextFrame: LocalFrame = {
    contextFrame
  }

  def setContextFrame(frame: LocalFrame): Unit = {
    this.contextFrame = frame
  }

  def openScope[A](body: => A): A = contextFrame.open(body)

  private var labelStack: List[String] = Nil

  /** Registers a loop label for the dynamic extent of its translation. */
  def openLabeledLoop[A](name: String)(body: => A): A = {
    labelStack = name :: labelStack
    try body
    finally labelStack = labelStack.tail
  }

  def hasLabel(name: String): Boolean = labelStack.contains(name)

  /** Labels of enclosing labeled loops, for "did you mean" suggestions on an unbound label. */
  def labels: Array[String] = labelStack.toArray

  def openLoop[A](body: => A): A = {
    loopDepth += 1
    try body
    finally loopDepth -= 1
  }

  def inLoop: Boolean = loopDepth > 0

  // Bindings a clause typed here must not see (#2633): a class's `history`, re-typed over a
  // method's guard frame, speaks about the object's fields, not the method's parameters. The
  // bindings are hidden, not their names, so a `val`, `case` or lambda parameter that the clause
  // itself binds under a parameter's name still resolves to itself.
  private var hiddenBindings: Set[(LocalFrame, Int)] = Set.empty

  private def frameAt(frameIndex: Int): LocalFrame = {
    var f = contextFrame
    var i = frameIndex
    while (i > 0 && f != null) { f = f.parent; i -= 1 }
    f
  }

  private def isHidden(binding: ClosureLocalBinding): Boolean =
    binding != null && hiddenBindings.nonEmpty && hiddenBindings.exists { case (frame, index) =>
      (frame eq frameAt(binding.frameIndex)) && index == binding.index
    }

  /** Types `body` with the bindings `names` resolve to now hidden: a lookup that reaches one finds nothing. */
  def withHidden[A](names: Set[String])(body: => A): A = {
    val saved = hiddenBindings
    hiddenBindings = saved ++ names.flatMap { n =>
      Option(contextFrame.lookup(n)).map(b => (frameAt(b.frameIndex), b.index))
    }
    try body finally hiddenBindings = saved
  }

  def lookup(name: String): ClosureLocalBinding = {
    val found = lookupVisible(name)
    if isHidden(found) then null else found
  }

  private def lookupVisible(name: String): ClosureLocalBinding = {
    if readingArgumentSlots then
      val slot = contextFrame.lookup(name + "#arg")
      if slot != null then return slot
    contextFrame.lookup(name)
  }

  /** Option-returning version of lookup for safer null handling */
  def lookupOpt(name: String): Option[ClosureLocalBinding] = {
    Option(lookup(name))
  }

  // While true, a shared parameter names its argument slot: a constructor's delegation
  // arguments (`: this(n)`) run before the prologue fills the boxed copy (#2335).
  private var readingArgumentSlots = false

  def withArgumentSlots[A](body: => A): A = {
    val saved = readingArgumentSlots
    readingArgumentSlots = true
    try body finally readingArgumentSlots = saved
  }

  /**
   * Gets all variable names visible from the current scope.
   */
  def allNames: Set[String] = {
    if (contextFrame == null) Set.empty
    else contextFrame.allNames.filterNot(n => n.contains("#") || isHidden(contextFrame.lookup(n))) // synthetic slots (`n#arg`) are not names a user can write
  }

  /**
   * What a body typed here sees of its surroundings: the type of each visible name and the
   * narrowings in force. A closure typed twice under equal views types the same way, so this
   * is part of the key when its typing is memoized; a captured variable's type can differ
   * between two overloads an enclosing lambda is tried against (#2447).
   */
  def typingView: (Map[String, TypedAST.Type], Map[String, TypedAST.Type], Map[String, TypedAST.Type]) =
    (allNames.iterator.map(name => name -> lookup(name).tp).toMap, narrowings, flowNarrowings)

  /** [[typingView]] restricted to `names`, the names a piece of source mentions: a body
   *  typed twice types the same way when these agree, and a key that leaves out the names it
   *  never reads lets a nested call reuse its result under every enclosing overload (#2452). */
  def typingViewFor(names: Set[String]): (Map[String, TypedAST.Type], Map[String, TypedAST.Type], Map[String, TypedAST.Type]) =
    (allNames.iterator.filter(names).map(name => name -> lookup(name).tp).toMap,
      narrowings.filter(e => names(e._1)), flowNarrowings.filter(e => names(e._1)))

  /** Records that the immutable local `name` holds a boxed value that is never null (#3610). */
  def markKnownNonNull(name: String): Unit = {
    val binding = contextFrame.scope.lookup(name)
    if (binding != null && !binding.isMutable) binding.knownNonNull = true
  }

  /** Whether a read of `name` is a known non-null boxed value (#3610). */
  def isKnownNonNull(name: String): Boolean = {
    val binding = contextFrame.lookupBinding(name)
    binding != null && !binding.isMutable && binding.knownNonNull
  }

  /** Records that the local `name` was declared with `def` in a block (#3684). */
  def markLocalFunction(name: String): Unit = {
    val binding = contextFrame.scope.lookup(name)
    if (binding != null) binding.isLocalFunction = true
  }

  /** Whether `name`, as visible here (also from a closure), is a local function (#3684). */
  def isLocalFunction(name: String): Boolean = {
    if (lookup(name) == null) return false
    val binding = contextFrame.lookupBinding(name)
    binding != null && binding.isLocalFunction
  }

  /** Records that the immutable local `name` holds a collection Onion made (RFC #3612). */
  def markElementsNonNull(name: String): Unit = {
    val binding = contextFrame.scope.lookup(name)
    if (binding != null && !binding.isMutable) binding.elementsNonNull = true
  }

  /** Whether `name` is an immutable local holding a collection Onion made (RFC #3612). */
  def hasElementsNonNull(name: String): Boolean = {
    val binding = contextFrame.lookupBinding(name)
    binding != null && !binding.isMutable && binding.elementsNonNull
  }

  def lookupOnlyCurrentScope(name: String): ClosureLocalBinding = {
    contextFrame.lookupOnlyCurrentScope(name)
  }

  /** Option-returning version of lookupOnlyCurrentScope for safer null handling */
  def lookupOnlyCurrentScopeOpt(name: String): Option[ClosureLocalBinding] = {
    Option(contextFrame.lookupOnlyCurrentScope(name))
  }

  /**
   * Checks if a variable with the given name exists in an outer scope (not the current scope).
   * Returns the location of the shadowed variable, or None if not shadowing.
   */
  def checkShadowing(name: String): Option[Location] = {
    contextFrame.lookupInOuterScopes(name)
  }

  def add(name: String, `type` : TypedAST.Type): Int = {
    add(name, `type`, isMutable = true)
  }

  def add(name: String, `type`: TypedAST.Type, isMutable: Boolean): Int = {
    val isBoxed = boxedVariables.contains(name)
    contextFrame.add(name, `type`, isMutable, isBoxed)
  }

  /**
   * Adds a variable that is never boxed, whatever names were marked boxed. A lambda's
   * parameter arrives in its slot unboxed; the boxed names belong to the enclosing method.
   */
  def addUnboxed(name: String, `type`: TypedAST.Type, isMutable: Boolean): Int =
    contextFrame.add(name, `type`, isMutable, isBoxed = false)

  def add(`type` : TypedAST.Type): String = {
    val name = newName
    contextFrame.add(name, `type`, isMutable = true, isBoxed = false)
    name
  }

  /**
   * Mark a variable as needing to be boxed (for closure capture)
   */
  def markAsBoxed(name: String): Unit = {
    boxedVariables += name
  }

  /**
   * Mark multiple variables as needing to be boxed
   */
  def markAsBoxed(names: Set[String]): Unit = {
    boxedVariables ++= names
  }

  /**
   * Check if a variable is boxed
   */
  def isBoxed(name: String): Boolean = {
    boxedVariables.contains(name)
  }

  // Variable usage tracking

  /**
   * Records a variable declaration for unused variable detection.
   */
  def recordDeclaration(name: String, location: Location, isParameter: Boolean = false): Unit = {
    usageTracker.recordDeclaration(name, location, isParameter)
  }

  /**
   * Records that a variable was used.
   */
  def recordUsage(name: String): Unit = {
    usageTracker.recordUsage(name)
  }

  /**
   * While a default argument is typed: the names of its parameter and the parameters after
   * it, which the default cannot read (only the earlier ones are bound). Such a name is
   * reported as one of them even if a field or top-level `val` shares it.
   */
  var laterParameterNames: Set[String] = Set.empty

  /** Every name recorded as used in this context so far. */
  def usedNames: scala.collection.Set[String] = usageTracker.usedNames

  // Declarations whose type could not be determined (the initializer failed to
  // type, and no explicit type was given). The name is NOT bound -- binding it
  // at some placeholder type just trades "variable not found" noise for
  // wrong-type noise on the placeholder. Instead the name is remembered so a
  // later reference can stay silent: the root cause is already reported, and
  // repeating "variable is not found" once per use is both misleading (the
  // variable *is* declared) and drowns out the real error (issue #333).
  private val failedDeclarations = scala.collection.mutable.HashSet[String]()

  def recordFailedDeclaration(name: String): Unit = failedDeclarations += name

  def isFailedDeclaration(name: String): Boolean = failedDeclarations.contains(name)

  /**
   * Gets all unused local variables (not parameters).
   */
  def unusedLocalVariables: Seq[VariableDecl] = {
    usageTracker.unusedLocalVariables
  }

  /**
   * Gets all unused parameters.
   */
  def unusedParameters: Seq[VariableDecl] = {
    usageTracker.unusedParameters
  }

  /**
   * Clears usage tracking data (call when starting a new method/function).
   */
  def clearUsageTracking(): Unit = {
    usageTracker.clear()
  }

  // Collections nest: inferring an inner lambda's return type while the outer
  // one is still collecting must give the outer one its buffer back (#3235).
  private var savedReturnTypeCollections: List[(mutable.Buffer[TypedAST.Type], Int)] = Nil

  def startReturnTypeCollection(): mutable.Buffer[TypedAST.Type] = {
    savedReturnTypeCollections = (returnTypeCollector, returnTypeCollectionDepth) :: savedReturnTypeCollections
    val buf = mutable.ArrayBuffer[TypedAST.Type]()
    returnTypeCollector = buf
    returnTypeCollectionDepth = 0
    buf
  }

  def stopReturnTypeCollection(): Unit = savedReturnTypeCollections match {
    case (buf, depth) :: rest =>
      returnTypeCollector = buf
      returnTypeCollectionDepth = depth
      savedReturnTypeCollections = rest
    case Nil =>
      returnTypeCollector = null
      returnTypeCollectionDepth = 0
  }

  def hasReturnTypeCollector: Boolean = returnTypeCollector != null

  def collectingReturnTypes: Boolean =
    returnTypeCollector != null && returnTypeCollectionDepth == 0

  def pushReturnTypeCollectionDepth(): Unit = {
    if (returnTypeCollector != null) returnTypeCollectionDepth += 1
  }

  def popReturnTypeCollectionDepth(): Unit = {
    if (returnTypeCollector != null && returnTypeCollectionDepth > 0) returnTypeCollectionDepth -= 1
  }

  def collectReturnType(tp: TypedAST.Type): Unit = {
    if (collectingReturnTypes && tp != null) returnTypeCollector += tp
  }

  def collectedReturnTypes: Seq[TypedAST.Type] =
    if (returnTypeCollector == null) Seq.empty else returnTypeCollector.toSeq

  // ========== Smart Cast (Type Narrowing) ==========

  /**
   * Gets the effective type for a variable, considering smart casts.
   * Returns the narrowed type if available, otherwise the declared type.
   * Smart casts only apply to immutable (val) variables.
   */
  def getEffectiveType(name: String): TypedAST.Type = {
    val binding = lookup(name)
    if (binding == null) return null
    // A flow-sensitive narrowing applies even to a mutable var: the analysis
    // that installed it proved the var is non-null (and not reassigned) at this
    // point on the path (issues #288/#289).
    flowNarrowings.get(name) match {
      case Some(t) => return t
      case None =>
    }
    // Mutable variables are otherwise not subject to smart cast (could be reassigned)
    if (binding.isMutable) return binding.tp
    narrowings.getOrElse(name, binding.tp)
  }

  /**
   * The narrowed type recorded for a name that has no local binding — i.e. an
   * implicitly-accessed `val` field narrowed by a null check. Returns None when
   * there is no narrowing. (When a local of the same name exists, a bare name
   * resolves to the local, not the field, so this is only consulted for fields.)
   */
  def getFieldNarrowing(name: String): Option[TypedAST.Type] = narrowings.get(name)

  /** The flow narrowing recorded for a name, if any (a top-level `var` field has no binding). */
  def getFlowNarrowing(name: String): Option[TypedAST.Type] = flowNarrowings.get(name)

  /** The names that carry a flow narrowing at this point of the path. */
  def flowNarrowedNames: Set[String] = flowNarrowings.keySet

  /**
   * Adds a type narrowing for a variable.
   * Used when an is-check or null-check narrows the type.
   */
  def addNarrowing(name: String, tp: TypedAST.Type): Unit =
    narrowings = narrowings + (name -> tp)

  /**
   * Clears the type narrowing for a variable.
   * Used when a variable is reassigned.
   */
  def clearNarrowing(name: String): Unit =
    narrowings = narrowings - name

  /**
   * Adds a flow-sensitive narrowing for a mutable (`var`) local. The caller must
   * have verified the var is non-null at the guarded point and is not reassigned
   * between the check and the guarded region (issues #288/#289).
   */
  def addFlowNarrowing(name: String, tp: TypedAST.Type): Unit =
    if (!closureAssignedNames.contains(name)) flowNarrowings = flowNarrowings + (name -> tp)

  // Names a lambda in the current body assigns. A call of that lambda between the null
  // check and the use can null the var, so a check never narrows it (#3500).
  private var closureAssignedNames: Set[String] = Set.empty
  def addClosureAssignedNames(names: Set[String]): Unit =
    closureAssignedNames = closureAssignedNames ++ names

  /**
   * Drops any flow-sensitive narrowing for a name. Called when the var is
   * reassigned on the path (a reassignment invalidates a flow narrowing).
   */
  def clearFlowNarrowing(name: String): Unit =
    if (flowNarrowings.contains(name)) flowNarrowings = flowNarrowings - name

  /**
   * Runs `block` with all flow-sensitive narrowings suppressed, restoring them
   * afterwards. Used when typing a closure body: a flow narrowing is only valid
   * on a straight-line path with no intervening reassignment, but a closure can
   * be stored and invoked at an arbitrary later time (after the captured var has
   * been reassigned), so its body must see the var's declared type, not the
   * flow-narrowed one. The whole-scope `narrowings` (effectively-final locals,
   * `val`s, fields) stay in effect — those can never be reassigned.
   */
  def withoutFlowNarrowings[A](block: => A): A = {
    val saved = flowNarrowings
    flowNarrowings = Map.empty
    try block
    finally flowNarrowings = saved
  }

  /**
   * A closure body is compiled into its own synthesized method with no
   * enclosing loop, so a `break`/`continue` lexically inside a lambda cannot
   * reach a loop that merely encloses the lambda expression in the source.
   * Suppress the surrounding loop/label context for the dynamic extent of
   * typing the closure body, so `break`/`continue` there is correctly flagged
   * as outside a loop (E0048/E0049) instead of reaching codegen and crashing.
   */
  def withoutLoopContext[A](block: => A): A = {
    val savedDepth = loopDepth
    val savedLabels = labelStack
    loopDepth = 0
    labelStack = Nil
    try block
    finally {
      loopDepth = savedDepth
      labelStack = savedLabels
    }
  }

  /** Snapshot of both narrowing maps, used to bound narrowings to a region. */
  final case class NarrowingSnapshot(
    narrowings: Map[String, TypedAST.Type],
    flowNarrowings: Map[String, TypedAST.Type]
  )

  /**
   * Saves the current narrowing state.
   * Used before entering a branch to allow restoration after.
   */
  def saveNarrowings(): NarrowingSnapshot = NarrowingSnapshot(narrowings, flowNarrowings)

  /**
   * Restores a previously saved narrowing state.
   * Used after exiting a branch to restore the pre-branch state.
   */
  def restoreNarrowings(saved: NarrowingSnapshot): Unit = {
    narrowings = saved.narrowings
    flowNarrowings = saved.flowNarrowings
  }

}

