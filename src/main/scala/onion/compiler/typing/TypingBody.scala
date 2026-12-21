package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.UnaryTerm.Kind as UnaryKind

import TypeNarrowingAnalysis.NarrowingInfo

/**
 * What the typing of one unit's bodies offers the parts that type expressions: type an
 * expression, check an assignment, open a closure or a frame, and the typing rules the
 * dispatcher hands expressions to. [[TypingBodyPass]] implements it.
 */
trait TypingBody {
  def owner: Typing
  def operatorTyping: OperatorTyping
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
  def openClosure[A](context: LocalContext)(block: => A): A
  def openFrame[A](context: LocalContext)(block: => A): A
  def processMethodDeclaration(node: AST.MethodDeclaration): Unit
  def processConstructorDeclaration(node: AST.ConstructorDeclaration): Unit
  def processClassDeclaration(node: AST.ClassDeclaration, context: LocalContext): Unit
  def processRecordDeclaration(node: AST.RecordDeclaration, context: LocalContext): Unit
  def processInterfaceDeclaration(node: AST.InterfaceDeclaration, context: LocalContext): Unit
  def processEnumDeclaration(node: AST.EnumDeclaration, context: LocalContext): Unit
  def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit
  def processFunctionDeclaration(node: AST.FunctionDeclaration, context: LocalContext): Unit
  def processGlobalVariableDeclaration(node: AST.GlobalVariableDeclaration, context: LocalContext): Option[ActionStatement]
  def processLocalAssign(node: AST.Assignment, context: LocalContext): Term
  def processArrayAssign(node: AST.Assignment, context: LocalContext): Term
  def processMemberAssign(node: AST.Assignment, context: LocalContext): Term
  def processEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term
  def processShiftExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term
  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term]
  def processBitExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term
  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term]
  def processRefEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term
  def typedTerms(nodes: Array[AST.Expression], context: LocalContext): Array[Term]
  def typeMemberSelection(node: AST.MemberSelection, context: LocalContext): Option[Term]
  def trySelfMethodQuiet(node: AST.Id, context: LocalContext): Option[Term]
  def typeMethodCall(node: AST.MethodCall, context: LocalContext, expected: Type = null): Option[Term]
  def typeSafeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Option[Term]
  def typeSafeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type = null): Option[Term]
  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type = null): Option[Term]
  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term]
  def typeClassLiteral(node: AST.ClassLiteral): Option[Term]
  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type = null): Option[Term]
  def typeSuperMethodCall(node: AST.SuperMethodCall, context: LocalContext, expected: Type = null): Option[Term]
  def typeIndexing(node: AST.Indexing, context: LocalContext): Option[Term]
  def typeSafeIndexing(node: AST.SafeIndexing, context: LocalContext): Option[Term]
  def typeNotNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Option[Term]
  def typeNewArray(node: AST.NewArray, context: LocalContext): Option[Term]
  def typeNewArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Option[Term]
  def typeNewObject(node: AST.NewObject, context: LocalContext, expected: Type = null): Option[Term]
  def typeStringInterpolation(node: AST.StringInterpolation, context: LocalContext): Option[Term]
  def typeNumericBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term]
  def typeLogicalBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term]
  def typeComparableBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term]
  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term]
  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term]
  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term]
  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, binaryKind: BinaryKind, context: LocalContext): Option[Term]
  def typeAssignment(node: AST.Assignment, context: LocalContext): Option[Term]
  def typeCompoundAssignment(node: AST.Expression, lhs: AST.Expression, rhs: AST.Expression, binaryKind: BinaryKind, context: LocalContext): Option[Term]
  def typeElvis(node: AST.Elvis, context: LocalContext, expected: Type = null): Option[Term]
  def typeCast(node: AST.Cast, context: LocalContext): Option[Term]
  def isValidCast(source: Type, destination: Type): Boolean
  def castTerm(term: Term, destination: Type): Term
  def typeIsInstance(node: AST.IsInstance, context: LocalContext): Option[Term]
  def typeAdditionNode(node: AST.Addition, context: LocalContext): Option[Term]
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
  def typeClosureNode(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term]
  def closureMatchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean]
  def typeLocalVariableDeclarationNode(node: AST.LocalVariableDeclaration, context: LocalContext): Option[Term]
  def typeSimpleExpression(node: AST.Expression, context: LocalContext, expected: Type): Option[Term]
}
