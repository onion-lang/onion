package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

/*
 * Four kinds of call, typed in Onion (`src/main/onion-late/onion/compiler/typing/OnionMethodCalls.on`):
 * `C::m(..)` and `C::f`, a bare call that a static import answers, `super.m(..)`, and `obj.m(..)`.
 * The Scala classes they replace (StaticMethodCallSupport, StaticImportMethodCallSupport,
 * SuperMethodCallSupport, InstanceMethodCallSupport) keep their bodies as the stand-ins. A term
 * of null means the call failed, its error reported. A Scala `Set[Int]` of argument positions, a
 * `List[AST.Expression]` and a type substitution pass through Onion as `AnyRef`, unread there.
 */

trait StaticCalls {
  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Term
  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type): Term
  def typeStaticCallWithBidirectionalInferenceCore(node: AST.Node, name: String, args: AnyRef, typeArgs: AnyRef, typeRef: ClassType,
                                                   context: LocalContext, expected: Type, untypedClosureIndices: AnyRef, typedArgs: Array[Term]): Term
}

/** A static-import lookup answers a `MethodFallbackLookup`; the sole imported type, an `Option[Option[..]]`. */
trait StaticImportCalls {
  def resolveStaticImportMethodCall(node: AST.UnqualifiedMethodCall, params: Array[Term], expected: Type, context: LocalContext): AnyRef
  def soleImportedTypeFor(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type, untypedClosureIndices: AnyRef): AnyRef
}

trait SuperCalls {
  def typeSuperMethodCall(node: AST.SuperMethodCall, context: LocalContext, expected: Type): Term
}

trait InstanceCalls {
  def typeMethodCall(node: AST.MethodCall, context: LocalContext, expected: Type): Term
  def typeMethodCallOnObject(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type): Term
}

/**
 * What `MethodCallTyping` decides itself, beyond handing a call to the class for its kind:
 * the single method of a set, method type arguments, the candidate walk, the target-typed
 * retyping before a call is built, `getX`/`isX` names and the arguments typed ahead of an
 * untyped lambda. A Scala `Seq`, `List`, `Set` or substitution passes through as `AnyRef`.
 */
trait MethodCallLogic {
  def reportDuplicateArgument(node: AST.Node, name: String): Unit
  def selectSingleMethod(node: AST.Node, targetType: ObjectType, name: String, methods: Array[Method], argTypes: Array[Type]): Method
  def resolveMethodTypeArgs(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef, classSubst: AnyRef, expected: Type): AnyRef
  def existsMethodMatching(sourceType: ObjectType, name: String, filter: java.util.function.Predicate[Method]): Boolean
  def collectMethodsMatching(sourceType: ObjectType, name: String, candidates: JTreeSet[Method], filter: java.util.function.Predicate[Method]): Unit
  def retypeBeforeBuild(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef, classSubst: AnyRef, expected: Type, context: LocalContext): Unit
  def mapTypeArgs(typeArgs: AnyRef): Array[Type]
  def tryExtensionMethodCallForSafeNav(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type): Term
  def getter(name: String): String
  def getterBoolean(name: String): String
  def typePreliminaryParams(args: AnyRef, context: LocalContext, untypedClosureIndices: AnyRef): Array[Term]
}

private[typing] object MethodCallParts {
  private def load(property: String, className: String): Class[?] =
    if (System.getProperty(property, "onion") == "scala") null
    else
      try Class.forName(className)
      catch { case _: ClassNotFoundException => null }
  private lazy val static = load("onion.staticcalls", "onion.compiler.typing.OnionStaticCalls")
  private lazy val staticImport = load("onion.staticimportcalls", "onion.compiler.typing.OnionStaticImportCalls")
  private lazy val superCalls = load("onion.supercalls", "onion.compiler.typing.OnionSuperCalls")
  private lazy val logic = load("onion.methodcalls", "onion.compiler.typing.OnionMethodCallLogic")
  private lazy val instance = load("onion.instancecalls", "onion.compiler.typing.OnionInstanceCalls")
  private def make[A](c: Class[?], host: MethodCallHost): A =
    if (c == null) null.asInstanceOf[A]
    else c.getConstructor(classOf[MethodCallHost]).newInstance(host).asInstanceOf[A]
  def staticCalls(host: MethodCallHost): StaticCalls = make(static, host)
  def staticImportCalls(host: MethodCallHost): StaticImportCalls = make(staticImport, host)
  def superCalls(host: MethodCallHost): SuperCalls = make(superCalls, host)
  def instanceCalls(host: MethodCallHost): InstanceCalls = make(instance, host)
  def methodCallLogic(host: MethodCallHost): MethodCallLogic = make(logic, host)
}

