package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

/**
 * Member selection resolved (`x.name`, `x?.name`): `OnionMemberSelections.on` implements it;
 * [[MethodCallTyping]] delegates to it.
 * Each answer is null where the Scala signature answers None.
 */
trait MemberSelections {
  def normalizeMemberSelectionTarget(node: AST.MemberSelection, target: Term): ResolvedMemberSelectionTarget
  def normalizeSafeMemberSelectionTarget(node: AST.SafeMemberSelection, target: Term): ResolvedMemberSelectionTarget
  def resolveMemberSelection(node: AST.Node, targetType: ObjectType, name: String, reportErrorIfMissing: Boolean): ResolvedMemberSelection
}

object MemberSelections {
  private val chosen: Class[?] = LateClass.load("onion.compiler.typing.OnionMemberSelections")
  def create(host: MemberSelectionHost): MemberSelections =
    chosen.getConstructor(classOf[MemberSelectionHost]).newInstance(host).asInstanceOf[MemberSelections]
}

/**
 * `x?.name` and `x?.m(..)` typed: `OnionSafeNavigations.on` implements it;
 * [[MethodCallTyping]] delegates to it.
 * Each answer is null where the Scala signature answers None.
 */
trait SafeNavigations {
  def typeSafeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Term
  def typeSafeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type): Term
}

object SafeNavigations {
  private val chosen: Class[?] = LateClass.load("onion.compiler.typing.OnionSafeNavigations")
  def create(host: MemberSelectionHost): SafeNavigations =
    chosen.getConstructor(classOf[MemberSelectionHost]).newInstance(host).asInstanceOf[SafeNavigations]
}

/**
 * What `OnionMemberSelections.on` and `OnionSafeNavigations.on` reach of the typing in
 * progress. An `Option[Option[Term]]` of the Scala signature crosses as an array: null when the
 * case is not handled, else one element, itself null when handled with its error reported.
 */
