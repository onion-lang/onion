package onion.compiler.typing

import scala.jdk.CollectionConverters.*

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.BodyTypingContext

import java.util.{TreeSet => JTreeSet}

/** Collection and callback conversions at the Scala call-resolution boundary. */
abstract class CallTypingContext {
  def overloadRules: Applicability
  def typing: Typing
  def bodyContext: BodyTypingContext
  def body: TypingBody
  def callArguments: CallArgumentOps
  def invocations: InvocationBuilder
  def callLogic: MethodCallLogic
  def reporting: CallReportingOps
  def extensions: ExtensionCalls
  def recordCopies: RecordCopyOps
  def methodTargets: MethodTargetOps
  def memberSelections: MemberSelections
  def instanceCalls: InstanceCalls
  def argumentRetyping: ArgumentRetyping

  private[typing] def reportDuplicateArgument(node: AST.Node, name: String): Unit =
    callLogic.reportDuplicateArgument(node, name)

  private[typing] def retypeArgumentsForExpected(
    sourceType: ObjectType,
    name: String,
    args: Seq[AST.Expression],
    params: Array[Term],
    context: LocalContext,
    filter: Method => Boolean,
    receiverType: Type = null
  ): Option[Array[Term]] =
    Option(argumentRetyping.retypeArguments(sourceType, name, args.toArray, params, context, m => filter(m), receiverType))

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
    Option(argumentRetyping.retypeArgumentsForOverloads(sourceType, name, args.toArray, params, context, m => filter(m), receiverType,
      (ps, m) => resolves(ps, m)))

  private[typing] def isNestedGenericCall(e: AST.Expression): Boolean = argumentRetyping.isNestedGenericCall(e)

  private[typing] def retypeTargetTypedClosures(
    callNode: AST.Node,
    method: Method,
    args: Seq[AST.Expression],
    params: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext,
    expected: Type
  ): Array[Term] =
    argumentRetyping.retypeTargetTypedClosures(callNode, method, args.toArray, params, classSubst, context, expected)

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
    Option(argumentRetyping.resolveArgsAfterFailure(sourceType, name, args.toArray, context, m => filter(m), receiverType))

  private[typing] def selectSingleMethod(
    node: AST.Node,
    targetType: ObjectType,
    name: String,
    methods: Array[Method],
    argTypes: Array[Type]
  ): Option[Method] =
    Option(callLogic.selectSingleMethod(node, targetType, name, methods, argTypes))

  private[typing] def resolveMethodTypeArgs(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type],
    expected: Type
  ): Option[scala.collection.immutable.Map[String, Type]] =
    Option(callLogic.resolveMethodTypeArgs(node, method, params, typeArgs.asJava, classSubst, expected))
      .map(_.asInstanceOf[scala.collection.immutable.Map[String, Type]])

  private[typing] def existsMethodMatching(sourceType: ObjectType, name: String, filter: Method => Boolean): Boolean =
    callLogic.existsMethodMatching(sourceType, name, m => filter(m))

  private[typing] def collectMethodsMatching(
    sourceType: ObjectType,
    name: String,
    candidates: JTreeSet[Method],
    filter: Method => Boolean
  ): Unit =
    callLogic.collectMethodsMatching(sourceType, name, candidates, m => filter(m))

  private[typing] def isInstanceMethod(m: Method): Boolean = (m.modifier & AST.M_STATIC) == 0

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
    callLogic.retypeBeforeBuild(node, method, params, typeArgs.asJava, classSubst, expected, context)
    Option(invocations.buildResolvedCall(node, method, params, typeArgs, classSubst, expected, context,
      expectedArgs => prepareParams(expectedArgs).orNull, finalParams => buildRawCall(finalParams)))
  }

  private[typing] def injectDictionaries(
    node: AST.Node,
    method: Method,
    finalParams: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext
  ): Option[Array[Term]] =
    Option(invocations.injectDictionaries(node, method, finalParams, classSubst, methodSubst, context))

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

  private[typing] def typeMethodCallOnObject(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type = null): Option[Term] =
    Option(instanceCalls.typeMethodCallOnObject(node, target, targetType, params, context, expected))

  private[typing] def mapTypeArgs(typeArgs: List[AST.TypeNode]): Option[Array[Type]] =
    Option(callLogic.mapTypeArgs(typeArgs.asJava))

  private def targetOf(r: Array[AnyRef]): Option[ResolvedMethodTarget] =
    if (r == null) None else Some(new ResolvedMethodTarget(r(0).asInstanceOf[Term], r(1).asInstanceOf[ObjectType]))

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
  private[typing] def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type = null): Either[Boolean, Method] =
    body.tryFindMethod(node, target, name, params, receiver)

  private[typing] def tryZeroArgExtensionAccess(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    Option(extensions.tryZeroArgExtensionAccess(node, name, target, targetType, context, expected))

  private[typing] def tryZeroArgExtensionAccessForSafeNav(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    Option(extensions.tryZeroArgExtensionAccessForSafeNav(node, name, target, targetType, context, expected))

  private[typing] def tryExtensionMethodCallForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Term] =
    Option(callLogic.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected))

  private[typing] def tryExtensionMethodCallWithNamedArgsForSafeNav(
    node: AST.SafeMethodCall,
    target: Term,
    targetType: ObjectType,
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    Option(extensions.namedArgsExtensionCall(node, node.name, node.argsList.asScala.toList, node.typeArgsList.asScala.toList,
      target, targetType, context, expected, true)).map(result => Option(result(0)))

  private[typing] def tryExtensionOperatorMethod(
    node: AST.Node,
    name: String,
    target: Term,
    targetType: ObjectType,
    param: Term,
    expected: Type
  ): Option[Term] =
    Option(extensions.tryExtensionOperatorMethod(node, name, target, targetType, param, expected))

  private[typing] def types(terms: Array[Term]): Array[Type] =
    body.types(terms)

  private[typing] def typeNames(types: Array[Type]): Array[String] =
    body.typeNames(types)

  private[typing] def getter(name: String): String =
    callLogic.getter(name)

  private[typing] def getterBoolean(name: String): String =
    callLogic.getterBoolean(name)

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
  private[typing] def typePreliminaryParams(args: Seq[AST.Expression], context: LocalContext, untypedClosureIndices: Set[Int]): Option[Array[Term]] =
    Option(callLogic.typePreliminaryParams(args.asJava, context, untypedClosureIndices))

  private[typing] def closureSamMatcher(args: Seq[AST.Expression], context: LocalContext): (Int, Type) => Option[Boolean] =
    (i, samType) => args(i) match {
      case c: AST.ClosureExpression => closureMatchesSam(c, context, samType)
      case _ => None
    }
}
