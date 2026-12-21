package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*


import scala.jdk.CollectionConverters.*

private[compiler] final class MethodCallFallbackSupport(
  typing: Typing,
  calls: MethodCallTyping
) {
  private val overloadSupport = new CallOverloadSupport(typing, calls)
  private val extensionMethodFallbackSupport = new ExtensionMethodFallbackSupport(typing, calls)
  private val inOnion: CallFallbackOps =
    CallSupports.fallback(new CallHost(typing, calls, extensionMethodFallbackSupport, overloadSupport))

  def tryExtensionMethodCall(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type,
    reportIfNotFound: Boolean = true
  ): Option[Term] =
    extensionMethodFallbackSupport.tryExtensionMethodCall(node, target, targetType, params, context, expected, reportIfNotFound)

  def tryExtensionMethodCallWithNamedArgs(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    extensionMethodFallbackSupport.tryExtensionMethodCallWithNamedArgs(node, target, targetType, context, expected)

  def tryExtensionMethodCallWithNamedArgsForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    extensionMethodFallbackSupport.tryExtensionMethodCallWithNamedArgsForSafeNav(node, target, targetType, context, expected)

  def hasErasureTwinExtension(targetType: ObjectType, name: String, target: Term = null): Boolean =
    extensionMethodFallbackSupport.hasErasureTwinExtension(targetType, name, target)

  def tryUserExtensionWithTypedArguments(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    extensionMethodFallbackSupport.tryUserExtensionWithTypedArguments(node, target, targetType, params, context, expected)

  def isAmbiguousExtensionCall(targetType: ObjectType, name: String, params: Array[Term], target: Term = null): Boolean =
    extensionMethodFallbackSupport.isAmbiguousExtensionCall(targetType, name, params, target)

  /** Zero-arg extension property access: `expr.name` resolves `def name: T` in an extension block. */
  def tryZeroArgExtensionAccess(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryZeroArgExtensionAccess(node, name, target, targetType, context, expected)

  def tryExtensionMethodCallForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected)

  /** Safe-nav variant of `tryZeroArgExtensionAccess`: `expr?.name` resolves `def name: T` in an extension block. */
  def tryZeroArgExtensionAccessForSafeNav(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryZeroArgExtensionAccessForSafeNav(node, name, target, targetType, context, expected)

  /** Extension-method resolution for the operator-overloading path (`a + b`). */
  def tryExtensionOperatorMethod(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    param: Term,
    expected: Type
  ): Option[Term] =
    extensionMethodFallbackSupport.tryExtensionOperatorMethod(node, name, target, targetType, param, expected)

  def typeMethodCallWithBidirectionalInference(
    node: AST.MethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Term] =
    typeCallWithBidirectionalInferenceCore(
      node, node.name, node.args, node.typeArgs, target, targetType, context, expected, untypedClosureIndices
    )

  /**
   * Instance-method bidirectional inference over the raw call fields, decoupled
   * from the concrete AST node type. Shared by the qualified `obj.m(...)` path
   * (AST.MethodCall) and the unqualified `m(...)` path when it resolves to an
   * instance method on the current class (AST.UnqualifiedMethodCall), which
   * synthesizes a `This`/`OuterThis` target (issue #232).
   */
  def typeCallWithBidirectionalInferenceCore(
    node: AST.Node,
    name: String,
    argList: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int],
    // How the resolved call is built; `super.f(..)` passes its own (#2674). Default: `target.f(..)`.
    buildCall: (Method, Array[Term]) => Option[Term] = null
  ): Option[Term] =
    if (inOnion != null && !StandIns.forced) {
      val builder =
        if (buildCall == null) null
        else new ResolvedCallBuilder {
          def build(method: Method, params: Array[Term]): Term = buildCall(method, params).orNull
        }
      Option(inOnion.typeCallCore(node, name, scala.jdk.javaapi.CollectionConverters.asJava(argList), argList, target, targetType, context, expected,
        untypedClosureIndices, builder))
    } else standInTypeCallCore(node, name, argList, typeArgs, target, targetType, context, expected, untypedClosureIndices, buildCall)

  private def standInTypeCallCore(
    node: AST.Node,
    name: String,
    argList: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int],
    buildCall: (Method, Array[Term]) => Option[Term]
  ): Option[Term] = {
    val args = argList

    // Checkpoint the error count before any (trailing-)closure body is typed.
    // If resolution later fails to match a method but the closure body itself
    // reported a fresh error, the method genuinely exists and only its closure
    // argument is broken; the outer method-not-found would then be a misleading
    // avalanche error, so suppress it and let the real body error stand (#316).
    // A well-typed closure argument leaves the count unchanged, so a genuinely
    // absent method (e.g. `xs.nonExistentMethod { x => x + 1 }`) still errors.
    val problemsBeforeClosures = calls.problemCount
    def closureBodyReportedError: Boolean = calls.problemCount > problemsBeforeClosures

    val preliminaryParams = calls.typePreliminaryParams(args, context, untypedClosureIndices) match {
      case Some(params) => params
      case None => return None
    }

    // Report the outer method-not-found only if no closure body already errored
    // (see #316): a broken closure body makes the outer report redundant.
    // A lambda argument has no type of its own here; name every argument so the call does
    // not read as `foo()` (#3538).
    def reportNotFound(argTypes: Array[Type]): Unit =
      if (!closureBodyReportedError) {
        val display =
          if (!args.exists(a => a.isInstanceOf[AST.ClosureExpression] || a.isInstanceOf[AST.NamedArgument])) null
          else {
            val pretyped = new java.util.IdentityHashMap[AST.Expression, Term]()
            args.zipWithIndex.foreach { case (a, i) => if (preliminaryParams(i) != null) pretyped.put(a, preliminaryParams(i)) }
            calls.untypedArgumentDisplay(args, pretyped)
          }
        calls.reportMethodNotFound(node, targetType, name, argTypes, argDisplay = display)
      }

    // Extension-method fallback only applies to an explicit `obj.m(...)` call
    // (AST.MethodCall). A synthesized `this`/`OuterThis` target from the
    // unqualified path must not attempt it; when no instance method matches, its
    // caller resolves the remaining unqualified fallbacks (static-import,
    // callable-value, top-level static) instead.
    def extensionFallback(argTypes: Array[Type]): Option[Term] = node match {
      case mc: AST.MethodCall =>
        extensionMethodFallbackSupport.tryExtensionMethodCallBidirectional(
          mc, target, targetType, context, expected, untypedClosureIndices
        ) match {
          case some @ Some(_) => some
          case None =>
            reportNotFound(argTypes)
            None
        }
      case _ =>
        reportNotFound(argTypes)
        None
    }

    // The (receiver, name) candidate set is memoized per compilation (the same array the
    // eager path uses); only the instance-method filter is applied here.
    val allCandidates = MethodResolution.candidatesOf(targetType, name, typing.table_)
    val candidates = new java.util.ArrayList[Method](allCandidates.length)
    var ci = 0
    while (ci < allCandidates.length) {
      if (calls.isInstanceMethod(allCandidates(ci))) candidates.add(allCandidates(ci))
      ci += 1
    }

    // An inaccessible (inherited private) overload never wins over an accessible one (#3160).
    if (buildCall == null && candidates.size > 1 &&
        candidates.asScala.exists(m => MemberAccess.isMemberAccessible(m, typing.currentDefinition, target.`type`)))
      candidates.removeIf(m => !MemberAccess.isMemberAccessible(m, typing.currentDefinition, target.`type`))

    if (candidates.isEmpty) {
      return extensionFallback(Array[Type]())
    }

    val nonClosureTypes = preliminaryParams.zipWithIndex.collect {
      case (term, i) if term != null => (i, term.`type`)
    }.toMap

    val applicableMethods = overloadSupport.collectPartialInstanceApplicables(
      target.`type`,
      candidates.asScala,
      node,
      preliminaryParams,
      expected
    )

    if (applicableMethods.isEmpty) {
      return extensionFallback(nonClosureTypes.values.toArray)
    }

    val disambiguated = overloadSupport.disambiguateClosureOverloads(
      applicableMethods,
      untypedClosureIndices,
      calls.closureSamMatcher(args, context)
    )

    // Only when the parameters leave a tie: a function type then beats a SAM interface.
    val closureArities = untypedClosureIndices.toSeq.flatMap { i =>
      if (i >= args.length) None
      else args(i) match {
        case c: AST.ClosureExpression => Some(i -> c.args.length)
        case b: AST.BlockExpression => b.elements match {
          case List(c: AST.ClosureExpression) => Some(i -> c.args.length)
          case _ => None
        }
        case _ => None
      }
    }.toMap
    val selection = overloadSupport.selectMostSpecificApplicable(disambiguated, nonClosureTypes.keys.toSeq.sorted) match {
      case CandidateSelection.Ambiguous(_, _) =>
        overloadSupport.selectMostSpecificApplicable(
          overloadSupport.preferDirectLambdaSlots(disambiguated, closureArities),
          nonClosureTypes.keys.toSeq.sorted
        )
      case other => other
    }
    val method = selection match {
      case CandidateSelection.Selected(selected) =>
        selected.method
      case CandidateSelection.Ambiguous(first, second) =>
        calls.reportAmbiguousMethod(node, first.method, second.method, name,
          preliminaryParams.map(t => if (t == null) null else t.`type`))
        return None
      case CandidateSelection.NoMatch =>
        reportNotFound(nonClosureTypes.values.toArray)
        return None
    }
    // The eager path reports E0013 for a method the caller may not name; without this a
    // private method taking an untyped lambda compiled and threw IllegalAccessError (#2916).
    // A `super.f(..)` caller passes `buildCall` and checks access itself.
    if (buildCall == null && !MemberAccess.isMemberAccessible(method, typing.currentDefinition, target.`type`)) {
      typing.report(SemanticError.METHOD_NOT_ACCESSIBLE, node, method.affiliation, name, method.arguments, typing.currentDefinition)
      return None
    }
    val classSubst =TypeSubstitution.hierarchySubstitution(target.`type`, method.affiliation, TypeSubstitution.isSelfReceiver(target))
    // Preserve positions of the resolved (non-closure) arguments — closure slots
    // stay null — so each unifies against its own formal parameter. Collapsing
    // them shifted a determining argument that follows a closure onto the wrong
    // formal, leaving its type variable unbound (#256).
    // A lambda like `() -> Option::none()` takes its result type from the call's target
    // type, not the other way round (#3067).
    val positionalKnownParams =
      calls.retypeTargetTypedClosures(node, method, args, preliminaryParams, classSubst, context, expected)
    val preliminaryMethodSubst = GenericMethodTypeArguments.inferWithoutDefaults(
      typing, node, method, positionalKnownParams, classSubst, expected
    )
    val preliminaryExpectedArgs = method.arguments.map { argType =>
      TypeSubstitution.substituteType(argType, classSubst, preliminaryMethodSubst, defaultToBound = false)
    }

    val finalParams = new Array[Term](args.length)
    var hasError = false

    for (i <- args.indices) {
      if (untypedClosureIndices.contains(i)) {
        val expectedType = if (i < preliminaryExpectedArgs.length) preliminaryExpectedArgs(i) else null
        calls.typed(args(i), context, expectedType) match {
          case Some(term) => finalParams(i) = term
          case None =>
            hasError = true
            finalParams(i) = null
        }
      } else {
        finalParams(i) = positionalKnownParams(i)
      }
    }

    if (hasError) return None

    if ((method.modifier & AST.M_STATIC) != 0) {
      calls.reportIllegalMethodCall(node, method, name)
      return None
    }

    val finalMethodSubst = GenericMethodTypeArguments.infer(typing, node, method, finalParams, classSubst, expected)
    val finalExpectedArgs = TypeSubst.paramArgs(method, classSubst, finalMethodSubst)

    for {
      prepared <- calls.prepareCallParams(node, argList, method, finalParams, finalExpectedArgs)
      // A `[T: Trait]` method's dictionaries, as the eager path injects them (#3228).
      finalProcessedParams <- calls.injectDictionaries(node, method, prepared, classSubst, finalMethodSubst, context)
      call <- if (buildCall == null) Some(new Call(target, method, finalProcessedParams)) else buildCall(method, finalProcessedParams)
    } yield {
      val castType = TypeSubst.result(method.returnType, classSubst, finalMethodSubst)
      TypeSubst.withCast(call, castType)
    }
  }

}
