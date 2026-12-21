package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.jdk.CollectionConverters.*

/**
 * Lambdas typed. `OnionClosures.on` implements it; The body pass calls it.
 * A result of null means the lambda failed (the error is reported).
 */
trait Closures {
  def typeClosure(node: AST.ClosureExpression, context: LocalContext, expected: Type): Term
  /** Whether the lambda's body fits `target`'s single method as value or void: 1 yes, 0 no,
   *  -1 unknown (see TypingBodyPass.closureMatchesSam). */
  def matchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Int
}

object Closures {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.typing.OnionClosures")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the lambda typing (OnionClosures) is missing from this build", e)
    }
  def create(host: ClosureHost): Closures =
    implementation.getConstructor(classOf[ClosureHost]).newInstance(host).asInstanceOf[Closures]
}

/**
 * What the lambda typing written in Onion reaches of the typing in progress: the frames a
 * lambda body is typed in, the typed tree's Scala-only shapes (sequences, options, tuples)
 * and the helpers shared with the rest of the typing.
 */
final class ClosureHost(typing: Typing, bodyContext: TypingBodyContext, body: TypingBody) {
  private val mentionedNames = new MentionedNames

  // The typing in progress.
  def mapFrom(node: AST.TypeNode): Type = typing.mapFrom(node).orNull
  def isRelaxed(node: AST.TypeNode): Boolean = node.isRelaxed
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)
  def rootClass: ClassType = bodyContext.rootClass
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  def translate(node: AST.BlockExpression, context: LocalContext): ActionStatement = body.translate(node, context)
  def addReturnNode(block: ActionStatement, returnType: Type): ActionStatement = body.addReturnNode(block, returnType)
  def processAssignable(node: AST.Node, expected: Type, term: Term): Term = body.processAssignable(node, expected, term)
  def defaultValue(tp: Type): Term = body.defaultValue(tp)
  /** `block` run in a new frame of `context`, as a lambda body. */
  def inClosure(context: LocalContext, block: java.util.function.Supplier[AnyRef]): AnyRef =
    body.openFrame(context)(body.openClosure(context)(block.get()))
  /** `block` run with errors kept back. */
  def suppressed(block: java.util.function.Supplier[AnyRef]): AnyRef = typing.withSuppressedReporting(block.get())
  /** The memo key of a lambda's result typed against `template`: the lambda, its parameter
   *  types and what its body sees around it (#2452). */
  def inferenceKey(node: AST.ClosureExpression, argTypes: Array[Type], template: Type, context: LocalContext): AnyRef =
    (node, argTypes.toList, template, context.typingViewFor(mentionedNames.of(node)))
  /** The memo key of a lambda's own result, for overload disambiguation. */
  def bodyReturnKey(node: AST.ClosureExpression, argTypes: Array[Type], context: LocalContext): AnyRef =
    (node, argTypes.toList, context.typingViewFor(mentionedNames.of(node)))
  def tryCount: Int = bodyContext.tryCount
  def bareReturnYieldsNull(context: LocalContext): Boolean = context.bareReturnYieldsNull
  def setBareReturnYieldsNull(context: LocalContext, value: Boolean): Unit = context.bareReturnYieldsNull = value
  /** The lambda's method installed as the one `context` types, its enclosing frame closed. */
  def enterMethod(context: LocalContext, method: Method): Unit = {
    context.setMethod(method)
    context.getContextFrame.parent.setAllClosed(true)
  }
  def startReturnCollection(context: LocalContext): AnyRef = context.startReturnTypeCollection()
  def collectedReturns(collection: AnyRef): Array[Type] =
    collection.asInstanceOf[scala.collection.mutable.Buffer[Type]].toArray
  def stopReturnCollection(context: LocalContext): Unit = context.stopReturnTypeCollection()

  // Parameters.
  def assignedNames(closureBody: AST.Node): java.util.Set[String] = bodyContext.assignedNames(closureBody).asJava
  def sharedParameters(names: java.util.List[String], closureBody: AST.Node, assigned: java.util.Set[String]): java.util.Set[String] =
    CapturedVariableScanner.sharedParameters(names.asScala.toList, closureBody, assigned.asScala.toSet).asJava
  def markAsBoxed(context: LocalContext, names: java.util.Set[String]): Unit = context.markAsBoxed(names.asScala.toSet)
  /** `name = arg#name`: a shared parameter copied into its box. */
  def sharedCopy(arg: AST.Argument, argType: Type, from: ClosureLocalBinding, index: Int): ActionStatement =
    new ExpressionActionStatement(
      new SetLocal(arg.location, 0, index, argType, new RefLocal(arg.location, 0, from.index, argType)))
  /** A parameter bound at its erased type re-read at the type the target gives it. */
  def castParameter(bind: ClosureLocalBinding, erased: Type, desired: Type): ActionStatement = {
    val rawBind = LocalContext.factory.binding(bind.frameIndex, bind.index, erased, bind.isMutable, false)
    new ExpressionActionStatement(new SetLocal(bind, new AsInstanceOf(new RefLocal(rawBind), desired)))
  }
  /** The method a lambda implements, with its own parameter types and the target's result. */
  def closureMethod(method: Method, argTypes: Array[Type], result: Type): Method = new Method {
    def modifier: Int = method.modifier
    def affiliation: ClassType = method.affiliation
    def name: String = method.name
    override def arguments: Array[Type] = argTypes.clone()
    override def argumentCount: Int = argTypes.length
    override def argumentTypeAt(index: Int): Type = argTypes(index)
    override def returnType: Type = result
    override def typeParameters: Array[TypedAST.TypeParameter] = Array()
  }
  def newClosure(tp: ClassType, method: Method, block: ActionStatement, mayContainTry: Boolean,
                 producesOnlyNull: Boolean, context: LocalContext): Term = {
    val result = new NewClosure(tp, method, block)
    result.mayContainTry = mayContainTry
    result.producesOnlyNull = producesOnlyNull
    result.frame_=(context.getContextFrame)
    result
  }

  // Types.
  def table: ClassTable = bodyContext.table
  def methods(tp: ClassType): Array[Method] = tp.methods.toArray
  def isAbstract(method: Method): Boolean = Modifier.isAbstract(method.modifier)
  def functionalView(tp: ClassType): ClassType = FunctionalInterfaces.functionalView(tp)
  def classSubstitution(tp: Type): AnyRef = TypeSubstitution.classSubstitution(tp)
  def substitute(tp: Type, classSubst: AnyRef, defaultToBound: Boolean): Type =
    TypeSubstitution.substituteType(tp, classSubst.asInstanceOf[scala.collection.immutable.Map[String, Type]],
      scala.collection.immutable.Map.empty, defaultToBound)
  def noSubstitution: AnyRef = scala.collection.immutable.Map.empty[String, Type]
  def effectiveType(tp: Type): Type = TypeCheckingHelpers.effectiveType(tp)
  def containsTypeVariable(tp: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(tp)
  def sameOrBoxed(expected: Type, actual: Type): Boolean = TypeCheckingHelpers.sameOrBoxed(bodyContext.table, expected, actual)
  def isAssignableWithBoxing(expected: Type, actual: Type): Boolean =
    TypeRelations.isAssignableWithBoxing(expected, actual, bodyContext.table)
  def leastUpperBound(node: AST.Node, left: Type, right: Type): Type =
    TypeCheckingHelpers.leastUpperBound(bodyContext.table, node, left, right, bodyContext.rootClass,
      (n, l, r) => bodyContext.report(SemanticError.INCOMPATIBLE_TYPE, n, l, r))
  def boxedType(bt: BasicType): ClassType = onion.compiler.toolbox.Boxing.boxedType(bodyContext.table, bt)
  /** The primitive a box stands for; null for any other type. */
  def unboxedType(tp: Type): BasicType = onion.compiler.toolbox.Boxing.unboxedType(bodyContext.table, tp).orNull
  def applied(raw: ClassType, args: Array[Type]): ClassType = AppliedClassType(raw, args.toList)
  def isApplied(tp: Type): Boolean = tp.isInstanceOf[AppliedClassType]
  /** The class an applied type instantiates; any other class itself. */
  def rawOf(tp: ClassType): ClassType = tp match {
    case a: AppliedClassType => a.raw
    case other => other
  }
  def typeArguments(tp: Type): Array[Type] = tp match {
    case a: AppliedClassType => a.typeArguments.toArray
    case _ => Array()
  }
  def typeParameterCount(tp: ClassType): Int = tp.typeParameters.length
  def isUnboundedWildcard(tp: Type): Boolean = tp match {
    case w: WildcardType => w.lowerBound.isEmpty && w.upperBound == bodyContext.rootClass
    case _ => false
  }
  def isTypeVariable(tp: Type): Boolean = tp.isInstanceOf[TypeVariableType]
  def nullableInner(tp: Type): Type = tp match {
    case n: NullableType => n.innerType
    case _ => null
  }
  def nullableUnwrap(tp: Type): Type = tp match {
    case n: NullableType => n.unwrap
    case _ => null
  }
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID
  def voidType: Type = BasicType.VOID

  // The typed tree.
  /** A body's terms: those of a `Begin`, or the term itself. */
  def terms(term: Term): Array[Term] = term match {
    case begin: Begin => begin.terms.toArray
    case single => Array(single)
  }
  def termToStatement(term: Term, at: Location): ActionStatement = term match {
    case st: StatementTerm => st.statement
    case other => new ExpressionActionStatement(if (other.location != null) other.location else at, other)
  }
  def definitelyReturns(statement: ActionStatement): Boolean = StatementReachability.definitelyReturns(statement)
  def block(statements: java.util.List[ActionStatement]): ActionStatement = new StatementBlock(statements)
  def returnBlock(location: Location, value: Term): ActionStatement = new StatementBlock(location, new Return(value))
  def returnStatement(location: Location, value: Term): ActionStatement = new Return(location, value)
  def returnValue(value: Term): ActionStatement = new Return(value)
  def nullValue(location: Location): Term = new NullValue(location)

  // The source.
  def containsReturn(node: AST.Node): Boolean = ReturnNodeDetector.containsReturn(node)
  def elements(node: AST.BlockExpression): Array[AST.Node] = node.elements.toArray[AST.Node]
  def arguments(node: AST.ClosureExpression): Array[AST.Argument] = node.args.toArray

  def INTERFACE_REQUIRED: SemanticError = SemanticError.INTERFACE_REQUIRED
  def LAMBDA_ARITY_MISMATCH: SemanticError = SemanticError.LAMBDA_ARITY_MISMATCH
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def LAMBDA_PARAM_TYPE_REQUIRED: SemanticError = SemanticError.LAMBDA_PARAM_TYPE_REQUIRED
  def DUPLICATE_LOCAL_VARIABLE: SemanticError = SemanticError.DUPLICATE_LOCAL_VARIABLE
}
