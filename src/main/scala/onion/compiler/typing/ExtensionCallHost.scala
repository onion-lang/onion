package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing

import scala.jdk.CollectionConverters.*

/**
 * A call typed against `extension` methods: `OnionExtensionCalls.on` implements it;
 * [[ExtensionMethodFallbackSupport]] keeps its Scala bodies as the stand-in. Null stands for
 * None; an `Option[Option[Term]]` crosses as an array (null: not handled; one element, null
 * when the error has been reported).
 */
trait ExtensionCalls {
  def hasErasureTwinExtension(targetType: ObjectType, name: String, target: Term): Boolean
  def tryUserExtensionWithTypedArguments(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                         context: LocalContext, expected: Type): Array[Term]
  def isAmbiguousExtensionCall(targetType: ObjectType, name: String, params: Array[Term], target: Term): Boolean
  def tryExtensionMethodCall(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                             context: LocalContext, expected: Type, reportIfNotFound: Boolean): Term
  def namedArgsExtensionCall(node: AST.Node, name: String, nodeArgs: List[AST.Expression], typeArgs: List[AST.TypeNode],
                             target: Term, targetType: ObjectType, context: LocalContext, expected: Type, safe: Boolean): Array[Term]
  def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term, expected: Type): Term
  def tryExtensionMethodCallForSafeNav(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                       context: LocalContext, expected: Type): Term
  def tryZeroArgExtensionAccessForSafeNav(node: AST.Node, name: String, target: Term, targetType: ObjectType,
                                          context: LocalContext, expected: Type): Term
  def tryZeroArgExtensionAccess(node: AST.Node, name: String, target: Term, targetType: ObjectType,
                                context: LocalContext, expected: Type): Term
  def tryExtensionMethodCallBidirectional(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext,
                                          expected: Type, untypedClosureIndices: Array[Int]): Term
}

