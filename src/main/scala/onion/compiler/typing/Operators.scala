package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind as BinaryKind
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.TypedAST.UnaryTerm.Kind as UnaryKind
import onion.compiler.TypedAST.UnaryTerm.Kind.*
import onion.compiler.toolbox.Boxing
import onion.compiler.typing.session.TypingBodyContext

/**
 * The binary and unary operators typed. `OnionOperatorTyping.on` implements it.
 * A kind is a `BinaryTerm.Kind` or `UnaryTerm.Kind`, passed through; a
 * result of null means the operands failed (the error is reported).
 */
trait Operators {
  def createEquals(kind: AnyRef, lhs: Term, rhs: Term): Term
  def processEquals(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def processShiftExpression(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term]
  def processBitExpression(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term]
  def processRefEquals(kind: AnyRef, node: AST.BinaryExpression, context: LocalContext): Term
  def typeNumericBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term
  def tryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Term
  def reportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean
  def typeLogicalBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term
  def typeComparableBinary(node: AST.BinaryExpression, kind: AnyRef, context: LocalContext): Term
  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term
  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term
  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: AnyRef, context: LocalContext): Term
  def reportNullableUnaryOperandIfPresent(node: AST.UnaryExpression, term: Term): Boolean
  def processNumericExpression(kind: AnyRef, node: AST.BinaryExpression, lt: Term, rt: Term): Term
  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, kind: AnyRef, context: LocalContext): Term
}

object Operators {
  private val chosen: Class[?] =
    Class.forName("onion.compiler.typing.OnionOperatorTyping")
  def create(host: BodyHost): Operators =
    chosen.getConstructor(classOf[BodyHost]).newInstance(host).asInstanceOf[Operators]
}