final class MemberSelectionHost(
  typing: Typing,
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping
) {
  private lazy val overloadSupport = new CallOverloadSupport(calls.typing, calls)

  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def definition: ClassDefinition = bodyContext.definition
  def rootClass: ClassType = bodyContext.rootClass

  def isNullableTypeVariable(tp: Type): Boolean = tp match {
    case tv: TypeVariableType => tv.nullability == Nullability.Nullable
    case _ => false
  }
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID
  def isStatic(method: Method): Boolean = (method.modifier & AST.M_STATIC) != 0

  // Member lookup.
  def findField(targetType: ObjectType, name: String): FieldRef = MemberAccess.findField(targetType, name)
  def isFieldAccessible(field: FieldRef, targetType: ObjectType): Boolean =
    MemberAccess.isMemberAccessible(field, bodyContext.definition, targetType)
  def getterName(name: String): String = calls.getter(name)
  def booleanGetterName(name: String): String = calls.getterBoolean(name)
  /** The zero-argument method `name` on `targetType`: the method; `true` when there is none
   *  (look further); `false` when the call is ambiguous (reported, stop). */
  def getterLookup(node: AST.Node, targetType: ObjectType, name: String): AnyRef =
    calls.tryFindMethod(node, targetType, name, Array.empty, receiver = targetType) match {
      case Right(method) => method
      case Left(more) => java.lang.Boolean.valueOf(more)
    }
  def ensureTypeAccessible(node: AST.Node, tp: ObjectType): Boolean =
    MemberAccess.ensureTypeAccessible(typing, node, tp, bodyContext.definition)
  def boxing(term: Term): Term = Boxing.boxing(bodyContext.table, term)
  def boxedType(bt: BasicType): ClassType = Boxing.boxedType(bodyContext.table, bt)
  /** Whether `target` reads a top-level script `var`, which a null check never narrows (#2026). */
  def readsTopLevelVar(target: Term): Boolean = target match {
    case ref: RefStaticField =>
      !Modifier.isFinal(ref.field.modifier) && bodyContext.topLevelClass.contains(ref.field.affiliation)
    case _ => false
  }

  // Results.
  def arrayLengthSelection: ResolvedMemberSelection = ResolvedArrayLengthSelection
  def isArrayLengthSelection(r: ResolvedMemberSelection): Boolean = r eq ResolvedArrayLengthSelection
  def target(term: Term, targetType: ObjectType): ResolvedMemberSelectionTarget = ResolvedMemberSelectionTarget(term, targetType)

  // `?.` typing.
  def typed(node: AST.Expression, context: LocalContext): Term = calls.typed(node, context).orNull
  def typedArguments(node: AST.SafeMethodCall, context: LocalContext): Array[Term] = calls.typedTerms(node.args.toArray, context)
  def normalizeSafeMemberSelectionTarget(node: AST.SafeMemberSelection, target: Term): ResolvedMemberSelectionTarget =
    calls.normalizeSafeMemberSelectionTarget(node, target).orNull
  def normalizeSafeMethodCallTarget(node: AST.SafeMethodCall, target: Term): ResolvedMethodTarget =
    calls.normalizeSafeMethodCallTarget(node, target).orNull
  def resolveMemberSelection(node: AST.Node, targetType: ObjectType, name: String, report: Boolean): ResolvedMemberSelection =
    calls.resolveMemberSelection(node, targetType, name, report).orNull
  def reportIllegalMethodCall(node: AST.Node, method: Method, name: String): Unit = calls.reportIllegalMethodCall(node, method, name)
  def reportMethodNotFound(node: AST.Node, targetType: AnyRef, name: String): Unit =
    calls.reportMethodNotFound(node, targetType, name, Array[Type]())
  def tryZeroArgExtensionAccessForSafeNav(node: AST.Node, name: String, target: Term, targetType: ObjectType, context: LocalContext): Term =
    calls.tryZeroArgExtensionAccessForSafeNav(node, name, target, targetType, context, null).orNull
  def safeFieldAccess(location: Location, target: Term, field: FieldRef): Term = new SafeFieldAccess(location, target, field)
  def safeArrayLength(location: Location, target: Term): Term =
    new SafeFieldAccess(location, target, new FieldDefinition(location, 0, null, "length", BasicType.INT))
  def safeCall(location: Location, target: Term, method: Method, params: Array[Term]): Term = new SafeCall(location, target, method, params)

  def hasNamedArguments(node: AST.SafeMethodCall): Boolean = ArgumentHelpers.hasNamedArguments(node.args)
  def hasUntypedLambdas(node: AST.SafeMethodCall): Boolean = ArgumentHelpers.untypedClosureIndicesOf(node.args).nonEmpty
  def argumentCount(node: AST.SafeMethodCall): Int = node.args.length
  def plainCall(node: AST.SafeMethodCall): AST.MethodCall = AST.MethodCall(node.location, node.target, node.name, AST.items(node.args), AST.items(node.typeArgs))
  def castTerm(location: Location, target: Term, tp: Type): Term = new AsInstanceOf(location, target, tp)
  def typeMethodCallOnObject(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext, expected: Type): Term =
    calls.typeMethodCallOnObject(node, target, targetType, null, context, expected).orNull
  def withCast(term: Term, tp: Type): Term = TypeSubst.withCast(term, tp)
  def nullableOf(tp: Type): Type = NullableType.of(tp)
  /** `target?.m(..)` for an extension method's static `call`: its first parameter is the receiver. */
  def safeExtensionCall(location: Location, target: Term, call: CallStatic): Term = {
    val receiverBasicType = call.method.arguments.headOption.collect { case bt: BasicType => bt }
    new SafeStaticExtensionCall(location, target, call.target, call.method, receiverBasicType, call.parameters.tail)
  }

  def tryRecordCopy(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, context: LocalContext): Array[Term] =
    calls.tryRecordCopy(node, node.name, node.args, node.typeArgs, context, target, targetType) {
      (receiver, method, finalParams) => new SafeCall(node.location, receiver, method, finalParams)
    }.map(r => Array(r.orNull)).orNull
  def findMethods(targetType: ObjectType, name: String, params: Array[Term]): Array[Method] =
    MethodResolution.findMethods(targetType, name, params, bodyContext.table)
  def findAccessibleMethods(targetType: ObjectType, name: String, params: Array[Term]): Array[Method] =
    MethodResolution.findMethods(targetType, name, params, bodyContext.table, m => MemberAccess.isMemberAccessible(m, bodyContext.definition))
  def isMemberAccessible(member: MemberRef): Boolean = MemberAccess.isMemberAccessible(member, bodyContext.definition)
  def isAccessibleThrough(member: MemberRef, receiver: Type): Boolean = MemberAccess.isMemberAccessible(member, bodyContext.definition, receiver)
  def tryExtensionMethodCallForSafeNav(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, params: Array[Term],
                                      context: LocalContext, expected: Type): Term =
    calls.tryExtensionMethodCallForSafeNav(node, target, targetType, params, context, expected).orNull
  def selectSingleMethod(node: AST.Node, targetType: ObjectType, name: String, methods: Array[Method], params: Array[Term]): Method =
    calls.selectSingleMethod(node, targetType, name, methods, calls.types(params)).orNull
  /** `target?.method(params)` with its arguments checked and the result typed at the receiver's type arguments. */
  def buildSafeCall(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, method: Method, params: Array[Term],
                    context: LocalContext, expected: Type): Term = {
    val classSubst = TypeSubstitution.hierarchySubstitution(targetType, method.affiliation)
    calls.buildResolvedCall(node, method, params, node.typeArgs, classSubst, expected, context)(
      expectedArgs => calls.prepareCallParams(node, node.args, method, params, expectedArgs),
      finalParams => new SafeCall(node.location, target, method, finalParams)
    ).orNull
  }

  // Named arguments.
  def instanceCandidates(targetType: ObjectType, name: String): JTreeSet[Method] = {
    val candidates = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(targetType, name, candidates, calls.isInstanceMethod)
    candidates
  }
  def tryExtensionMethodCallWithNamedArgsForSafeNav(node: AST.SafeMethodCall, target: Term, targetType: ObjectType,
                                                    context: LocalContext, expected: Type): Array[Term] =
    calls.tryExtensionMethodCallWithNamedArgsForSafeNav(node, target, targetType, context, expected).map(r => Array(r.orNull)).orNull
  /** The overload named arguments choose: null when that fails (reported), else a selection. */
  def selectNamedArgumentMethod(node: AST.SafeMethodCall, candidates: JTreeSet[Method], targetType: ObjectType, context: LocalContext,
                                pretyped: java.util.IdentityHashMap[AST.Expression, Term]): AnyRef =
    overloadSupport.selectNamedArgumentMethod(candidates, node.args, context,
      m => TypeSubstitution.hierarchySubstitution(targetType, m.affiliation), pretyped).orNull
  def selectedMethod(selection: AnyRef): Method = selection match {
    case CandidateSelection.Selected(m: Method) => m
    case _ => null
  }
  /** The two equally good methods of an ambiguous selection; null for another selection. */
  def ambiguousMethods(selection: AnyRef): Array[Method] = selection match {
    case CandidateSelection.Ambiguous(first: Method, second: Method) => Array(first, second)
    case _ => null
  }
  /** No overload takes the named arguments: an unknown name is E0089, else no method fits. */
  def reportNoNamedMatch(node: AST.SafeMethodCall, candidates: JTreeSet[Method], targetType: ObjectType): Unit =
    ArgumentHelpers.findUnknownNamedArg(candidates.asScala, node.args) match {
      case Some(named) =>
        bodyContext.report(UNKNOWN_PARAMETER_NAME, named, named.name, ArgumentHelpers.parameterNameCandidates(candidates.asScala))
      case None => calls.reportMethodNotFound(node, targetType, node.name, Array[Type]())
    }
  def reportAmbiguousMethod(node: AST.Node, first: Method, second: Method, name: String): Unit =
    calls.reportAmbiguousMethod(node, first, second, name)
  def reportMethodNotAccessible(node: AST.SafeMethodCall, method: Method): Unit =
    bodyContext.report(METHOD_NOT_ACCESSIBLE, node, method.affiliation, node.name, method.arguments, bodyContext.definition)
  /** `target?.method(name = ..)` with the named arguments ordered, defaulted and checked. */
  def buildNamedSafeCall(node: AST.SafeMethodCall, target: Term, targetType: ObjectType, method: Method, context: LocalContext,
                         expected: Type, pretyped: java.util.IdentityHashMap[AST.Expression, Term]): Term = {
    val classSubst = TypeSubstitution.hierarchySubstitution(targetType, method.affiliation)
    calls.processNamedArguments(node, node.args, method, context, pretyped).flatMap { params =>
      calls.buildResolvedCall(node, method, params, node.typeArgs, classSubst, expected, context)(
        expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, method)
          .map(ArgumentHelpers.evaluateInWrittenOrder(node.args, method.argumentsWithDefaults.toSeq.map(_.name), _, context)),
        finalParams => new SafeCall(node.location, target, method, finalParams)
      )
    }.orNull
  }

  def TYPE_PARAMETER_MAY_BE_NULL: SemanticError = SemanticError.TYPE_PARAMETER_MAY_BE_NULL
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def FIELD_NOT_FOUND: SemanticError = SemanticError.FIELD_NOT_FOUND
  def FIELD_NOT_ACCESSIBLE: SemanticError = SemanticError.FIELD_NOT_ACCESSIBLE
  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
}

private[typing] sealed trait ResolvedMemberSelection
private[typing] case object ResolvedArrayLengthSelection extends ResolvedMemberSelection
private[typing] final case class ResolvedFieldSelection(field: FieldRef) extends ResolvedMemberSelection
private[typing] final case class ResolvedGetterSelection(method: Method) extends ResolvedMemberSelection

private[typing] final case class ResolvedMemberSelectionTarget(
  term: Term,
  targetType: ObjectType
)
