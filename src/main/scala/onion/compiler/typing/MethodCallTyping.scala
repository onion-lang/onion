package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

final class MethodCallTyping(
  private[typing] val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  private lazy val callArguments: CallArgumentOps =
    CallSupports.callArguments(bodyContext, typed(_, _, _), processAssignable, processAssignableForJavaCallee)
  private lazy val invocations: InvocationBuilder = InvocationBuilders.create(new InvocationBuilderHost(typing, this))
  /** The parts below written in Onion (`OnionMethodCalls.on`). */
  private lazy val onion: MethodCallLogic =
    MethodCallParts.methodCallLogic(this, bodyContext, methodCallFallbackSupport)

  private[typing] def reportDuplicateArgument(node: AST.Node, name: String): Unit =
    onion.reportDuplicateArgument(node, name)

  private lazy val reporting: CallReportingOps = CallSupports.reporting(bodyContext)
  private val methodCallFallbackSupport = new MethodCallFallbackSupport(typing, this)
  private lazy val recordCopies: RecordCopyOps = CallSupports.recordCopy(typing, this)
  /** Each kind of call and member reference, typed in Onion (src/main/onion-late/onion/compiler/typing). */
  private lazy val methodTargets: MethodTargetOps = MemberAccesses.targets(new MethodTargetHost(bodyContext))
  private lazy val memberSelectionTyping: MemberSelectionTypingOps = MemberAccesses.selections(new MemberSelectionTypingHost(this))
  private lazy val memberSelections: MemberSelections = MemberSelections.create(new MemberSelectionHost(typing, bodyContext, this))
  private lazy val safeNavigations: SafeNavigations = SafeNavigations.create(new MemberSelectionHost(typing, bodyContext, this))
  private lazy val instanceCalls: InstanceCalls = MethodCallParts.instanceCalls(this, bodyContext, methodCallFallbackSupport)
  private lazy val staticCalls: StaticCalls = MethodCallParts.staticCalls(this)
  private lazy val superCalls: SuperCalls = MethodCallParts.superCalls(this, bodyContext, methodCallFallbackSupport)
  private lazy val unqualifiedCalls: UnqualifiedCalls =
    UnqualifiedCalls.create(new UnqualifiedHost(bodyContext, this, methodCallFallbackSupport, staticCalls))
  private val argumentRetyping = new ArgumentExpectedTypeRetyping(typing, this)

  /**
   * Re-type "malleable" arguments (a generic static/unqualified call or a
   * collection literal) against a uniquely-determined candidate's parameter
   * types, so a generic call in argument position pins its type arguments from
   * the expected type (issue #232). Returns updated params only on a change.
   */
  private[typing] def retypeArgumentsForExpected(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    argumentRetyping.retypeArguments(sourceType, name, args, params, context, filter, receiverType)

  /** See [[ArgumentExpectedTypeRetyping.retypeArgumentsForOverloads]] (#2841). */
  private[typing] def retypeArgumentsForOverloads(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type,
    resolves: (Array[Term], Method) => Boolean
  ): Option[Array[Term]] =
    argumentRetyping.retypeArgumentsForOverloads(sourceType, name, args, params, context, filter, receiverType, resolves)

  private[typing] def isNestedGenericCall(e: AST.Expression): Boolean = argumentRetyping.isNestedGenericCall(e)

  /** See [[ArgumentExpectedTypeRetyping.retypeTargetTypedClosures]] (#3067). */
  private[typing] def retypeTargetTypedClosures(
    callNode: AST.Node,
    method: Method,
    args: Seq[AST.Expression],
    params: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext,
    expected: Type
  ): Array[Term] =
    argumentRetyping.retypeTargetTypedClosures(callNode, method, args, params, classSubst, context, expected)

  /** Whether any of `args` is "malleable" -- see [[ArgumentExpectedTypeRetyping.isMalleable]]. */
  private[typing] def hasMalleableArgs(args: Seq[AST.Expression]): Boolean =
    args.exists(argumentRetyping.isMalleable)

  /**
   * Recover from a malleable argument that failed outright with no expected
   * type (e.g. a bare generic `new X()`) -- see
   * [[ArgumentExpectedTypeRetyping.resolveArgsAfterFailure]].
   */
  private[typing] def resolveArgsAfterFailure(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    argumentRetyping.resolveArgsAfterFailure(sourceType, name, args, context, filter, receiverType)

  /** Select a single method, reporting errors if none found or ambiguous */
  private[typing] def selectSingleMethod(
    node: AST.Node,
    targetType: ObjectType,
    name: String,
    methods: Array[Method],
    argTypes: Array[Type]
  ): Option[Method] =
    Option(onion.selectSingleMethod(node, targetType, name, methods, argTypes))

  /** Resolve method type arguments - explicit if provided, otherwise inferred */
  private[typing] def resolveMethodTypeArgs(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type],
    expected: Type
  ): Option[scala.collection.immutable.Map[String, Type]] =
    Option(onion.resolveMethodTypeArgs(node, method, params, typeArgs, classSubst, expected))
      .map(_.asInstanceOf[scala.collection.immutable.Map[String, Type]])

  private[typing] def resolveInvocation(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type],
    expected: Type
  ): Option[ResolvedMethodInvocation] =
    Option(invocations.methodTypeArguments(node, method, params, typeArgs, classSubst, expected)).map { methodSubst =>
      ResolvedMethodInvocation(methodSubst, TypeSubst.paramArgs(method, classSubst, methodSubst))
    }

  /** Whether any method of `name` accepted by `filter` exists in the hierarchy: the walk of
    * `collectMethodsMatching` with an early exit and no candidate set. */
  private[typing] def existsMethodMatching(sourceType: ObjectType, name: String, filter: Method => Boolean): Boolean =
    onion.existsMethodMatching(sourceType, name, m => filter(m))

  /** Collects methods matching the filter from a type hierarchy into candidates set */
  private[typing] def collectMethodsMatching(
    sourceType: ObjectType,
    name: String,
    candidates: JTreeSet[Method],
    filter: Method => Boolean
  ): Unit =
    onion.collectMethodsMatching(sourceType, name, candidates, m => filter(m))

  /** Filter for instance (non-static) methods */
  private[typing] def isInstanceMethod(m: Method): Boolean = (m.modifier & AST.M_STATIC) == 0

  /** Filter for static methods */
  private[typing] def isStaticMethod(m: Method): Boolean = (m.modifier & AST.M_STATIC) != 0

  /** Information extracted from named arguments */
  // Named argument helpers delegated to ArgumentHelpers object

  /** Process parameters with type checking, returns None on error.
   *  `method`, when given, is the resolved callee: its parameters' nullness is
   *  trusted only when it is Onion-declared (#2116). */
  private[typing] def processParamsWithExpected(
    node: AST.Node,
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method = null
  ): Option[Array[Term]] =
    Option(callArguments.processParamsWithExpected(node, params, expectedArgs, method))

  /** Process parameters with args and expected types, returns None on error */
  private[typing] def processParamsWithArgs(
    args: Seq[AST.Expression],
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method = null
  ): Option[Array[Term]] =
    Option(callArguments.processParamsWithArgs(scala.jdk.javaapi.CollectionConverters.asJava(args), params, expectedArgs, method))

  /**
   * Wrap parameters for vararg method call.
   * If the method is vararg, wraps trailing arguments into an array.
   * Returns the adjusted parameters array.
   */
  private[typing] def wrapVarargParams(
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Array[Term] =
    callArguments.wrapVarargParams(method, params, expectedArgs)

  private[typing] def prepareCallParams(
    node: AST.Node,
    args: Seq[AST.Expression],
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Option[Array[Term]] =
    Option(callArguments.prepareCallParams(node, scala.jdk.javaapi.CollectionConverters.asJava(args), method, params, expectedArgs))

  private[typing] def isAssignableWithBoxing(target: Type, source: Type): Boolean = {
    TypeRelations.isAssignableWithBoxing(target, source, typing.table_)
  }

  private[typing] def buildResolvedCall(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type],
    expected: Type,
    context: LocalContext
  )(
    prepareParams: Array[Type] => Option[Array[Term]],
    buildRawCall: Array[Term] => Term
  ): Option[Term] = {
    // `() -> Option::none()` takes its result type from the call's target type (#3067).
    // The update is made in place: `prepareParams` reads the same array.
    onion.retypeBeforeBuild(node, method, params, typeArgs, classSubst, expected, context)
    Option(invocations.buildResolvedCall(node, method, params, typeArgs, classSubst, expected, context,
      expectedArgs => prepareParams(expectedArgs).orNull, finalParams => buildRawCall(finalParams)))
  }

  /** Fills a `[T: Trait]` method's trailing dictionary slots (written in Onion: `OnionInvocationBuilder.on`). */
  private[typing] def injectDictionaries(
    node: AST.Node,
    method: Method,
    finalParams: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext
  ): Option[Array[Term]] =
    Option(invocations.injectDictionaries(node, method, finalParams, classSubst, methodSubst, context))

  private[typing] def castCall(
    call: Term,
    method: Method,
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type]
  ): Term =
    invocations.castCall(call, method, classSubst, methodSubst)

  private[typing] def normalizeMethodCallTarget(
    node: AST.MethodCall,
    target: Term
  ): Option[ResolvedMethodTarget] =
    targetOf(methodTargets.normalizeMethodCallTarget(node, target))

  private[typing] def normalizeSafeMethodCallTarget(
    node: AST.SafeMethodCall,
    target: Term
  ): Option[ResolvedMethodTarget] =
    targetOf(methodTargets.normalizeSafeMethodCallTarget(node, target))

  private[typing] def normalizeMemberSelectionTarget(
    node: AST.MemberSelection,
    target: Term
  ): Option[ResolvedMemberSelectionTarget] =
    Option(memberSelections.normalizeMemberSelectionTarget(node, target))

  private[typing] def normalizeSafeMemberSelectionTarget(
    node: AST.SafeMemberSelection,
    target: Term
  ): Option[ResolvedMemberSelectionTarget] =
    Option(memberSelections.normalizeSafeMemberSelectionTarget(node, target))

  private[typing] def resolveMemberSelection(
    node: AST.Node,
    targetType: ObjectType,
    name: String,
    reportErrorIfMissing: Boolean = true
  ): Option[ResolvedMemberSelection] =
    Option(memberSelections.resolveMemberSelection(node, targetType, name, reportErrorIfMissing))

  private[typing] def reportMethodNotFound(
    node: AST.Node,
    targetType: AnyRef,
    name: String,
    argTypes: Array[Type],
    isUnqualifiedCall: Boolean = false,
    extensionReceiverHint: ObjectType = null,
    calledStatically: Boolean = false,
    argDisplay: String = null
  ): Unit =
    reporting.reportMethodNotFound(node, targetType, name, argTypes, isUnqualifiedCall, extensionReceiverHint, calledStatically, argDisplay)

  private[typing] def untypedArgumentDisplay(args: List[AST.Expression], pretyped: java.util.IdentityHashMap[AST.Expression, Term]): String =
    reporting.untypedArgumentDisplay(scala.jdk.javaapi.CollectionConverters.asJava(args), pretyped)

  /** Error count so far; a checkpoint before typing a trailing-closure body and a
   *  comparison after tells whether the body itself reported an error, so a
   *  redundant outer method-not-found can be suppressed (issue #316). */
  private[typing] def problemCount: Int = bodyContext.problemCount

  private[typing] def reportAmbiguousMethods(
    node: AST.Node,
    name: String,
    methods: Array[Method],
    argTypes: Array[Type] = null
  ): Unit =
    reporting.reportAmbiguousMethod(node, methods(0), methods(1), name, argTypes)

  private[typing] def reportAmbiguousMethod(
    node: AST.Node,
    first: Method,
    second: Method,
    name: String = null,
    argTypes: Array[Type] = null
  ): Unit =
    reporting.reportAmbiguousMethod(node, first, second, name, argTypes)

  private[typing] def reportAmbiguousSignature(
    node: AST.Node,
    firstAffiliation: AnyRef,
    firstName: String,
    firstArguments: Array[Type],
    secondAffiliation: AnyRef,
    secondName: String,
    secondArguments: Array[Type],
    hint: AnyRef = null
  ): Unit =
    reporting.reportAmbiguousSignature(
      node,
      firstAffiliation,
      firstName,
      firstArguments,
      secondAffiliation,
      secondName,
      secondArguments,
      hint
    )

  private[typing] def reportIllegalMethodCall(
    node: AST.Node,
    method: Method,
    name: String
  ): Unit =
    reporting.reportIllegalMethodCall(node, method, name)

  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Option[Term] =
    Option(memberSelectionTyping.typeMemberSelection(node, context))

  /** Quiet probe variant of [[typeMemberSelection]]; see its doc for why. */
  private[typing] def tryMemberSelectionQuiet(node: AST.MemberSelection, context: LocalContext): Option[Term] =
    Option(memberSelectionTyping.tryMemberSelectionQuiet(node, context))

  def typeMethodCall(node: AST.MethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(instanceCalls.typeMethodCall(node, context, expected))

  private[typing] def typeMethodCallOnObject(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type = null): Option[Term] =
    Option(instanceCalls.typeMethodCallOnObject(node, target, targetType, params, context, expected))

  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(unqualifiedCalls.typeUnqualifiedMethodCall(node, context, expected))

  private[typing] def mapTypeArgs(typeArgs: List[AST.TypeNode]): Option[Array[Type]] =
    Option(onion.mapTypeArgs(typeArgs))

  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term] =
    Option(staticCalls.typeStaticMemberSelection(node))

  /** `Type::class`: a `Class[Type]` (a generic class is its raw type, as in Java's `List.class`). */
  def typeClassLiteral(node: AST.ClassLiteral): Option[Term] = {
    val target = typing.mapFrom(node.typeRef) match {
      case Some(ct: ClassType) => Some(ct)
      case Some(other) =>
        typing.report(INCOMPATIBLE_TYPE, node.typeRef, typing.rootClass, other)
        None
      case None => None
    }
    target.map { target =>
      val raw = target match {
        case applied: AppliedClassType => applied.raw
        case other => other
      }
      val classClass = typing.loadRequired("java.lang.Class")
      new ClassLiteral(node.location, raw, AppliedClassType(classClass, List(raw)))
    }
  }

  private def targetOf(r: Array[AnyRef]): Option[ResolvedMethodTarget] =
    if (r == null) None else Some(ResolvedMethodTarget(r(0).asInstanceOf[Term], r(1).asInstanceOf[ObjectType]))

  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(staticCalls.typeStaticMethodCall(node, context, expected))

  def typeSuperMethodCall(node: AST.SuperMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(superCalls.typeSuperMethodCall(node, context, expected))

  private[typing] def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private[typing] def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term] =
    body.typedTerms(nodes, context)

  private[typing] def closureMatchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] =
    body.closureMatchesSam(node, context, target)

  private[typing] def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  /** Like [[processAssignable]], but for an argument of a Java-declared method (#2116):
   *  the parameter's nullness is unknown, so a null literal does not warn W0012. */
  private[typing] def processAssignableForJavaCallee(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term, suppressNullWarning = true)

  private[typing] def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type = null): Either[Boolean, Method] =
    body.tryFindMethod(node, target, name, params, receiver)

  /** Zero-arg extension property access: `expr.name` resolves `def name: T` in an extension block. */
  private[typing] def tryZeroArgExtensionAccess(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    methodCallFallbackSupport.tryZeroArgExtensionAccess(node, name, target, targetType, context, expected)

  /** Safe-nav variant of `tryZeroArgExtensionAccess`: `expr?.name` resolves `def name: T` in an extension block. */
  private[typing] def tryZeroArgExtensionAccessForSafeNav(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    methodCallFallbackSupport.tryZeroArgExtensionAccessForSafeNav(node, name, target, targetType, context, expected)

  /** Resolve a safe-call (?.) against extension methods, building SafeStaticExtensionCall. */
  private[typing] def tryExtensionMethodCallForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    Option(onion.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected))

  /** Named arguments on a safe call (`s?.f(y = 2, x = 1)`) resolved against extension methods (#3405). */
  private[typing] def tryExtensionMethodCallWithNamedArgsForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    methodCallFallbackSupport.tryExtensionMethodCallWithNamedArgsForSafeNav(node, target, targetType, context, expected)

  /** Resolve an operator convention method via an `extension` block; None on miss. */
  private[typing] def tryExtensionOperatorMethod(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    param: Term,
    expected: Type
  ): Option[Term] =
    methodCallFallbackSupport.tryExtensionOperatorMethod(node, name, target, targetType, param, expected)

  private[typing] def types(terms: Array[Term]): Array[Type] =
    body.types(terms)

  private[typing] def typeNames(types: Array[Type]): Array[String] =
    body.typeNames(types)

  private[typing] def getter(name: String): String =
    onion.getter(name)

  private[typing] def getterBoolean(name: String): String =
    onion.getterBoolean(name)

  /**
   * 名前付き引数を含む引数リストを並べ替えて型付けする
   * @return 成功時は Some(並べ替えられた引数配列), エラー時は None
   */
  private[typing] def processNamedArguments(
    node: AST.Node,
    args: List[AST.Expression],
    method: Method,
    context: LocalContext,
    pretyped: java.util.IdentityHashMap[AST.Expression, Term] = null
  ): Option[Array[Term]] =
    Option(callArguments.processNamedArguments(node, scala.jdk.javaapi.CollectionConverters.asJava(args), method, context, pretyped))

  /**
   * Record `copy` sugar: `p.copy()` (full clone, zero args) and
   * `p.copy(y = 9)` (partial copy via named arguments). `buildRawCall` wraps
   * the resolved `copy` method + final args into the caller's call term
   * (`Call` for a plain access, `SafeCall` for a `?.` access).
   * None: not copy sugar; Some(None): it is, error reported; Some(Some(term)): typed.
   */
  private[typing] def tryRecordCopy(
    node: AST.Node,
    name: String,
    args: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    context: LocalContext,
    target: Term,
    targetType: ObjectType
  )(buildCallOn: (Term, Method, Array[Term]) => Term): Option[Option[Term]] =
  {
    val builder = new CopyCallBuilder {
      def build(receiver: Term, method: Method, params: Array[Term]): Term = buildCallOn(receiver, method, params)
    }
    recordCopies.tryRecordCopy(node, name, scala.jdk.javaapi.CollectionConverters.asJava(args), typeArgs, context, target, targetType, builder) match {
      case null => None
      case outcome => Some(Option(outcome.term))
    }
  }

  // hasNamedArguments delegated to ArgumentHelpers object

  /**
   * Type a safe member selection: expr?.name
   * Returns null if target is null, otherwise accesses the field.
   */
  def typeSafeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Option[Term] =
    Option(safeNavigations.typeSafeMemberSelection(node, context))

  /**
   * Type a safe method call: expr?.method(args)
   * Returns null if target is null, otherwise calls the method.
   */
  def typeSafeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(safeNavigations.typeSafeMethodCall(node, context, expected))

  /**
   * The arguments typed ahead of overload resolution for a call with untyped-parameter
   * closures: null at the closure positions (their parameter types come from the callee),
   * None when any other argument fails to type (already reported).
   */
  private[typing] def typePreliminaryParams(args: Seq[AST.Expression], context: LocalContext, untypedClosureIndices: Set[Int]): Option[Array[Term]] =
    Option(onion.typePreliminaryParams(args, context, untypedClosureIndices))

  /** For overload disambiguation: whether the closure at argument `i` fits a candidate's SAM parameter type. */
  private[typing] def closureSamMatcher(args: Seq[AST.Expression], context: LocalContext): (Int, Type) => Option[Boolean] =
    (i, samType) => args(i) match {
      case c: AST.ClosureExpression => closureMatchesSam(c, context, samType)
      case _ => None
    }
}