object ExtensionCalls {
  private val chosen: Class[?] =
    if (System.getProperty("onion.extensioncalls", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionExtensionCalls")
      catch { case _: ClassNotFoundException => null }
  def create(host: ExtensionCallHost, candidates: ExtensionCandidates): ExtensionCalls =
    if (chosen == null || candidates == null) null
    else chosen.getConstructor(classOf[ExtensionCallHost], classOf[ExtensionCandidates]).newInstance(host, candidates).asInstanceOf[ExtensionCalls]
}

/** One overload a lambda call was typed against: the call, the parameter types the call's
 *  own arguments met (receiver left out), and those arguments' types. */
final case class RankedAttempt(term: Term, expectedArgs: Array[Type], argTypes: Array[Type])

/** What `OnionExtensionCalls.on` reaches of the typing in progress. */
final class ExtensionCallHost(typing: Typing, calls: MethodCallTyping, base: ExtensionHost) {
  private lazy val overloadSupport = new CallOverloadSupport(typing, calls)
  private val mentionedNames = new MentionedNames

  def collect(targetType: ObjectType, name: String, widen: Boolean): Array[ExtensionMethodDefinition] = base.collect(targetType, name, widen)
  def mostSpecific(chosen: Array[ExtensionMethodDefinition], targetType: ObjectType, params: Array[Term]): Array[ExtensionMethodDefinition] =
    base.mostSpecific(chosen, targetType, params)
  def isSuperType(left: Type, right: Type): Boolean = TypeRules.isSuperType(left, right)
  def isAssignable(left: Type, right: Type): Boolean = TypeRules.isAssignable(left, right)
  def isAllSuperType(a: Array[Type], b: Array[Type]): Boolean = TypeRules.isAllSuperType(a, b)
  def isAssignableWithBoxing(left: Type, right: Type): Boolean = calls.isAssignableWithBoxing(left, right)
  def isStatic(m: Method): Boolean = Modifier.isStatic(m.modifier)
  def erasedSignatureKey(m: Method): AnyRef = DuplicationChecks.erasedSignatureKey(m)

  // Arguments and terms.
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = calls.typed(node, context, expected).orNull
  def types(params: Array[Term]): Array[Type] = calls.types(params)
  def arguments(node: AST.MethodCall): Array[AST.Expression] = node.args.toArray
  def isClosureWithUntypedParams(e: AST.Expression): Boolean = ArgumentHelpers.isClosureWithUntypedParams(e)
  def unboxing(term: Term, bt: BasicType): Term = Boxing.unboxing(typing.table_, term, bt)
  def castTerm(location: Location, term: Term, tp: Type): Term = new AsInstanceOf(location, term, tp)
  def castTerm(term: Term, tp: Type): Term = new AsInstanceOf(term, tp)
  /** `List[?, ?]` read at the wildcards' upper bounds (#3255); null unless every argument is a `?` with no lower bound. */
  def atWildcardBounds(targetType: ObjectType): ObjectType = targetType match {
    case ap: AppliedClassType if ap.typeArguments.nonEmpty && ap.typeArguments.forall {
          case w: WildcardType => w.lowerBound.isEmpty
          case _ => false
        } =>
      AppliedClassType(ap.raw, ap.typeArguments.toList.map(_.asInstanceOf[WildcardType].upperBound))
    case _ => null
  }
  def noTypeArguments: List[AST.TypeNode] = Nil
  def toListCall(node: AST.MethodCall): AST.MethodCall = node.copy(name = "toList", args = Nil, typeArgs = Nil)

  // Building calls.
  def callStatic(container: ClassType, method: Method, params: Array[Term]): Term = new CallStatic(container, method, params)
  /** `container.method(staticArgs)` with its arguments checked; `fillDefaults` fills left-out
   *  trailing arguments before a `[T: Trait]` method's dictionaries are injected (#3223). */
  def buildStaticCall(node: AST.Node, method: Method, staticArgs: Array[Term], typeArgs: List[AST.TypeNode], expected: Type,
                      context: LocalContext, fillDefaults: Boolean): Term = {
    val container = method.affiliation
    val classSubst = TypeSubstitution.classSubstitution(container)
    calls.buildResolvedCall(node, method, staticArgs, typeArgs, classSubst, expected, context)(
      expectedArgs => calls.processParamsWithExpected(node, staticArgs, expectedArgs).map(ps => if (fillDefaults) withDefaults(method, ps) else ps),
      finalParams => new CallStatic(container, method, finalParams)
    ).orNull
  }
  /** As [[buildStaticCall]], built as `target?.m(..)`: codegen takes the receiver from `target`. */
  def buildSafeStaticCall(node: AST.Node, method: Method, staticArgs: Array[Term], typeArgs: List[AST.TypeNode], expected: Type,
                          context: LocalContext, fillDefaults: Boolean, target: Term, receiverBasicType: BasicType): Term = {
    val container = method.affiliation
    val classSubst = TypeSubstitution.classSubstitution(container)
    calls.buildResolvedCall(node, method, staticArgs, typeArgs, classSubst, expected, context)(
      expectedArgs => calls.processParamsWithExpected(node, staticArgs, expectedArgs).map(ps => if (fillDefaults) withDefaults(method, ps) else ps),
      finalParams => new SafeStaticExtensionCall(node.location, target, container, method, Option(receiverBasicType), finalParams.tail)
    ).orNull
  }
  /** An operator method from an `extension` block: its type arguments inferred, its argument
   *  checked, all silently (a miss falls back to the caller's own operator error). */
  def operatorCall(node: AST.Node, method: Method, staticArgs: Array[Term], expected: Type): Term = {
    val container = method.affiliation
    val classSubst = TypeSubstitution.classSubstitution(container)
    val methodSubst = GenericMethodTypeArguments.infer(typing, node, method, staticArgs, classSubst, expected, reportErrors = false)
    val expectedArgs = TypeSubst.args(method, classSubst, methodSubst)
    typing.withSuppressedReporting(calls.processParamsWithExpected(node, staticArgs, expectedArgs)).map { finalParams =>
      TypeSubst.withCast(new CallStatic(container, method, finalParams), TypeSubst.result(method.returnType, classSubst, methodSubst))
    }.orNull
  }
  /** The formals of a lambda call's static, with what the known arguments pin substituted. */
  def preliminaryFormals(node: AST.Node, method: Method, knownStatic: Array[Term], expected: Type): Array[Type] = {
    val classSubst = TypeSubstitution.classSubstitution(method.affiliation)
    val subst = GenericMethodTypeArguments.inferWithoutDefaults(typing, node, method, knownStatic, classSubst, expected)
    method.arguments.map(TypeSubstitution.substituteType(_, classSubst, subst, defaultToBound = false))
  }
  /** The lambda call built once every argument is typed; null when an argument does not fit (reported). */
  def finishLambdaCall(node: AST.Node, method: Method, staticArgs: Array[Term], context: LocalContext, expected: Type,
                       dictionaries: Int, argCount: Int): RankedAttempt = {
    val container = method.affiliation
    val classSubst = TypeSubstitution.classSubstitution(container)
    val finalSubst = GenericMethodTypeArguments.infer(typing, node, method, staticArgs, classSubst, expected)
    val finalExpectedArgs = TypeSubst.paramArgs(method, classSubst, finalSubst)
    calls.processParamsWithExpected(node, staticArgs, finalExpectedArgs).flatMap { processed =>
      calls.injectDictionaries(node, method, processed ++ new Array[Term](dictionaries), classSubst, finalSubst, context)
    }.map { finalParams =>
      val call = new CallStatic(container, method, finalParams)
      RankedAttempt(TypeSubst.withCast(call, TypeSubst.result(method.returnType, classSubst, finalSubst)),
        finalExpectedArgs.slice(1, argCount + 1), staticArgs.drop(1).map(_.`type`))
    }.orNull
  }
  /** The statics whose receiver is most specific first, in the stand-in's (stable) order. */
  def byReceiverSpecificity(methods: Array[Method]): Array[Method] =
    methods.sortWith((a, b) => TypeRules.isSuperType(b.arguments(0), a.arguments(0)))

  // Lambda overloads.
  def reportingEnabled: Boolean = typing.reportingEnabled
  /** `attempt` run with its errors and warnings dropped: a try, not the call's own typing. */
  def silently[A](attempt: java.util.function.Supplier[A]): A =
    typing.warningReporter_.discarding(typing.withSuppressedReporting(attempt.get()))
  def silentlyRun(attempt: java.util.function.Supplier[Term]): Term = silently(attempt)
  def silentlyAttempt(attempt: java.util.function.Supplier[RankedAttempt]): RankedAttempt = silently(attempt)
  def suppressed(attempt: java.util.function.Supplier[Term]): Term = typing.withSuppressedReporting(attempt.get())
  /** What a lambda call's overload choice depends on (#2452): the receiver, the known argument
   *  types, the expected type and what the call sees around it. */
  def decisionKey(targetType: ObjectType, preliminaryParams: Array[Term], expected: Type, context: LocalContext, node: AST.MethodCall): AnyRef =
    (targetType: Type, preliminaryParams.toList.map(p => if (p == null) null else p.`type`), expected, context.typingViewFor(mentionedNames.of(node.args)))
  /** The fits whose lambdas' void/value shapes fit their SAMs, when only SAM conversions fit. */
  def shapedByLambdas(fits: Array[ExtensionMethodDefinition], expectedArgs: Array[AnyRef], untypedClosureIndices: Array[Int],
                      node: AST.MethodCall, context: LocalContext): Array[Method] =
    overloadSupport.disambiguateClosureOverloads(
      fits.indices.toList.map(i => ApplicableMethod(fits(i), expectedArgs(i).asInstanceOf[Array[Type]], Map.empty)),
      untypedClosureIndices.toSet,
      calls.closureSamMatcher(node.args, context)
    ).map(_.method).toArray
  /** -1 when `ma` ranks above `mb` at `ranked` positions (all when empty), as class overloads do; 1 the reverse; 0 neither. */
  def rankBySpecificity(ma: Method, a: Array[Type], mb: Method, b: Array[Type], argTypes: Array[Type], ranked: Array[Int]): Int = {
    val (x, y) = (ApplicableMethod(ma, a, Map.empty), ApplicableMethod(mb, b, Map.empty))
    overloadSupport.selectMostSpecificApplicable(List(x, y), relevantIndices = ranked.toSeq, argTypes = argTypes) match {
      case CandidateSelection.Selected(am) => if (am eq x) -1 else 1
      case _ => 0
    }
  }

  // Named arguments.
  def candidateSet(methods: Array[Method]): java.util.TreeSet[Method] = {
    val candidates = new java.util.TreeSet[Method](new MethodComparator)
    methods.foreach(candidates.add)
    candidates
  }
  def falseLiteral(location: Location): AST.Expression = AST.BooleanLiteral(location, false)
  def withReceiver(receiver: AST.Expression, args: List[AST.Expression]): List[AST.Expression] = receiver :: args
  /** The overload named arguments choose: null when that fails (reported), else a selection. */
  def selectNamed(candidates: java.util.TreeSet[Method], args: List[AST.Expression], context: LocalContext,
                  pretyped: java.util.IdentityHashMap[AST.Expression, Term]): AnyRef =
    overloadSupport.selectNamedArgumentMethod(candidates, args, context, _ => Map.empty, pretyped).orNull
  def selectedMethod(selection: AnyRef): Method = selection match {
    case CandidateSelection.Selected(m: Method) => m
    case _ => null
  }
  def ambiguousMethods(selection: AnyRef): Array[Method] = selection match {
    case CandidateSelection.Ambiguous(first: Method, second: Method) => Array(first, second)
    case _ => null
  }
  /** No overload takes the named arguments: an unknown name, else no method fits. */
  def reportNoNamedMatch(node: AST.Node, candidates: java.util.TreeSet[Method], nodeArgs: List[AST.Expression], targetType: ObjectType,
                         name: String, pretyped: java.util.IdentityHashMap[AST.Expression, Term]): Unit =
    ArgumentHelpers.findUnknownNamedArg(candidates.asScala, nodeArgs) match {
      case Some(named) =>
        typing.report(SemanticError.UNKNOWN_PARAMETER_NAME, named, named.name,
          ArgumentHelpers.parameterNameCandidates(candidates.asScala).filter(_ != "this"))
      case None => calls.reportMethodNotFound(node, targetType, name, Array[Type](), argDisplay = calls.untypedArgumentDisplay(nodeArgs, pretyped))
    }
  /** The extension's static called with named arguments, the receiver pretyped in slot 0. */
  def buildNamedCall(node: AST.Node, staticMethod: Method, args: List[AST.Expression], nodeArgs: List[AST.Expression],
                     typeArgs: List[AST.TypeNode], context: LocalContext, expected: Type,
                     pretyped: java.util.IdentityHashMap[AST.Expression, Term], safeTarget: Term, receiverBasicType: BasicType): Term = {
    val containerClass = staticMethod.affiliation
    val classSubst = TypeSubstitution.classSubstitution(containerClass)
    calls.processNamedArguments(node, args, staticMethod, context, pretyped).flatMap { params =>
      val names = staticMethod.argumentsWithDefaults.toSeq.map(_.name)
      if (safeTarget == null) calls.buildResolvedCall(node, staticMethod, params, typeArgs, classSubst, expected, context)(
        expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, staticMethod)
          .map(ArgumentHelpers.evaluateInWrittenOrder(args, names, _, context)),
        finalParams => new CallStatic(containerClass, staticMethod, finalParams)
      )
      else
        // The receiver comes from the target in codegen, so the written-order temporaries go
        // among the declared arguments, never slot 0.
        calls.buildResolvedCall(node, staticMethod, params, typeArgs, classSubst, expected, context)(
          expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, staticMethod)
            .map(ps => ps.head +: ArgumentHelpers.evaluateInWrittenOrder(nodeArgs, names.drop(1), ps.tail, context)),
          finalParams => new SafeStaticExtensionCall(node.location, safeTarget, containerClass, staticMethod, Option(receiverBasicType), finalParams.tail)
        )
    }.orNull
  }

  // Reports.
  def reportMethodNotFound(node: AST.Node, targetType: AnyRef, name: String, argTypes: Array[Type]): Unit =
    calls.reportMethodNotFound(node, targetType, name, argTypes)
  def reportAmbiguousExtensions(node: AST.Node, name: String, first: ExtensionMethodDefinition, second: ExtensionMethodDefinition,
                                lambdaHint: Boolean): Unit =
    calls.reportAmbiguousSignature(node, first.containerClass, name, first.arguments, second.containerClass, name, second.arguments,
      if (lambdaHint) SemanticErrorReporter.LambdaOverloadHint else null)
  def reportAmbiguousMethods(node: AST.Node, name: String, methods: Array[Method]): Unit = calls.reportAmbiguousMethods(node, name, methods)
  def reportAmbiguousMethod(node: AST.Node, first: Method, second: Method, name: String): Unit = calls.reportAmbiguousMethod(node, first, second, name)

  private def withDefaults(method: Method, finalParams: Array[Term]): Array[Term] =
    ArgumentHelpers.fillDefaultArguments(finalParams, method).getOrElse(finalParams)
}
