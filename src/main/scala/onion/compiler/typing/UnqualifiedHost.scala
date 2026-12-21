package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}
import java.util.function.{BiFunction, BiPredicate, Function => JFunction}

import scala.jdk.CollectionConverters.*

/**
 * What `OnionUnqualifiedCalls` (src/main/onion-late) asks of the typing pass for an
 * unqualified call `f(..)`, in shapes Onion code can take: arrays and `null` for Scala
 * options, `Object[]` for the three-way lookups, `java.util.function` for callbacks.
 *
 * Lookup answers (`Option[Option[Term]]`, `MethodFallbackLookup`) come back as
 * `null` (not found), a one-element array holding `null` (found, already reported) or
 * a one-element array holding the term.
 */
final class UnqualifiedHost private[typing] (
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping,
  fallback: MethodCallFallbackSupport,
  staticCalls: StaticCalls
) {
  private val overloadSupport = new CallOverloadSupport(calls.typing, calls)
  private val callableValues = CallableValues.create(new CallableHost(bodyContext, calls))
  private val staticImports: StaticImportCalls = MethodCallParts.staticImportCalls(calls, bodyContext)

  private def one(term: Term): Array[Object] = Array[Object](term)
  private def lookup(found: MethodFallbackLookup[Term]): Array[Object] = found match {
    case MethodFallbackLookup.Found(term) => one(term)
    case MethodFallbackLookup.Error => one(null)
    case MethodFallbackLookup.NotFound => null
  }
  private def nested(found: Option[Option[Term]]): Array[Object] = found match {
    case Some(term) => one(term.orNull)
    case None => null
  }
  private def staticOnly(only: Boolean): Method => Boolean =
    if (only) (m: Method) => (m.modifier & AST.M_STATIC) != 0 else (_: Method) => true

  // The current class and the top-level classes
  def definition: ClassType = bodyContext.definition
  /** The file's top-level class when it is not the current class, else `null`. */
  def otherTopLevel: ClassType = bodyContext.topLevelClass.filter(t => !(t eq bodyContext.definition)).orNull
  def otherTopLevelClasses: Array[ClassType] = bodyContext.otherTopLevelClasses.toArray
  def isMemberAccessible(member: MemberRef, context: ClassType): Boolean = MemberAccess.isMemberAccessible(member, context)
  def isStaticMember(method: Method): Boolean = (method.modifier & AST.M_STATIC) != 0

  // Reporting
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE
  def CURRENT_INSTANCE_NOT_AVAILABLE: SemanticError = SemanticError.CURRENT_INSTANCE_NOT_AVAILABLE
  def REGEX_PATTERN_INVALID: SemanticError = SemanticError.REGEX_PATTERN_INVALID
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def CONTRACT_MISPLACED: SemanticError = SemanticError.CONTRACT_MISPLACED
  def UNKNOWN_PARAMETER_NAME: SemanticError = SemanticError.UNKNOWN_PARAMETER_NAME
  def reportMethodNotFound(node: AST.Node, target: ClassType, name: String, params: Array[Term], hint: ObjectType): Unit =
    calls.reportMethodNotFound(node, target, name, calls.types(params), isUnqualifiedCall = true, extensionReceiverHint = hint)
  def reportNoMethod(node: AST.Node, target: ClassType, name: String): Unit =
    calls.reportMethodNotFound(node, target, name, Array[Type]())
  def reportAmbiguousMethods(node: AST.Node, name: String, methods: Array[Method], params: Array[Term]): Unit =
    calls.reportAmbiguousMethods(node, name, methods, calls.types(params))
  def reportAmbiguousMethod(node: AST.Node, first: Method, second: Method, name: String): Unit =
    calls.reportAmbiguousMethod(node, first, second, name)
  def reportErrorsMutedInKeptArguments(node: AST.UnqualifiedMethodCall, expectedArgs: Array[Type], context: LocalContext): Unit =
    ArgumentHelpers.reportErrorsMutedInKeptArguments(calls.typing, node.args, expectedArgs) { (arg, formal) =>
      calls.typed(arg, context, formal)
    }

  // The call's arguments
  def args(node: AST.UnqualifiedMethodCall): Array[AST.Expression] = node.args.toArray
  def hasNamedArguments(node: AST.UnqualifiedMethodCall): Boolean = ArgumentHelpers.hasNamedArguments(node.args)
  def hasTypeArguments(node: AST.UnqualifiedMethodCall): Boolean = node.typeArgs.nonEmpty
  /** The indices of the closures with untyped parameters, or `null` when there are none. */
  def untypedClosureIndices(node: AST.UnqualifiedMethodCall): AnyRef = {
    val indices = ArgumentHelpers.untypedClosureIndicesOf(node.args)
    if (indices.isEmpty) null else indices
  }
  def closureIndices(node: AST.UnqualifiedMethodCall): AnyRef =
    node.args.zipWithIndex.collect { case (expr, i) if expr.isInstanceOf[AST.ClosureExpression] => i }.toSet
  def hasClosureArgument(node: AST.UnqualifiedMethodCall): Boolean = node.args.exists(_.isInstanceOf[AST.ClosureExpression])
  def hasMalleableArgs(node: AST.UnqualifiedMethodCall): Boolean = calls.hasMalleableArgs(node.args)
  def typedTerms(node: AST.UnqualifiedMethodCall, context: LocalContext): Array[Term] =
    calls.typedTerms(node.args.toArray, context)
  def typed(node: AST.Expression, context: LocalContext): Term = calls.typed(node, context).orNull
  def suppressedErrorCount: Long = calls.typing.suppressedErrorCount
  def suppressed(body: java.util.function.Supplier[Array[Term]]): Array[Term] =
    calls.typing.withSuppressedReporting(body.get())

  // Resolution
  def findMethods(target: ClassType, name: String, params: Array[Term]): Array[Method] =
    MethodResolution.findMethods(target, name, params, bodyContext.table)
  def findAccessibleMethods(target: ClassType, name: String, params: Array[Term]): Array[Method] =
    MethodResolution.findMethods(target, name, params, bodyContext.table, m => MemberAccess.isMemberAccessible(m, target))
  /** `kind`: 0 any method, 1 an instance method, 2 a static method. */
  def existsMethod(target: ClassType, name: String, kind: Int): Boolean =
    calls.existsMethodMatching(target, name,
      if (kind == 1) calls.isInstanceMethod else if (kind == 2) calls.isStaticMethod else (_: Method) => true)
  def resolveArgsAfterFailure(target: ClassType, node: AST.UnqualifiedMethodCall, context: LocalContext, onlyStatic: Boolean): Array[Term] =
    calls.resolveArgsAfterFailure(target, node.name, node.args, context, staticOnly(onlyStatic)).orNull
  def retypeForExpected(target: ClassType, node: AST.UnqualifiedMethodCall, params: Array[Term], context: LocalContext, onlyStatic: Boolean): Array[Term] =
    calls.retypeArgumentsForExpected(target, node.name, node.args, params, context, staticOnly(onlyStatic)).orNull
  def retypeForOverloads(target: ClassType, node: AST.UnqualifiedMethodCall, params: Array[Term], context: LocalContext,
                         resolves: BiPredicate[Array[Term], Method]): Array[Term] =
    calls.retypeArgumentsForOverloads(target, node.name, node.args, params, context, _ => true, null,
      (ps, c) => resolves.test(ps, c)).orNull
  def selfClassSubstitution(method: Method): AnyRef =
    TypeSubstitution.hierarchySubstitution(bodyContext.definition, method.affiliation, selfReceiver = true)
  def noSubstitution: AnyRef = scala.collection.immutable.Map.empty[String, Type]

  /** `buildResolvedCall`, the arguments prepared as a positional call prepares them. */
  def buildCall(node: AST.UnqualifiedMethodCall, method: Method, params: Array[Term], classSubst: AnyRef, expected: Type,
                context: LocalContext, reportMuted: Boolean, make: JFunction[Array[Term], Term]): Term =
    calls.buildResolvedCall(node, method, params, node.typeArgs,
      classSubst.asInstanceOf[scala.collection.immutable.Map[String, Type]], expected, context)(
      expectedArgs => calls.prepareCallParams(node, node.args, method, params, expectedArgs).map { finalParams =>
        if (reportMuted) reportErrorsMutedInKeptArguments(node, expectedArgs, context)
        finalParams
      },
      finalParams => make.apply(finalParams)
    ).orNull

  /** `buildResolvedCall` for named arguments, evaluated in the order they are written. */
  def buildNamedCall(node: AST.UnqualifiedMethodCall, method: Method, params: Array[Term], classSubst: AnyRef, expected: Type,
                     context: LocalContext, make: JFunction[Array[Term], Term]): Term =
    calls.buildResolvedCall(node, method, params, node.typeArgs,
      classSubst.asInstanceOf[scala.collection.immutable.Map[String, Type]], expected, context)(
      expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, method)
        .map(ArgumentHelpers.evaluateInWrittenOrder(node.args, method.argumentsWithDefaults.toSeq.map(_.name), _, context)),
      finalParams => make.apply(finalParams)
    ).orNull

  def tryRecordCopy(node: AST.UnqualifiedMethodCall, context: LocalContext, receiver: Term, target: ClassType,
                    make: BiFunction[Method, Array[Term], Term]): Array[Object] =
    nested(calls.tryRecordCopy(node, node.name, node.args, node.typeArgs, context, receiver, target) {
      (_, method, finalParams) => make.apply(method, finalParams)
    })

  // The fallbacks
  def resolveStaticImport(node: AST.UnqualifiedMethodCall, params: Array[Term], expected: Type, context: LocalContext): Array[Object] =
    lookup(staticImports.resolveStaticImportMethodCall(node, params, expected, context).asInstanceOf[MethodFallbackLookup[Term]])
  def resolveCallableValue(node: AST.UnqualifiedMethodCall, params: Array[Term], context: LocalContext, expected: Type): Array[Object] =
    lookup(callableValues.resolve(node, params, context, expected).asInstanceOf[MethodFallbackLookup[Term]])
  /** `null`: no sole imported type; `[null]`: reported; `[type, typedArgs]`: call it as `type::name(..)`. */
  def soleImportedTypeFor(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type, indices: AnyRef): Array[Object] =
    staticImports.soleImportedTypeFor(node, context, expected, indices).asInstanceOf[Option[Option[(ClassType, Array[Term])]]] match {
      case None => null
      case Some(None) => Array[Object](null)
      case Some(Some((typeRef, typedArgs))) => Array[Object](typeRef, typedArgs)
    }
  def instanceCallWithClosures(node: AST.UnqualifiedMethodCall, name: String, withTypeArgs: Boolean, receiver: Term,
                               target: ObjectType, context: LocalContext, expected: Type, indices: AnyRef): Term =
    fallback.typeCallWithBidirectionalInferenceCore(
      node, name, node.args, if (withTypeArgs) node.typeArgs else Nil, receiver, target, context, expected,
      indices.asInstanceOf[Set[Int]]
    ).orNull
  def staticCallWithClosures(node: AST.UnqualifiedMethodCall, target: ClassType, context: LocalContext, expected: Type,
                             indices: AnyRef, typedArgs: Array[Term]): Term =
    staticCalls.typeStaticCallWithBidirectionalInferenceCore(
      node, node.name, node.args, node.typeArgs, target, context, expected, indices, typedArgs
    )

  // Locals holding a function value
  def hasCallMethod(tp: Type): Boolean = tp match {
    case o: ObjectType => o.methods("call").nonEmpty
    case _ => false
  }
  /** The inner type of a nullable type, else `null`. */
  def nullableInner(tp: Type): Type = tp match {
    case nullable: NullableType => nullable.innerType
    case _ => null
  }
  def displayName(tp: Type): String = tp.displayName
  def localRef(local: ClosureLocalBinding, target: Type): Term =
    if (target != local.tp) new AsInstanceOf(new RefLocal(local), target) else new RefLocal(local)
  def asObjectType(tp: Type): ObjectType = tp match {
    case o: ObjectType => o
    case _ => null
  }

  // Calls built on the current class
  def outerThis(target: ClassType): Term = new OuterThis(target)
  def thisOf(target: ClassType): Term = new This(target)
  def callStatic(target: ClassType, method: Method, params: Array[Term]): Term = new CallStatic(target, method, params)
  def call(receiver: Term, method: Method, params: Array[Term]): Term = new Call(receiver, method, params)

  // `old(e)` in a contract
  /** `"Post"`, `"History"`, another scope's name, or `null` outside a contract. */
  def contractScope(context: LocalContext): String = context.contractScope match {
    case Some(ContractScope.Post) => "Post"
    case Some(ContractScope.History) => "History"
    case Some(other) => other.toString
    case None => null
  }
  def expressionText(node: AST.Expression): String = onion.compiler.contracts.ExpressionText.of(node)
  /** Under the run-time guard the value on entry is kept in a local: its reference; else `term` itself. */
  def savedOnEntry(term: Term, context: LocalContext): Term = context.oldSaves match {
    case Some(saves) =>
      val slot = context.add("old$" + saves.size, term.`type`, false)
      saves += ((slot, term))
      new RefLocal(0, slot, term.`type`)
    case None => term
  }

  // Named arguments
  def methodsNamed(target: ClassType, name: String): JTreeSet[Method] = {
    val all = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(target, name, all, _ => true)
    all
  }
  def newMethodSet(): JTreeSet[Method] = new JTreeSet[Method](new MethodComparator)
  /** `null` on an error already reported; else `[kind, a, b]`: `"none"`, `"ambiguous"` (a, b) or `"selected"` (a). */
  def selectNamedArgumentMethod(candidates: JTreeSet[Method], node: AST.UnqualifiedMethodCall, context: LocalContext,
                                pretyped: java.util.IdentityHashMap[AST.Expression, Term]): Array[Object] =
    overloadSupport.selectNamedArgumentMethod(candidates, node.args, context,
      m => TypeSubstitution.hierarchySubstitution(bodyContext.definition, m.affiliation, selfReceiver = true), pretyped) match {
      case None => null
      case Some(CandidateSelection.NoMatch) => Array[Object]("none", null, null)
      case Some(CandidateSelection.Ambiguous(first, second)) => Array[Object]("ambiguous", first, second)
      case Some(CandidateSelection.Selected(method)) => Array[Object]("selected", method, null)
    }
  def unknownNamedArgument(candidates: JTreeSet[Method], node: AST.UnqualifiedMethodCall): AST.NamedArgument =
    ArgumentHelpers.findUnknownNamedArg(candidates.asScala, node.args).orNull
  def parameterNameCandidates(candidates: JTreeSet[Method]): AnyRef =
    ArgumentHelpers.parameterNameCandidates(candidates.asScala)
  def processNamedArguments(node: AST.UnqualifiedMethodCall, method: Method, context: LocalContext,
                            pretyped: java.util.IdentityHashMap[AST.Expression, Term]): Array[Term] =
    calls.processNamedArguments(node, node.args, method, context, pretyped).orNull
}

/** The Onion implementation of unqualified calls (`OnionUnqualifiedCalls.on`); `null` answers "no term". */
trait UnqualifiedCalls {
  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type): Term
}

object UnqualifiedCalls {
  private val chosen: Class[?] = LateClass.load("onion.compiler.typing.OnionUnqualifiedCalls")
  def create(host: UnqualifiedHost): UnqualifiedCalls =
    chosen.getConstructor(classOf[UnqualifiedHost]).newInstance(host).asInstanceOf[UnqualifiedCalls]
}
