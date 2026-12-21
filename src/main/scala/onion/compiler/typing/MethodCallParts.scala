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
 * `MethodCallTyping` hands each call over through the traits below. A term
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
  private lazy val static = LateClass.load("onion.compiler.typing.OnionStaticCalls")
  private lazy val staticImport = LateClass.load("onion.compiler.typing.OnionStaticImportCalls")
  private lazy val superCalls = LateClass.load("onion.compiler.typing.OnionSuperCalls")
  private lazy val logic = LateClass.load("onion.compiler.typing.OnionMethodCallLogic")
  private lazy val instance = LateClass.load("onion.compiler.typing.OnionInstanceCalls")
  private def make[A](c: Class[?], calls: MethodCallTyping, bodyContext: TypingBodyContext, fallback: MethodCallFallbackSupport): A =
    c.getConstructor(classOf[MethodCallTyping], classOf[TypingBodyContext], classOf[MethodCallFallbackSupport])
      .newInstance(calls, bodyContext, fallback).asInstanceOf[A]
  def staticCalls(calls: MethodCallTyping): StaticCalls = make(static, calls, null, null)
  def staticImportCalls(calls: MethodCallTyping, bodyContext: TypingBodyContext): StaticImportCalls = make(staticImport, calls, bodyContext, null)
  def superCalls(calls: MethodCallTyping, bodyContext: TypingBodyContext, fallback: MethodCallFallbackSupport): SuperCalls =
    make(superCalls, calls, bodyContext, fallback)
  def instanceCalls(calls: MethodCallTyping, bodyContext: TypingBodyContext, fallback: MethodCallFallbackSupport): InstanceCalls =
    make(instance, calls, bodyContext, fallback)
  def methodCallLogic(calls: MethodCallTyping, bodyContext: TypingBodyContext, fallback: MethodCallFallbackSupport): MethodCallLogic =
    make(logic, calls, bodyContext, fallback)
}

/** An overload choice as Onion reads it: kind 0 no match, 1 `first` chosen, 2 `first` and `second` tie. */
final class CallPick(val kind: Int, val first: AnyRef, val second: AnyRef)

/** A lookup that answered: `term` is null when it failed with its error reported. */
final class CallFound(val term: Term)

/**
 * The Scala shapes the call typing in Onion (`MethodCallReach` in `OnionMethodCalls.on`) cannot
 * build itself: Scala `Set`s, `Option`s, `Either`, the overload machinery's collections and
 * curried builders. Stateless: everything it works on is passed in.
 */
object MethodCallGlue {
  private def list(xs: AnyRef): List[AST.Expression] = xs.asInstanceOf[List[AST.Expression]]
  private def indices(xs: AnyRef): Set[Int] = xs.asInstanceOf[Set[Int]]
  private def subst(s: AnyRef): scala.collection.immutable.Map[String, Type] = s.asInstanceOf[scala.collection.immutable.Map[String, Type]]

