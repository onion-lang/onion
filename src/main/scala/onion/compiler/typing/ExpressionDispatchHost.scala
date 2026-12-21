package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.UnaryTerm.Kind as UnaryKind

/**
 * Which typing rule an expression goes to, as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionExpressionDispatch.on`).
 * [[ExpressionDispatchSupport]] delegates here and keeps its Scala body as the stand-in
 * (`-Donion.expressiondispatch=scala`). A result of null means no term (the error, if any, is
 * already reported).
 */
trait ExpressionDispatch {
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term
}

object ExpressionDispatch {
  private val chosen: Class[?] =
    if (System.getProperty("onion.expressiondispatch", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionExpressionDispatch")
      catch { case _: ClassNotFoundException => null }
  def create(host: ExpressionDispatchHost): ExpressionDispatch =
    if (chosen == null) null
    else chosen.getConstructor(classOf[ExpressionDispatchHost]).newInstance(host).asInstanceOf[ExpressionDispatch]
}

/**
 * The typing rules the Onion dispatcher hands an expression to: one method per rule, each
 * answering a term or null. Operator kinds cross as opaque values named by [[binaryKind]] and
 * [[unaryKind]].
 */
final class ExpressionDispatchHost(body: TypingBodyPass) {
  private def control = body.controlExpressionTyping

  def binaryKind(name: String): AnyRef = BinaryKind.valueOf(name)
  def unaryKind(name: String): AnyRef = UnaryKind.valueOf(name)

  def simple(node: AST.Expression, context: LocalContext, expected: Type): Term =
    body.typeSimpleExpression(node, context, expected).orNull
  def methodCall(node: AST.MethodCall, context: LocalContext, expected: Type): Term =
    body.typeMethodCall(node, context, expected).orNull
  def unqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type): Term =
    body.typeUnqualifiedMethodCall(node, context, expected).orNull
  def memberSelection(node: AST.MemberSelection, context: LocalContext): Term =
    body.typeMemberSelection(node, context).orNull
  def staticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type): Term =
    body.typeStaticMethodCall(node, context, expected).orNull
  def stringInterpolation(node: AST.StringInterpolation, context: LocalContext): Term =
    body.typeStringInterpolation(node, context).orNull
  def addition(node: AST.Addition, context: LocalContext): Term =
    body.typeAdditionNode(node, context).orNull
  def numericBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.typeNumericBinary(node, kind.asInstanceOf[BinaryKind], context).orNull
  def assignment(node: AST.Assignment, context: LocalContext): Term =
    body.typeAssignment(node, context).orNull
  def logicalBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.typeLogicalBinary(node, kind.asInstanceOf[BinaryKind], context).orNull
  def bitBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.processBitExpression(kind.asInstanceOf[BinaryKind], node, context)
  def shift(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.processShiftExpression(kind.asInstanceOf[BinaryKind], node, context)
  def comparison(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.typeComparableBinary(node, kind.asInstanceOf[BinaryKind], context).orNull
  def equality(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.processEquals(kind.asInstanceOf[BinaryKind], node, context)
  def referenceEquality(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term =
    body.processRefEquals(kind.asInstanceOf[BinaryKind], node, context)
  def elvis(node: AST.Elvis, context: LocalContext, expected: Type): Term =
    body.typeElvis(node, context, expected).orNull
  def indexing(node: AST.Indexing, context: LocalContext): Term =
    body.typeIndexing(node, context).orNull
  def safeIndexing(node: AST.SafeIndexing, context: LocalContext): Term =
    body.typeSafeIndexing(node, context).orNull
  def notNullAssertion(node: AST.NotNullAssertion, context: LocalContext): Term =
    body.typeNotNullAssertion(node, context).orNull
  def cast(node: AST.Cast, context: LocalContext): Term =
    body.typeCast(node, context).orNull
  def closure(node: AST.ClosureExpression, context: LocalContext, expected: Type): Term =
    body.typeClosureNode(node, context, expected).orNull
  def isInstance(node: AST.IsInstance, context: LocalContext): Term =
    body.typeIsInstance(node, context).orNull
  def safeMemberSelection(node: AST.SafeMemberSelection, context: LocalContext): Term =
    body.typeSafeMemberSelection(node, context).orNull
  def safeMethodCall(node: AST.SafeMethodCall, context: LocalContext, expected: Type): Term =
    body.typeSafeMethodCall(node, context, expected).orNull
  def unaryNumeric(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term =
    body.typeUnaryNumeric(node, symbol, kind.asInstanceOf[UnaryKind], context).orNull
  def unaryBoolean(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term =
    body.typeUnaryBoolean(node, symbol, kind.asInstanceOf[UnaryKind], context).orNull
  def unaryIntegral(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term =
    body.typeUnaryIntegral(node, symbol, kind.asInstanceOf[UnaryKind], context).orNull
  def newArray(node: AST.NewArray, context: LocalContext): Term =
    body.typeNewArray(node, context).orNull
  def newArrayWithValues(node: AST.NewArrayWithValues, context: LocalContext): Term =
    body.typeNewArrayWithValues(node, context).orNull
  def newObject(node: AST.NewObject, context: LocalContext, expected: Type): Term =
    body.typeNewObject(node, context, expected).orNull
  def postUpdate(node: AST.Expression, term: AST.Expression, symbol: String, kind: AnyRef, context: LocalContext): Term =
    body.typePostUpdate(node, term, symbol, kind.asInstanceOf[BinaryKind], context).orNull
  def staticMemberSelection(node: AST.StaticMemberSelection): Term =
    body.typeStaticMemberSelection(node).orNull
  def classLiteral(node: AST.ClassLiteral): Term =
    body.typeClassLiteral(node).orNull
  def superMethodCall(node: AST.SuperMethodCall, context: LocalContext, expected: Type): Term =
    body.typeSuperMethodCall(node, context, expected).orNull

  def block(node: AST.BlockExpression, context: LocalContext, expected: Type): Term =
    control.typeBlockExpression(node, context, expected).orNull
  def breakExpression(node: AST.BreakExpression, context: LocalContext): Term =
    control.typeBreakExpression(node, context).orNull
  def continueExpression(node: AST.ContinueExpression, context: LocalContext): Term =
    control.typeContinueExpression(node, context).orNull
  def foreachExpression(node: AST.ForeachExpression, context: LocalContext): Term =
    control.typeForeachExpression(node, context).orNull
  def forExpression(node: AST.ForExpression, context: LocalContext): Term =
    control.typeForExpression(node, context).orNull
  def ifExpression(node: AST.IfExpression, context: LocalContext, expected: Type): Term =
    control.typeIfExpression(node, context, expected).orNull
  def returnExpression(node: AST.ReturnExpression, context: LocalContext): Term =
    control.typeReturnExpression(node, context).orNull
  def selectExpression(node: AST.SelectExpression, context: LocalContext, expected: Type): Term =
    control.typeSelectExpression(node, context, expected = expected).orNull
  def synchronizedExpression(node: AST.SynchronizedExpression, context: LocalContext): Term =
    control.typeSynchronizedExpression(node, context).orNull
  def throwExpression(node: AST.ThrowExpression, context: LocalContext): Term =
    control.typeThrowExpression(node, context).orNull
  def tryExpression(node: AST.TryExpression, context: LocalContext, expected: Type): Term =
    control.typeTryExpression(node, context, expected).orNull
  def whileExpression(node: AST.WhileExpression, context: LocalContext): Term =
    control.typeWhileExpression(node, context).orNull
  def loopStatement(node: AST.Expression, context: LocalContext): Term =
    control.typeLoopStatement(node, context).orNull
}
