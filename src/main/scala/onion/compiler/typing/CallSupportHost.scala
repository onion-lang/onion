package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.jdk.javaapi.CollectionConverters

/**
 * The method-call helpers written in Onion (`OnionCallSupport.on`): argument preparation,
 * call errors, record `copy` sugar and lambda-argument (bidirectional) inference. Each Scala
 * class keeps its signature and its original body as the stand-in; it hands the work to the
 * Onion class when there is one and the stand-ins are not forced.
 *
 * `-Donion.callsupport=scala` forces the stand-ins.
 */
object CallSupports {
  private def load(name: String): Class[?] =
    if (System.getProperty("onion.callsupport", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing." + name)
      catch { case _: ClassNotFoundException => null }

  private val argumentHelpersClass = load("OnionArgumentHelpers")
  private val callArgumentsClass = load("OnionCallArguments")
  private val reportingClass = load("OnionCallReporting")
  private val recordCopyClass = load("OnionRecordCopy")
  private val fallbackClass = load("OnionCallFallback")

  /** The Onion argument helpers (stateless, one for the compiler); null when absent. */
  val argumentHelpers: ArgumentHelperOps =
    if (argumentHelpersClass == null) null
    else argumentHelpersClass.getConstructor().newInstance().asInstanceOf[ArgumentHelperOps]

  /** The Onion helpers when they are present and the stand-ins are not forced on this thread. */
  def helpers: ArgumentHelperOps = if (argumentHelpers == null || StandIns.forced) null else argumentHelpers

  private def make[T](cls: Class[?], host: AnyRef): T =
    if (cls == null) null.asInstanceOf[T]
    else cls.getConstructors()(0).newInstance(host).asInstanceOf[T]

  def callArguments(host: CallArgumentHost): CallArgumentOps = make(callArgumentsClass, host)
  def reporting(host: CallReportingHost): CallReportingOps = make(reportingClass, host)
  def recordCopy(host: CallHost): RecordCopyOps = make(recordCopyClass, host)
  def fallback(host: CallHost): CallFallbackOps = make(fallbackClass, host)
}

trait ArgumentHelperOps {
  def mentionsTypeVariable(t: Type): Boolean
  def primitiveOfNonNullBox(slot: Type): BasicType
  def namedArgNames(args: java.util.List[AST.Expression]): java.util.List[String]
  def positionalCount(args: java.util.List[AST.Expression]): Int
  def hasNamedArguments(args: java.util.List[AST.Expression]): Boolean
  def isCompatibleWithNamedArgs(method: Method, names: java.util.Set[String], positionalCount: Int): Boolean
  def findUnknownNamedArg(candidates: java.util.Collection[Method], args: java.util.List[AST.Expression]): AST.NamedArgument
  def parameterNames(candidates: java.util.Collection[Method]): java.util.List[String]
  def fillDefaultArguments(params: Array[Term], method: Method): Array[Term]
  def hasUntypedParams(closure: AST.ClosureExpression): Boolean
  def untypedClosureIndices(args: java.util.List[AST.Expression]): Array[Int]
  def isClosureWithUntypedParams(expr: AST.Expression): Boolean
  def evaluateInWrittenOrder(args: java.util.List[AST.Expression], paramNames: java.util.List[String], params: Array[Term], context: LocalContext): Array[Term]
}

trait CallArgumentOps {
  def processParamsWithExpected(node: AST.Node, params: Array[Term], expectedArgs: Array[Type], method: Method): Array[Term]
  def processParamsWithArgs(args: java.util.List[AST.Expression], params: Array[Term], expectedArgs: Array[Type], method: Method): Array[Term]
  def wrapVarargParams(method: Method, params: Array[Term], expectedArgs: Array[Type]): Array[Term]
  def prepareCallParams(node: AST.Node, args: java.util.List[AST.Expression], method: Method, params: Array[Term], expectedArgs: Array[Type]): Array[Term]
  def processNamedArguments(node: AST.Node, args: java.util.List[AST.Expression], method: Method, context: LocalContext,
                            pretyped: java.util.IdentityHashMap[AST.Expression, Term]): Array[Term]
}

trait CallReportingOps {
  def reportMethodNotFound(node: AST.Node, targetType: AnyRef, name: String, argTypes: Array[Type], isUnqualifiedCall: Boolean,
                           extensionReceiverHint: ObjectType, calledStatically: Boolean, argDisplay: String): Unit
  def untypedArgumentDisplay(args: java.util.List[AST.Expression], pretyped: java.util.IdentityHashMap[AST.Expression, Term]): String
  def isDoBindStep(node: AST.Node, name: String): Boolean
  def isDoStatementBind(node: AST.Node, name: String): Boolean
  def reportAmbiguousMethod(node: AST.Node, first: Method, second: Method, name: String, argTypes: Array[Type]): Unit
  def reportAmbiguousSignature(node: AST.Node, firstAffiliation: AnyRef, firstName: String, firstArguments: Array[Type],
                               secondAffiliation: AnyRef, secondName: String, secondArguments: Array[Type], hint: AnyRef): Unit
  def reportIllegalMethodCall(node: AST.Node, method: Method, name: String): Unit
}

/** How a record `copy` call is made once its method is chosen (`Call` or `SafeCall`). */
trait CopyCallBuilder {
  def build(receiver: Term, method: Method, params: Array[Term]): Term
}

/** What `tryRecordCopy` answers when the call is record-copy sugar: `term` null when an error was reported. */
final class CopyOutcome(val term: Term)

trait RecordCopyOps {
  /** null when the call is not record-copy sugar. */
  def tryRecordCopy(node: AST.Node, name: String, args: java.util.List[AST.Expression], typeArgs: AnyRef, context: LocalContext,
                    target: Term, targetType: ObjectType, buildCallOn: CopyCallBuilder): CopyOutcome
}

/** How a call found by bidirectional inference is built (`super.f(..)` passes its own); null: failed. */
trait ResolvedCallBuilder {
  def build(method: Method, params: Array[Term]): Term
}

trait CallFallbackOps {
  def typeCallCore(node: AST.Node, name: String, args: java.util.List[AST.Expression], argList: AnyRef, target: Term,
                   targetType: ObjectType, context: LocalContext, expected: Type, untyped: AnyRef,
                   buildCall: ResolvedCallBuilder): Term
}

/** What `CallArgumentTypingSupport` was given, for its Onion counterpart. */
final class CallArgumentHost(
  bodyContext: TypingBodyContext,
  typedFn: (AST.Expression, LocalContext, Type) => Option[Term],
  assignable: (AST.Node, Type, Term) => Term,
  assignableForJava: (AST.Node, Type, Term) => Term
) {
  def typed(expr: AST.Expression, context: LocalContext, expected: Type): Term = typedFn(expr, context, expected).orNull
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = assignable(node, expected, term)
  def processAssignableForJavaCallee(node: AST.Node, expected: Type, term: Term): Term = assignableForJava(node, expected, term)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def isSuperType(a: Type, b: Type): Boolean = TypeRules.isSuperType(a, b)
  def containsTypeVariable(t: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(t)
  def dictionaryCount(method: Method): Int = method.typeParameters.toSeq.map(_.constraints.length).sum
  def hasTypeParameter(method: Method, name: String): Boolean = method.typeParameters.exists(_.name == name)
  def defaultValue(arg: MethodArgument): Term = arg.defaultValue.orNull
  def defaultsPending(method: Method): Boolean = method match
    case m: MethodDefinition => m.defaultsPending
    case _ => false
  def newArray(arrayType: ArrayType, values: Array[Term]): Term = new NewArrayWithValues(arrayType, values)
  def primitiveTypeArgumentNullHint: AnyRef = SemanticErrorReporter.PrimitiveTypeArgumentNullHint
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def UNKNOWN_PARAMETER_NAME: SemanticError = SemanticError.UNKNOWN_PARAMETER_NAME
  def DUPLICATE_ARGUMENT: SemanticError = SemanticError.DUPLICATE_ARGUMENT
  def POSITIONAL_AFTER_NAMED: SemanticError = SemanticError.POSITIONAL_AFTER_NAMED
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
}

/** What `MethodCallReportingSupport` reaches, for its Onion counterpart. */
final class CallReportingHost(bodyContext: TypingBodyContext) {
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def isAccessible(member: MemberRef): Boolean = MemberAccess.isMemberAccessible(member, bodyContext.definition)
  def clashedName(cd: ClassDefinition, name: String): Boolean = cd.clashedGeneratedMethodNames.contains(name)
  def methodsOf(obj: ObjectType): java.util.List[Method] = CollectionConverters.asJava(obj.methods)
  def loadOrNull(name: String): ClassType = bodyContext.table.load(name).orNull
  def staticallyImportsRandomInt: Boolean = bodyContext.staticImportedList.getItems.exists { item =>
    item.getName == "onion.OnionMath" && item.importsMethod("randomInt")
  }
  def callArgs(node: AST.Node): java.util.List[AST.Expression] = node match {
    case c: AST.MethodCall => CollectionConverters.asJava(c.args)
    case c: AST.UnqualifiedMethodCall => CollectionConverters.asJava(c.args)
    case c: AST.StaticMethodCall => CollectionConverters.asJava(c.args)
    case _ => java.util.Collections.emptyList()
  }
  def closureArgs(c: AST.ClosureExpression): java.util.List[AST.Argument] = CollectionConverters.asJava(c.args)
  def sourceForm(t: Type): String = onion.compiler.toolbox.TypeFormatting.sourceForm(t)
  def isByte(t: Type): Boolean = t eq BasicType.BYTE
  def ambiguousCallArguments(argTypes: Array[Type], firstVararg: Boolean, secondVararg: Boolean): AnyRef =
    SemanticErrorReporter.AmbiguousCallArguments(argTypes, firstVararg, secondVararg)
  def hexDigitBHint: AnyRef = SemanticErrorReporter.HexDigitBHint
  def doBindVoidHint: AnyRef = SemanticErrorReporter.DoBindVoidHint
  def doStatementVoidHint: AnyRef = SemanticErrorReporter.DoStatementVoidHint
  def doStatementParameter: String = AST.DoStatementParameter
  def DO_STEP_NOT_MONAD: SemanticError = SemanticError.DO_STEP_NOT_MONAD
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
  def AMBIGUOUS_METHOD: SemanticError = SemanticError.AMBIGUOUS_METHOD
  def ILLEGAL_METHOD_CALL: SemanticError = SemanticError.ILLEGAL_METHOD_CALL
}

/**
 * What record `copy` and bidirectional call inference reach: the rest of method-call typing
 * (`MethodCallTyping`), the overload machinery, substitutions and inference, whose Scala
 * collections stay on this side.
 */
final class CallHost(typing: Typing, calls: MethodCallTyping, extensions: ExtensionMethodFallbackSupport,
                     overloads: CallOverloadSupport) {
  def typed(expr: AST.Expression, context: LocalContext, expected: Type): Term = calls.typed(expr, context, expected).orNull
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = calls.processAssignable(node, expected, term)
  def reportDuplicateArgument(node: AST.Node, name: String): Unit = calls.reportDuplicateArgument(node, name)
  /** `argDisplay` "" for none. */
  def reportMethodNotFound(node: AST.Node, targetType: AnyRef, name: String, argTypes: Array[Type], argDisplay: String): Unit =
    calls.reportMethodNotFound(node, targetType, name, argTypes, argDisplay = if (argDisplay == null || argDisplay.isEmpty) null else argDisplay)
  def reportAmbiguousMethod(node: AST.Node, first: Method, second: Method, name: String, argTypes: Array[Type]): Unit =
    calls.reportAmbiguousMethod(node, first, second, name, argTypes)
  def reportIllegalMethodCall(node: AST.Node, method: Method, name: String): Unit = calls.reportIllegalMethodCall(node, method, name)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = typing.report(error, node, items*)
  def problemCount: Int = calls.problemCount
  def untypedArgumentDisplay(args: AnyRef, pretyped: java.util.IdentityHashMap[AST.Expression, Term]): String =
    calls.untypedArgumentDisplay(args.asInstanceOf[List[AST.Expression]], pretyped)
  def currentDefinition: ClassDefinition = typing.currentDefinition
  def isAccessible(member: MemberRef, receiver: Type): Boolean =
    MemberAccess.isMemberAccessible(member, typing.currentDefinition, receiver)
  def METHOD_NOT_ACCESSIBLE: SemanticError = SemanticError.METHOD_NOT_ACCESSIBLE

  // ---- record copy ----
  def recordDefinition(targetType: ObjectType): ClassDefinition = targetType match {
    case d: ClassDefinition => d
    case applied: AppliedClassType =>
      applied.raw match {
        case d: ClassDefinition => d
        case _ => null
      }
    case _ => null
  }
  def componentNames(d: ClassDefinition): Array[String] = d.recordComponents.map(_.map(_._1)).orNull
  def componentTypes(d: ClassDefinition): Array[Type] = d.recordComponents.map(_.map(_._2)).orNull
  def methodsNamed(d: ClassDefinition, name: String): Array[Method] = d.methods(name)
  def isSyntheticRecordMethod(m: Method): Boolean = (m.modifier & Modifier.SYNTHETIC_RECORD) != 0
  def parameterNames(m: Method): Array[String] = m.argumentsWithDefaults.map(_.name)
  def classSubstitution(t: Type): AnyRef = TypeSubstitution.classSubstitution(t)
  def substituteWithBound(t: Type, classSubst: AnyRef): Type =
    TypeSubstitution.substituteType(t, subst(classSubst), scala.collection.immutable.Map.empty, defaultToBound = true)
  def boxForSlot(term: Term, slot: Type): Term = onion.compiler.toolbox.Boxing.boxForSlot(typing.table_, term, slot)
  def withCast(term: Term, t: Type): Term = TypeSubst.withCast(term, t)
  def withClassOnly(t: Type, target: Type): Type = TypeSubst.withClassOnly(t, target)
  def findMethods(target: ObjectType, name: String, params: Array[Term]): Array[Method] = target.findMethod(name, params)
  def newLocal(context: LocalContext, t: Type): ClosureLocalBinding =
    new ClosureLocalBinding(0, context.add(context.newName, t, isMutable = false), t, isMutable = false)
  def begin(first: Term, second: Term): Term = new Begin(first, second)
  def call(target: Term, method: Method, params: Array[Term]): Term = new Call(target, method, params)
  def buildResolvedCall(node: AST.Node, method: Method, params: Array[Term], typeArgs: AnyRef, classSubst: AnyRef,
                        context: LocalContext, raw: java.util.function.Function[Array[Term], Term]): Term =
    calls.buildResolvedCall(node, method, params, typeArgs.asInstanceOf[List[AST.TypeNode]], subst(classSubst), null, context)(
      expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs),
      finalParams => raw.apply(finalParams)
    ).orNull

  // ---- bidirectional inference ----
  def containsIndex(untyped: AnyRef, i: Int): Boolean = untyped.asInstanceOf[Set[Int]].contains(i)
  def typePreliminaryParams(args: AnyRef, context: LocalContext, untyped: AnyRef): Array[Term] =
    calls.typePreliminaryParams(args.asInstanceOf[List[AST.Expression]], context, untyped.asInstanceOf[Set[Int]]).orNull
  def tryExtensionBidirectional(node: AST.MethodCall, target: Term, targetType: ObjectType, context: LocalContext,
                                expected: Type, untyped: AnyRef): Term =
    extensions.tryExtensionMethodCallBidirectional(node, target, targetType, context, expected, untyped.asInstanceOf[Set[Int]]).orNull
  def candidatesOf(targetType: ObjectType, name: String): Array[Method] = MethodResolution.candidatesOf(targetType, name, typing.table_)
  def isStatic(m: Method): Boolean = (m.modifier & AST.M_STATIC) != 0
  /** The argument types known before the lambdas are typed, in the order the stand-in reports them. */
  def knownArgumentTypes(params: Array[Term]): Array[Type] =
    params.zipWithIndex.collect { case (term, i) if term != null => (i, term.`type`) }.toMap.values.toArray

  /**
   * Overload selection among the instance candidates for the lambda-argument path:
   * `null` when none is applicable, else a [[BidirectionalChoice]].
   */
  def chooseBidirectional(node: AST.Node, args: AnyRef, target: Term, candidates: java.util.List[Method], params: Array[Term],
                          context: LocalContext, expected: Type, untyped: AnyRef): BidirectionalChoice = {
    val argList = args.asInstanceOf[List[AST.Expression]]
    val untypedClosureIndices = untyped.asInstanceOf[Set[Int]]
    val nonClosureTypes = params.zipWithIndex.collect { case (term, i) if term != null => (i, term.`type`) }.toMap
    val applicableMethods = overloads.collectPartialInstanceApplicables(target.`type`, CollectionConverters.asScala(candidates), node, params, expected)
    if (applicableMethods.isEmpty) return null
    val disambiguated = overloads.disambiguateClosureOverloads(applicableMethods, untypedClosureIndices, calls.closureSamMatcher(argList, context))
    val closureArities = untypedClosureIndices.toSeq.flatMap { i =>
      if (i >= argList.length) None
      else argList(i) match {
        case c: AST.ClosureExpression => Some(i -> c.args.length)
        case b: AST.BlockExpression => b.elements match {
          case List(c: AST.ClosureExpression) => Some(i -> c.args.length)
          case _ => None
        }
        case _ => None
      }
    }.toMap
    val selection = overloads.selectMostSpecificApplicable(disambiguated, nonClosureTypes.keys.toSeq.sorted) match {
      case CandidateSelection.Ambiguous(_, _) =>
        overloads.selectMostSpecificApplicable(overloads.preferDirectLambdaSlots(disambiguated, closureArities), nonClosureTypes.keys.toSeq.sorted)
      case other => other
    }
    selection match {
      case CandidateSelection.Selected(selected) => new BidirectionalChoice(selected.method, null, null)
      case CandidateSelection.Ambiguous(first, second) => new BidirectionalChoice(null, first.method, second.method)
      case CandidateSelection.NoMatch => new BidirectionalChoice(null, null, null)
    }
  }
  def hierarchySubstitution(target: Term, method: Method): AnyRef =
    TypeSubstitution.hierarchySubstitution(target.`type`, method.affiliation, TypeSubstitution.isSelfReceiver(target))
  def retypeTargetTypedClosures(node: AST.Node, method: Method, args: AnyRef, params: Array[Term], classSubst: AnyRef,
                                context: LocalContext, expected: Type): Array[Term] =
    calls.retypeTargetTypedClosures(node, method, args.asInstanceOf[List[AST.Expression]], params, subst(classSubst), context, expected)
  def inferWithoutDefaults(node: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, expected: Type): AnyRef =
    GenericMethodTypeArguments.inferWithoutDefaults(typing, node, method, params, subst(classSubst), expected)
  def infer(node: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, expected: Type): AnyRef =
    GenericMethodTypeArguments.infer(typing, node, method, params, subst(classSubst), expected)
  def substitute(t: Type, classSubst: AnyRef, methodSubst: AnyRef): Type =
    TypeSubstitution.substituteType(t, subst(classSubst), subst(methodSubst), defaultToBound = false)
  def paramArgs(method: Method, classSubst: AnyRef, methodSubst: AnyRef): Array[Type] =
    TypeSubst.paramArgs(method, subst(classSubst), subst(methodSubst))
  def resultType(method: Method, classSubst: AnyRef, methodSubst: AnyRef): Type =
    TypeSubst.result(method.returnType, subst(classSubst), subst(methodSubst))
  def prepareCallParams(node: AST.Node, args: AnyRef, method: Method, params: Array[Term], expectedArgs: Array[Type]): Array[Term] =
    calls.prepareCallParams(node, args.asInstanceOf[List[AST.Expression]], method, params, expectedArgs).orNull
  def injectDictionaries(node: AST.Node, method: Method, params: Array[Term], classSubst: AnyRef, methodSubst: AnyRef,
                         context: LocalContext): Array[Term] =
    calls.injectDictionaries(node, method, params, subst(classSubst), subst(methodSubst), context).orNull

  private def subst(s: AnyRef): scala.collection.immutable.Map[String, Type] = s.asInstanceOf[scala.collection.immutable.Map[String, Type]]
}

/** The overload the lambda-argument path chose: `method`, or the two that tie, or neither (no match). */
final class BidirectionalChoice(val method: Method, val first: Method, val second: Method)

/** Scala-only shapes the Onion argument helpers need (a Scala enum kind, a varargs node). */
object CallSupportGlue {
  def isVoid(t: Type): Boolean = t eq BasicType.VOID
  /** Division, remainder and `?:`: the binary kinds that can throw or run code. */
  def isDivModElvis(term: BinaryTerm): Boolean =
    term.kind == BinaryTerm.Kind.DIVIDE || term.kind == BinaryTerm.Kind.MOD || term.kind == BinaryTerm.Kind.ELVIS
  def begin(terms: Array[Term]): Term = new Begin(terms)
  def newLocal(context: LocalContext, t: Type): ClosureLocalBinding =
    new ClosureLocalBinding(0, context.add(context.newName, t, isMutable = false), t, isMutable = false)
  def primitiveOfBoxName(name: String): BasicType = onion.compiler.toolbox.Boxing.primitiveOfBoxName(name).orNull
  def neverReturnsNormally(closure: AST.ClosureExpression): Boolean = ClosureBodyAnalysis.neverReturnsNormally(closure)
}
