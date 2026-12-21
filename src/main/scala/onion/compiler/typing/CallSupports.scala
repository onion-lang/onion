package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.jdk.javaapi.CollectionConverters

/**
 * The method-call helpers written in Onion (`OnionCallSupport.on`): argument preparation,
 * call errors, record `copy` sugar and lambda-argument (bidirectional) inference. Each Scala
 * class keeps its signature and hands the work to the Onion class, which reaches the typing
 * state itself.
 */
object CallSupports {
  private val argumentHelpersClass = LateClass.load("onion.compiler.typing.OnionArgumentHelpers")
  private val callArgumentsClass = LateClass.load("onion.compiler.typing.OnionCallArguments")
  private val reportingClass = LateClass.load("onion.compiler.typing.OnionCallReporting")
  private val recordCopyClass = LateClass.load("onion.compiler.typing.OnionRecordCopy")
  private val fallbackClass = LateClass.load("onion.compiler.typing.OnionCallFallback")

  /** The Onion argument helpers (stateless, one for the compiler). */
  val helpers: ArgumentHelperOps = argumentHelpersClass.getConstructor().newInstance().asInstanceOf[ArgumentHelperOps]

  private def make[T](cls: Class[?], args: AnyRef*): T = cls.getConstructors()(0).newInstance(args*).asInstanceOf[T]

  def callArguments(bodyContext: TypingBodyContext, typed: (AST.Expression, LocalContext, Type) => Option[Term],
                    assignable: (AST.Node, Type, Term) => Term, assignableForJava: (AST.Node, Type, Term) => Term): CallArgumentOps =
    make(callArgumentsClass, bodyContext, typed, assignable, assignableForJava)
  def reporting(bodyContext: TypingBodyContext): CallReportingOps = make(reportingClass, bodyContext)
  def recordCopy(typing: Typing, calls: MethodCallTyping): RecordCopyOps = make(recordCopyClass, typing, calls, null, null)
  def fallback(typing: Typing, calls: MethodCallTyping, extensions: ExtensionMethodFallbackSupport, overloads: CallOverloadSupport): CallFallbackOps =
    make(fallbackClass, typing, calls, extensions, overloads)
}

/** Loads a class the build compiles from the late sources (`src/main/onion-late`). */
private[compiler] object LateClass {
  def load(name: String): Class[?] =
    try Class.forName(name)
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException(s"$name is missing: this compiler was built without its late sources (src/main/onion-late)", e)
    }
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

/** The overload the lambda-argument path chose: `method`, or the two that tie, or neither (no match). */
final class BidirectionalChoice(val method: Method, val first: Method, val second: Method)

/** Scala-only shapes the Onion call parts need: a Scala enum kind, a varargs node, an overload choice made over Scala collections. */
object CallSupportGlue {
  def isVoid(t: Type): Boolean = t eq BasicType.VOID
  /** Division, remainder and `?:`: the binary kinds that can throw or run code. */
  def isDivModElvis(term: BinaryTerm): Boolean =
    term.kind == BinaryTerm.Kind.DIVIDE || term.kind == BinaryTerm.Kind.MOD || term.kind == BinaryTerm.Kind.ELVIS
  def begin(terms: Array[Term]): Term = new Begin(terms)
  def newLocal(context: LocalContext, t: Type): ClosureLocalBinding =
    LocalContext.factory.binding(0, context.add(context.newName, t, isMutable = false), t, isMutable = false, isBoxed = false)
  def primitiveOfBoxName(name: String): BasicType = onion.compiler.toolbox.Boxing.primitiveOfBoxName(name).orNull
  def neverReturnsNormally(closure: AST.ClosureExpression): Boolean = ClosureBodyAnalysis.neverReturnsNormally(closure)
  def ambiguousCallArguments(argTypes: Array[Type], firstVararg: Boolean, secondVararg: Boolean): AnyRef =
    SemanticErrorReporter.AmbiguousCallArguments(argTypes, firstVararg, secondVararg)
  /** The argument types known before the lambdas are typed, in the order the Scala version reported them. */
  def knownArgumentTypes(params: Array[Term]): Array[Type] =
    params.zipWithIndex.collect { case (term, i) if term != null => (i, term.`type`) }.toMap.values.toArray

  /**
   * Overload selection among the instance candidates for the lambda-argument path:
   * `null` when none is applicable, else a [[BidirectionalChoice]].
   */
  def chooseBidirectional(calls: MethodCallTyping, overloads: CallOverloadSupport, node: AST.Node, args: AnyRef, target: Term, candidates: java.util.List[Method], params: Array[Term],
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
}