/** An overload choice as Onion reads it: kind 0 no match, 1 `first` chosen, 2 `first` and `second` tie. */
final class CallPick(val kind: Int, val first: AnyRef, val second: AnyRef)

/** A lookup that answered: `term` is null when it failed with its error reported. */
final class CallFound(val term: Term)

/** What the Onion call typing reaches of the typing in progress. */
final class MethodCallHost(
  val calls: MethodCallTyping,
  bodyContext: TypingBodyContext,
  fallback: MethodCallFallbackSupport
) {
  private val typing: Typing = calls.typing
  private val overloads = new CallOverloadSupport(typing, calls)

  // ---- the typing in progress
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = calls.typed(node, context, expected).orNull
  def typedTerms(args: AnyRef, context: LocalContext): Array[Term] = calls.typedTerms(list(args).toArray, context)
  def types(terms: Array[Term]): Array[Type] = calls.types(terms)
  def table: ClassTable = typing.table_
  /** The class whose body is typed; for a `C::m(..)` call, the one the typing session names. */
  def definition: ClassDefinition = if (bodyContext != null) bodyContext.definition else typing.currentDefinition
  def rootClass: ClassType = typing.rootClass
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit =
    if (bodyContext != null) bodyContext.report(error, node, items*) else typing.report(error, node, items*)
  def problemCount: Int = calls.problemCount
  def mapFrom(node: AST.TypeNode): Type = typing.mapFrom(node).orNull
  def resolvesQuietly(node: AST.TypeNode): Boolean = typing.withSuppressedReporting(typing.mapFrom(node).isDefined)
  def loadOrNull(name: String): ClassType = bodyContext.loadOption(name).orNull
  def staticImportItems: Array[StaticImportItem] = bodyContext.staticImportedList.getItems

  // ---- arguments
  def args(list0: AnyRef): Array[AST.Expression] = list(list0).toArray
  private def list(xs: AnyRef): List[AST.Expression] = xs.asInstanceOf[List[AST.Expression]]
  private def indices(xs: AnyRef): Set[Int] = xs.asInstanceOf[Set[Int]]
  def isEmptyList(xs: AnyRef): Boolean = xs.asInstanceOf[List[?]].isEmpty
  def hasNamedArguments(xs: AnyRef): Boolean = ArgumentHelpers.hasNamedArguments(list(xs))
  /** The positions of the untyped lambdas (`onlyUntyped`) or of every lambda, as a Scala `Set`. */
  def closureIndices(xs: AnyRef, onlyUntyped: Boolean): AnyRef =
    list(xs).zipWithIndex.collect {
      case (arg, i) if (if (onlyUntyped) ArgumentHelpers.isClosureWithUntypedParams(arg) else arg.isInstanceOf[AST.ClosureExpression]) => i
    }.toSet
  def untypedClosureIndicesOf(xs: AnyRef): AnyRef = ArgumentHelpers.untypedClosureIndicesOf(list(xs))
  def isEmptySet(set: AnyRef): Boolean = indices(set).isEmpty
  def contains(set: AnyRef, i: Int): Boolean = indices(set).contains(i)
  def hasNamedUntypedClosure(xs: AnyRef): Boolean = list(xs).exists {
    case named: AST.NamedArgument => ArgumentHelpers.isClosureWithUntypedParams(named.value)
    case _ => false
  }
  def hasMalleableArgs(xs: AnyRef): Boolean = calls.hasMalleableArgs(list(xs))
  def anyNestedGenericCall(xs: AnyRef): Boolean = list(xs).exists(calls.isNestedGenericCall)
  def preliminaryParams(xs: AnyRef, context: LocalContext, set: AnyRef): Array[Term] =
    calls.typePreliminaryParams(list(xs), context, indices(set)).orNull
  /** The written type of `C::m` when `C` is only a local variable's name; null otherwise. */
  def localNamedLikeType(node: AST.TypeNode, context: LocalContext): String = node.desc match {
    case AST.ReferenceType(name, false) if context.lookupOpt(name).isDefined => name
    case _ => null
  }
  def mapTypeArgs(xs: AnyRef): Array[Type] = calls.mapTypeArgs(xs.asInstanceOf[List[AST.TypeNode]]).orNull
  def isEmptyTypeArgs(xs: AnyRef): Boolean = xs.asInstanceOf[List[?]].isEmpty

  // ---- candidates and overloads
  def candidates(target: ObjectType, name: String, static: Boolean): JTreeSet[Method] = {
    val set = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(target, name, set, if (static) calls.isStaticMethod else calls.isInstanceMethod)
    set
  }
  def hasInstanceCandidate(target: ObjectType, name: String): Boolean =
    MethodResolution.candidatesOf(target, name, typing.table_).exists(calls.isInstanceMethod)
  def findMethods(target: ObjectType, name: String, params: Array[Term], accessibleOnly: Boolean): Array[Method] =
    if (accessibleOnly)
      MethodResolution.findMethods(target, name, params, bodyContext.table, m => MemberAccess.isMemberAccessible(m, bodyContext.definition))
    else MethodResolution.findMethods(target, name, params, bodyContext.table)
  def staticApplicables(typeRef: ClassType, candidates: java.util.Collection[Method], node: AST.Node, params: Array[Term],
                        expected: Type, mappedTypeArgs: Array[Type]): java.util.List[ApplicableMethod] =
    overloads.collectStaticApplicables(typeRef, candidates.asScala, node, params, expected, Option(mappedTypeArgs)).asJava
  def partialApplicables(receiver: AnyRef, candidates: java.util.Collection[Method], node: AST.Node, params: Array[Term],
                         expected: Type): java.util.List[ApplicableMethod] =
    overloads.collectPartialInstanceApplicables(receiver.asInstanceOf[Type], candidates.asScala, node, params, expected).asJava
  def disambiguateClosures(applicable: java.util.List[ApplicableMethod], set: AnyRef, xs: AnyRef, context: LocalContext): java.util.List[ApplicableMethod] =
    overloads.disambiguateClosureOverloads(applicable.asScala.toList, indices(set), calls.closureSamMatcher(list(xs), context)).asJava
  /** Among tied candidates, those whose lambda slots take the lambda as it is (#2447). */
  def preferDirectLambdaSlots(applicable: java.util.List[ApplicableMethod], set: AnyRef, xs: AnyRef): java.util.List[ApplicableMethod] = {
    val args = list(xs)
    val closureArities = indices(set).toSeq.flatMap { i =>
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
    overloads.preferDirectLambdaSlots(applicable.asScala.toList, closureArities).asJava
  }
  def mostSpecific(applicable: java.util.List[ApplicableMethod], relevant: Array[Int], argTypes: Array[Type]): CallPick =
    pick(overloads.selectMostSpecificApplicable(applicable.asScala.toList, relevant.toSeq, argTypes))
  /** The types of the typed arguments, in the order the stand-in lists them in its error. */
  def knownArgumentTypes(params: Array[Term]): Array[Type] =
    params.zipWithIndex.collect { case (term, i) if term != null => (i, term.`type`) }.toMap.values.toArray
  /** The named-argument overload; null when typing an argument failed (reported). */
  def pickNamed(candidates: JTreeSet[Method], xs: AnyRef, context: LocalContext, substFor: java.util.function.Function[Method, AnyRef],
                pretyped: java.util.IdentityHashMap[AST.Expression, Term]): CallPick =
    overloads.selectNamedArgumentMethod(candidates, list(xs), context, m => subst(substFor.apply(m)), pretyped).map(pick).orNull
  private def pick(selection: CandidateSelection[?]): CallPick = selection match {
    case CandidateSelection.NoMatch => new CallPick(0, null, null)
    case CandidateSelection.Selected(v) => new CallPick(1, v.asInstanceOf[AnyRef], null)
    case CandidateSelection.Ambiguous(a, b) => new CallPick(2, a.asInstanceOf[AnyRef], b.asInstanceOf[AnyRef])
  }
  def unknownNamedArg(candidates: JTreeSet[Method], xs: AnyRef): AST.NamedArgument =
    ArgumentHelpers.findUnknownNamedArg(candidates.asScala, list(xs)).orNull
  def parameterNameCandidates(candidates: JTreeSet[Method]): Array[String] = ArgumentHelpers.parameterNameCandidates(candidates.asScala)
  def selectSingleMethod(node: AST.Node, target: ObjectType, name: String, methods: Array[Method], argTypes: Array[Type]): Method =
    calls.selectSingleMethod(node, target, name, methods, argTypes).orNull
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): AnyRef =
    calls.tryFindMethod(node, target, name, params) match {
      case Right(method) => method
      case Left(flag) => java.lang.Boolean.valueOf(flag)
    }

  // ---- retyping arguments
  def retypeForExpected(target: ObjectType, name: String, xs: AnyRef, params: Array[Term], context: LocalContext,
                        static: Boolean, receiver: AnyRef): Array[Term] =
    calls.retypeArgumentsForExpected(target, name, list(xs), params, context, if (static) calls.isStaticMethod else calls.isInstanceMethod, receiver.asInstanceOf[Type]).orNull
  def retypeForOverloads(target: ObjectType, name: String, xs: AnyRef, params: Array[Term], context: LocalContext, static: Boolean,
                         receiver: AnyRef, resolves: java.util.function.BiPredicate[Array[Term], Method]): Array[Term] =
    calls.retypeArgumentsForOverloads(target, name, list(xs), params, context, if (static) calls.isStaticMethod else calls.isInstanceMethod,
      receiver.asInstanceOf[Type], (ps, c) => resolves.test(ps, c)).orNull
  def retypeTargetTypedClosures(node: AST.Node, method: Method, xs: AnyRef, params: Array[Term], classSubst: AnyRef,
                                context: LocalContext, expected: Type): Array[Term] =
    calls.retypeTargetTypedClosures(node, method, list(xs), params, subst(classSubst), context, expected)

  // ---- substitutions
  private def subst(s: AnyRef): scala.collection.immutable.Map[String, Type] = s.asInstanceOf[scala.collection.immutable.Map[String, Type]]
  def classSubstitution(typeRef: ClassType): AnyRef = TypeSubstitution.classSubstitution(typeRef)
  def hierarchySubstitution(receiver: AnyRef, owner: ClassType, selfReceiver: Boolean): AnyRef =
    TypeSubstitution.hierarchySubstitution(receiver.asInstanceOf[Type], owner, selfReceiver)
  def isSelfReceiver(target: Term): Boolean = TypeSubstitution.isSelfReceiver(target)
  /** Explicit method type arguments; null when they are wrong (reported). */
  def explicitSubst(node: AST.Node, method: Method, typeArgs: AnyRef, classSubst: AnyRef): AnyRef =
    GenericMethodTypeArguments.explicit(typing, node, method, typeArgs.asInstanceOf[List[AST.TypeNode]], subst(classSubst)).orNull
  def inferWithoutDefaults(node: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, expected: Type): AnyRef =
    GenericMethodTypeArguments.inferWithoutDefaults(typing, node, method, params, subst(classSubst), expected)
  def infer(node: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, expected: Type): AnyRef =
    GenericMethodTypeArguments.infer(typing, node, method, params, subst(classSubst), expected)
  /** The parameter types with type variables left unbound when the arguments do not pin them. */
  def preliminaryParamTypes(method: Method, classSubst: AnyRef, methodSubst: AnyRef): Array[Type] =
    method.arguments.map(t => TypeSubstitution.substituteType(t, subst(classSubst), subst(methodSubst), defaultToBound = false))
  def paramArgs(method: Method, classSubst: AnyRef, methodSubst: AnyRef): Array[Type] =
    TypeSubst.paramArgs(method, subst(classSubst), subst(methodSubst))
  def castResult(call: Term, method: Method, classSubst: AnyRef, methodSubst: AnyRef): Term =
    TypeSubst.withCast(call, TypeSubst.result(method.returnType, subst(classSubst), subst(methodSubst)))

  // ---- building the call
  def prepareCallParams(node: AST.Node, xs: AnyRef, method: Method, params: Array[Term], expectedArgs: Array[Type]): Array[Term] =
    calls.prepareCallParams(node, list(xs), method, params, expectedArgs).orNull
  def injectDictionaries(node: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, methodSubst: AnyRef, context: LocalContext): Array[Term] =
    calls.injectDictionaries(node, method, params, subst(classSubst), subst(methodSubst), context).orNull
  def processNamedArguments(node: AST.Node, xs: AnyRef, method: Method, context: LocalContext,
                            pretyped: java.util.IdentityHashMap[AST.Expression, Term]): Array[Term] =
    calls.processNamedArguments(node, list(xs), method, context, pretyped).orNull
  /** The call to `method`, its arguments made to fit the parameters as positional ones. */
  def buildCall(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef, classSubst: AnyRef, expected: Type,
                context: LocalContext, xs: AnyRef, build: java.util.function.Function[Array[Term], Term]): Term =
    calls.buildResolvedCall(node, method, params, typeArgs.asInstanceOf[List[AST.TypeNode]], subst(classSubst), expected, context)(
      expectedArgs => calls.prepareCallParams(node, list(xs), method, params, expectedArgs),
      finalParams => build.apply(finalParams)
    ).orNull
  /** The call to `method` from named arguments, evaluated in the order they are written. */
  def buildNamedCall(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef, classSubst: AnyRef, expected: Type,
                     context: LocalContext, xs: AnyRef, build: java.util.function.Function[Array[Term], Term]): Term =
    calls.buildResolvedCall(node, method, params, typeArgs.asInstanceOf[List[AST.TypeNode]], subst(classSubst), expected, context)(
      expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, method)
        .map(ArgumentHelpers.evaluateInWrittenOrder(list(xs), method.argumentsWithDefaults.toSeq.map(_.name), _, context)),
      finalParams => build.apply(finalParams)
    ).orNull
  def buildStaticCall(node: AST.Node, typeRef: ClassType, method: Method, params: Array[Term], classSubst: AnyRef,
                      methodSubst: AnyRef, context: LocalContext): Term =
    overloads.buildStaticCall(node, typeRef, method, params, subst(classSubst), subst(methodSubst), context).orNull

  // ---- static members and imports
  def findField(typeRef: ClassType, name: String): FieldRef = MemberAccess.findField(typeRef, name)
  def lookupFound(term: Term): AnyRef = MethodFallbackLookup.Found(term)
  def lookupNotFound: AnyRef = MethodFallbackLookup.NotFound
  def lookupError: AnyRef = MethodFallbackLookup.Error
  def noSoleType: AnyRef = None
  def soleTypeFailed: AnyRef = Some(None)
  def soleType(typeRef: ClassType, params: Array[Term]): AnyRef = Some(Some((typeRef, params)))

  // ---- instance calls and their fallbacks
  def normalizeTarget(node: AST.MethodCall, target: Term): ResolvedMethodTarget = calls.normalizeMethodCallTarget(node, target).orNull
  def hasErasureTwinExtension(targetType: ObjectType, name: String, target: Term): Boolean =
    fallback.hasErasureTwinExtension(targetType, name, target)
  /** After a call to an erasure-twin extension name: drop the call's own resolution errors (#2475, #2550). */
  def dropTwinResolutionErrors(start: Int, node: AST.MethodCall): Unit = {
    val callLocation = node.location
    val argLocations: Set[Location] = node.args.flatMap {
      case c: AST.ClosureExpression =>
        c.location :: c.args.flatMap(a => List(a.location) ++ Option(a.typeRef).map(_.location))
      case a => List(a.location)
    }.toSet
    typing.reporter_.dropProblemsSince(start) { e =>
      e.errorCode.exists {
        case "E0005" => e.location == callLocation
        case "E0000" | "E0006" => e.location == callLocation || argLocations.contains(e.location)
        case _ => false
      }
    }
  }
  /** `p.copy(..)` on a record: null when `p` is no record or the name is not `copy`. */
  def recordCopy(node: AST.MethodCall, context: LocalContext, target: Term, targetType: ObjectType): CallFound =
    calls.tryRecordCopy(node, node.name, node.args, node.typeArgs, context, target, targetType) {
      (receiver, method, finalParams) => new Call(receiver, method, finalParams)
    }.map(r => new CallFound(r.orNull)).orNull
  def bidirectional(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext, expected: Type, set: AnyRef): Term =
    fallback.typeMethodCallWithBidirectionalInference(node, target, targetType, context, expected, indices(set)).orNull
  /** Bidirectional inference with the call built by `build` (null when it fails, reported). */
  def bidirectionalBuilt(node: AST.Node, name: String, xs: AnyRef, typeArgs: AnyRef, target: Term, targetType: ObjectType,
                         context: LocalContext, expected: Type, set: AnyRef,
                         build: java.util.function.BiFunction[Method, Array[Term], Term]): Term =
    fallback.typeCallWithBidirectionalInferenceCore(node, name, list(xs), typeArgs.asInstanceOf[List[AST.TypeNode]], target, targetType,
      context, expected, indices(set), (m, ps) => Option(build.apply(m, ps))).orNull
  def extensionCall(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type): Term =
    fallback.tryExtensionMethodCall(node, target, targetType, params, context, expected, reportIfNotFound = false).orNull
  def userExtensionWithTypedArguments(node: AST.MethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                      context: LocalContext, expected: Type): CallFound =
    fallback.tryUserExtensionWithTypedArguments(node, target, targetType, params, context, expected).map(r => new CallFound(r.orNull)).orNull
  def extensionCallWithNamedArgs(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext, expected: Type): CallFound =
    fallback.tryExtensionMethodCallWithNamedArgs(node, target, targetType, context, expected).map(r => new CallFound(r.orNull)).orNull
  def isAmbiguousExtensionCall(targetType: ObjectType, name: String, params: Array[Term], target: Term): Boolean =
    fallback.isAmbiguousExtensionCall(targetType, name, params, target)
  def getter(name: String): String = calls.getter(name)
  def getterBoolean(name: String): String = calls.getterBoolean(name)
  def untypedArgumentDisplay(xs: AnyRef, pretyped: java.util.IdentityHashMap[AST.Expression, Term]): String =
    calls.untypedArgumentDisplay(list(xs), pretyped)

  // ---- errors
  def methodNotFound(node: AST.Node, target: AnyRef, name: String, argTypes: Array[Type], calledStatically: Boolean, argDisplay: String): Unit =
    calls.reportMethodNotFound(node, target, name, argTypes, calledStatically = calledStatically, argDisplay = argDisplay)
  def ambiguousMethod(node: AST.Node, first: Method, second: Method, name: String, argTypes: Array[Type]): Unit =
    calls.reportAmbiguousMethod(node, first, second, name, argTypes)
  def illegalMethodCall(node: AST.Node, method: Method, name: String): Unit = calls.reportIllegalMethodCall(node, method, name)
  def isAccessible(member: MemberRef, context: ClassType): Boolean = MemberAccess.isMemberAccessible(member, context)
  def isAccessibleVia(member: MemberRef, context: ClassType, receiver: AnyRef): Boolean = MemberAccess.isMemberAccessible(member, context, receiver.asInstanceOf[Type])

  // ---- super calls
  def isSuperType(a: AnyRef, b: AnyRef): Boolean = TypeRules.isSuperType(a.asInstanceOf[Type], b.asInstanceOf[Type])
  def interfacesOf(ct: ClassType): Array[ClassType] = ct.interfaces.toArray
  def nameOf(t: AnyRef): String = t.asInstanceOf[Type].name
  def isVoid(t: Type): Boolean = t eq BasicType.VOID
  /** The private synthetic method `access$super$..` that holds a `super.f(..)` for a closure (#2636). */
  def accessorMethod(contextClass: ClassDefinition, name: String, argTypes: Array[Type], method: Method): MethodDefinition =
    new MethodDefinition(null, Modifier.PRIVATE | Modifier.SYNTHETIC, contextClass, name, argTypes, method.returnType, null, method.typeParameters)
  def block(statements: Array[ActionStatement]): StatementBlock = new StatementBlock(null, statements.toSeq*)

  // ---- what MethodCallTyping decides itself
  def candidatesOf(target: ObjectType, name: String): Array[Method] = MethodResolution.candidatesOf(target, name, typing.table_)
  def interfacesOfType(t: ObjectType): Array[ClassType] = t.interfaces.toArray
  /** The arguments of a call the target-typed retyping reads; an empty list for any other node. */
  def callArgs(node: AST.Node): AnyRef = node match {
    case n: AST.MethodCall => n.args
    case n: AST.StaticMethodCall => n.args
    case n: AST.UnqualifiedMethodCall => n.args
    case _ => Nil
  }
  def seqArgs(xs: AnyRef): Array[AST.Expression] = xs.asInstanceOf[Seq[AST.Expression]].toArray
  def typeArgNodes(xs: AnyRef): Array[AST.TypeNode] = xs.asInstanceOf[List[AST.TypeNode]].toArray
  def reportMethodNotFoundPlain(node: AST.Node, target: AnyRef, name: String, argTypes: Array[Type]): Unit =
    calls.reportMethodNotFound(node, target, name, argTypes)
  def ambiguousMethods(node: AST.Node, name: String, methods: Array[Method], argTypes: Array[Type]): Unit =
    calls.reportAmbiguousMethods(node, name, methods, argTypes)
  def safeNavExtension(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, params: Array[Term], context: LocalContext, expected: Type): Term =
    fallback.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected).orNull
  def suppressed(body: java.util.function.Supplier[Term]): Term = typing.withSuppressedReporting(body.get())
  def reportTyping(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def getPrefix: String = MethodNames.GET_PREFIX
  def isPrefix: String = MethodNames.IS_PREFIX
  def DUPLICATE_ARGUMENT: SemanticError = SemanticError.DUPLICATE_ARGUMENT
  def TYPE_ARGUMENT_MUST_BE_REFERENCE: SemanticError = SemanticError.TYPE_ARGUMENT_MUST_BE_REFERENCE

  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def FIELD_NOT_FOUND: SemanticError = SemanticError.FIELD_NOT_FOUND
  def STATIC_CALL_ON_INSTANCE: SemanticError = SemanticError.STATIC_CALL_ON_INSTANCE
  def UNKNOWN_PARAMETER_NAME: SemanticError = SemanticError.UNKNOWN_PARAMETER_NAME
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE
  def CURRENT_INSTANCE_NOT_AVAILABLE: SemanticError = SemanticError.CURRENT_INSTANCE_NOT_AVAILABLE
  def SUPER_CALL_ABSTRACT_METHOD: SemanticError = SemanticError.SUPER_CALL_ABSTRACT_METHOD
  def AMBIGUOUS_METHOD: SemanticError = SemanticError.AMBIGUOUS_METHOD
}
