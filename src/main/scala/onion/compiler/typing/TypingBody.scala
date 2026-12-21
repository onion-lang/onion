package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import TypeNarrowingAnalysis.NarrowingInfo

/** Per-unit typing services shared with the remaining Scala helpers. */
trait TypingBody {
  def owner: Typing
  def operators: Operators
  def controlExpressionTyping: ControlExpressionTyping
  def run(): Unit
  def defaultJobs(): Seq[DefaultScheduling.Job]
  def createEqualsForRef(lhs: Term, rhs: Term): Term
  def extractNarrowing(condition: AST.Expression, context: LocalContext): NarrowingInfo
  def processNodes(nodes: Array[AST.Expression], typeRef: Type, bind: ClosureLocalBinding, context: LocalContext): Term
  def knownNonNullBoxed(actual: Term): Boolean
  def assignability: AssignabilitySupport
  def onionMadeCollection(term: Term): Boolean
  def elementReadReceiver(term: Term): Option[Term]
  def processAssignable(node: AST.Node, expected: Type, actual: Term, suppressNullWarning: Boolean = false): Term
  def processMethodDeclaration(node: AST.MethodDeclaration): Unit
  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit
  def processClassDeclaration(node: AST.ClassDeclaration): Unit
  def processRecordDeclaration(node: AST.RecordDeclaration): Unit
  def processInterfaceDeclaration(node: AST.InterfaceDeclaration): Unit
  def processEnumDeclaration(node: AST.EnumDeclaration): Unit
  def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit
  def processFunctionDeclaration(node: AST.FunctionDeclaration): Unit
  def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration, context: LocalContext): Option[ActionStatement]
  def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term]
  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Option[Term]
  def trySelfMethodQuiet(node: AST.Id, context: LocalContext): Option[Term]
  def isValidCast(source: Type, destination: Type): Boolean
  def castTerm(term: Term, destination: Type): Term
  def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term]
  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement
  def processTopLevelVarDeclaration(node: AST.LocalVariableDeclaration, klass: ClassDefinition, context: LocalContext): Option[ActionStatement]
  def defaultValue(typeRef: Type): Term
  def addReturnNode(node: ActionStatement, returnType: Type): StatementBlock
  def findMethod(node: AST.Node, target: ObjectType, name: String): Method
  def findMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method
  def types(terms: Array[Term]): Array[Type]
  def typeNames(types: Array[Type]): Array[String]
  def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term], receiver: Type = null): Either[Boolean, Method]
  def tryExtensionOperatorMethod(node: AST.Node, name: String, target: Term, targetType: ObjectType, param: Term, expected: Type): Option[Term]
  def addArgument(arg: AST.Argument, context: LocalContext): Type
  def closureMatchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean]
}

object TypingBody {
  private lazy val constructor = Class.forName("onion.compiler.typing.TypingBodyPass")
    .getConstructor(classOf[Typing], classOf[session.TypingUnitContext])

  def create(typing: Typing, unit: session.TypingUnitContext): TypingBody =
    constructor.newInstance(typing, unit).asInstanceOf[TypingBody]

  def binaryKind(name: String): AnyRef = BinaryTerm.Kind.valueOf(name)
  def unaryKind(name: String): AnyRef = UnaryTerm.Kind.valueOf(name)
  def defaultTerm(tp: Type): Term = Term.defaultValue(tp)
  def lookupResult(answer: AnyRef): Either[Boolean, Method] = answer match {
    case found: Method => Right(found)
    case missing: java.lang.Boolean => Left(missing.booleanValue)
    case other => throw new IllegalStateException(s"tryFindMethod answered $other")
  }
  def samResult(answer: Int): Option[Boolean] = answer match {
    case 1 => Some(true)
    case 0 => Some(false)
    case _ => None
  }
}