  /** The positions of the untyped lambdas (`onlyUntyped`) or of every lambda, as a Scala `Set`. */
  def closureIndices(xs: List[AST.Expression], onlyUntyped: Boolean): AnyRef =
    xs.zipWithIndex.collect {
      case (arg, i) if (if (onlyUntyped) ArgumentHelpers.isClosureWithUntypedParams(arg) else arg.isInstanceOf[AST.ClosureExpression]) => i
    }.toSet
  def candidates(calls: MethodCallTyping, target: ObjectType, name: String, static: Boolean): JTreeSet[Method] = {
    val set = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(target, name, set, if (static) calls.isStaticMethod else calls.isInstanceMethod)
    set
  }
  def findMethods(table: ClassTable, definition: ClassDefinition, target: ObjectType, name: String, params: Array[Term],
                  accessibleOnly: Boolean): Array[Method] =
    if (accessibleOnly) MethodResolution.findMethods(target, name, params, table, m => MemberAccess.isMemberAccessible(m, definition))
    else MethodResolution.findMethods(target, name, params, table)
  def staticApplicables(overloads: CallOverloadSupport, typeRef: ClassType, candidates: java.util.Collection[Method], node: AST.Node,
                        params: Array[Term], expected: Type, mappedTypeArgs: Array[Type]): java.util.List[ApplicableMethod] =
    overloads.collectStaticApplicables(typeRef, candidates.asScala, node, params, expected, Option(mappedTypeArgs)).asJava
  def partialApplicables(overloads: CallOverloadSupport, receiver: AnyRef, candidates: java.util.Collection[Method], node: AST.Node,
                         params: Array[Term], expected: Type): java.util.List[ApplicableMethod] =
    overloads.collectPartialInstanceApplicables(receiver.asInstanceOf[Type], candidates.asScala, node, params, expected).asJava
  def disambiguateClosures(overloads: CallOverloadSupport, calls: MethodCallTyping, applicable: java.util.List[ApplicableMethod], set: AnyRef,
                           xs: AnyRef, context: LocalContext): java.util.List[ApplicableMethod] =
    overloads.disambiguateClosureOverloads(applicable.asScala.toList, indices(set), calls.closureSamMatcher(list(xs), context)).asJava
  /** Among tied candidates, those whose lambda slots take the lambda as it is (#2447). */
  def preferDirectLambdaSlots(overloads: CallOverloadSupport, applicable: java.util.List[ApplicableMethod], set: AnyRef,
                              xs: AnyRef): java.util.List[ApplicableMethod] = {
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
  def mostSpecific(overloads: CallOverloadSupport, applicable: java.util.List[ApplicableMethod], relevant: Array[Int],
                   argTypes: Array[Type]): CallPick =
    pick(overloads.selectMostSpecificApplicable(applicable.asScala.toList, relevant.toSeq, argTypes))
  /** The named-argument overload; null when typing an argument failed (reported). */
  def pickNamed(overloads: CallOverloadSupport, candidates: JTreeSet[Method], xs: AnyRef, context: LocalContext,
                substFor: java.util.function.Function[Method, AnyRef], pretyped: java.util.IdentityHashMap[AST.Expression, Term]): CallPick =
    overloads.selectNamedArgumentMethod(candidates, list(xs), context, m => subst(substFor.apply(m)), pretyped).map(pick).orNull
  private def pick(selection: CandidateSelection[?]): CallPick = selection match {
    case CandidateSelection.NoMatch => new CallPick(0, null, null)
    case CandidateSelection.Selected(v) => new CallPick(1, v.asInstanceOf[AnyRef], null)
    case CandidateSelection.Ambiguous(a, b) => new CallPick(2, a.asInstanceOf[AnyRef], b.asInstanceOf[AnyRef])
  }
  def tryFindMethod(calls: MethodCallTyping, node: AST.Node, target: ObjectType, name: String, params: Array[Term]): AnyRef =
    calls.tryFindMethod(node, target, name, params) match {
      case Right(method) => method
      case Left(flag) => java.lang.Boolean.valueOf(flag)
    }
  def retypeForExpected(calls: MethodCallTyping, target: ObjectType, name: String, xs: AnyRef, params: Array[Term], context: LocalContext,
                        static: Boolean, receiver: AnyRef): Array[Term] =
    calls.retypeArgumentsForExpected(target, name, list(xs), params, context, if (static) calls.isStaticMethod else calls.isInstanceMethod,
      receiver.asInstanceOf[Type]).orNull
  def retypeForOverloads(calls: MethodCallTyping, target: ObjectType, name: String, xs: AnyRef, params: Array[Term], context: LocalContext,
                         static: Boolean, receiver: AnyRef, resolves: java.util.function.BiPredicate[Array[Term], Method]): Array[Term] =
    calls.retypeArgumentsForOverloads(target, name, list(xs), params, context, if (static) calls.isStaticMethod else calls.isInstanceMethod,
      receiver.asInstanceOf[Type], (ps, c) => resolves.test(ps, c)).orNull
  def lookupFound(term: Term): AnyRef = MethodFallbackLookup.Found(term)
  def lookupNotFound: AnyRef = MethodFallbackLookup.NotFound
  def lookupError: AnyRef = MethodFallbackLookup.Error
  /** After a call to an erasure-twin extension name: drop the call's own resolution errors (#2475, #2550). */
  def dropTwinResolutionErrors(typing: Typing, start: Int, node: AST.MethodCall): Unit = {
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
  def recordCopy(calls: MethodCallTyping, node: AST.MethodCall, context: LocalContext, target: Term, targetType: ObjectType): CallFound =
    calls.tryRecordCopy(node, node.name, node.args, node.typeArgs, context, target, targetType) {
      (receiver, method, finalParams) => new Call(receiver, method, finalParams)
    }.map(r => new CallFound(r.orNull)).orNull
  /** Bidirectional inference with the call built by `build` (null when it fails, reported). */
  def bidirectionalBuilt(fallback: MethodCallFallbackSupport, node: AST.Node, name: String, xs: AnyRef, typeArgs: AnyRef, target: Term,
                         targetType: ObjectType, context: LocalContext, expected: Type, set: AnyRef,
                         build: java.util.function.BiFunction[Method, Array[Term], Term]): Term =
    fallback.typeCallWithBidirectionalInferenceCore(node, name, list(xs), typeArgs.asInstanceOf[List[AST.TypeNode]], target, targetType,
      context, expected, indices(set), (m, ps) => Option(build.apply(m, ps))).orNull
  /** An `Option[Option[Term]]` read as a lookup that answered (`CallFound`) or not (null). */
  def found(answer: Option[Option[Term]]): CallFound = answer.map(r => new CallFound(r.orNull)).orNull
  def interfaces(t: ObjectType): Array[ClassType] = t.interfaces.toArray
  /** The private synthetic method `access$super$..` that holds a `super.f(..)` for a closure (#2636). */
  def accessorMethod(contextClass: ClassDefinition, name: String, argTypes: Array[Type], method: Method): MethodDefinition =
    new MethodDefinition(null, Modifier.PRIVATE | Modifier.SYNTHETIC, contextClass, name, argTypes, method.returnType, null, method.typeParameters)
  def block(statements: Array[ActionStatement]): StatementBlock = new StatementBlock(null, statements.toSeq*)
}

/** What a fallback lookup answered: a term, nothing to say, or an error already reported. */
private[typing] enum MethodFallbackLookup[+A] {
  case Found(value: A)
  case NotFound
  case Error
}
