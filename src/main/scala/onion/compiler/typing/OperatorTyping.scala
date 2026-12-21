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

final class OperatorTyping(
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {
  import OperatorTyping.*

  private val operators: Operators = Operators.create(new BodyHost(bodyContext, body))
  private def onion: Operators = operators

  def createEquals(kind: BinaryKind, lhs: Term, rhs: Term): Term =
    onion.createEquals(kind, lhs, rhs)

  def processEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    onion.processEquals(kind, node, context)

  def processShiftExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    onion.processShiftExpression(kind, node, context)

  def processComparableExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    onion.processComparableExpression(node, context)

  def processBitExpression(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    onion.processBitExpression(kind, node, context)

  def processLogicalExpression(node: AST.BinaryExpression, context: LocalContext): Array[Term] =
    onion.processLogicalExpression(node, context)

  def processRefEquals(kind: BinaryKind, node: AST.BinaryExpression, context: LocalContext): Term =
    onion.processRefEquals(kind, node, context)

  def typeNumericBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    Option(onion.typeNumericBinary(node, kind, context))

  /**
   * Kotlin-style operator overloading: maps a binary operator to a
   * convention method on the left operand and builds the call when found.
   * Returns None when there is no mapping or no matching method, so callers
   * fall back to the primitive/concat path.
   */

  def tryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Option[Term] =
    Option(onion.tryOperatorMethod(node, symbol, left, right))

  /**
   * A nullable operand (e.g. `n: Int?`) in an arithmetic, comparison, or
   * bitwise binary operator unboxes/dereferences it exactly like member
   * access (`b.field`) or indexing (`b[i]`) does, so it gets the same
   * null-safety diagnostic (E0070) those already-fixed forms report, instead
   * of the generic "operator X is not applicable" (E0001) a genuinely
   * incompatible type gets. Checks the left operand first (mirroring
   * `tryOperatorMethod`, which only ever dispatches off the left operand),
   * then the right. Returns true when it reported, so the caller can skip
   * its own generic report.
   */
  private[typing] def reportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean =
    onion.reportNullableOperandIfPresent(node, left, right)

  def typeLogicalBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    Option(onion.typeLogicalBinary(node, kind, context))

  def typeComparableBinary(node: AST.BinaryExpression, kind: BinaryKind, context: LocalContext): Option[Term] =
    Option(onion.typeComparableBinary(node, kind, context))

  def typeUnaryNumeric(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    Option(onion.typeUnaryNumeric(node, symbol, kind, context))

  /** ~x — integral operands only; byte/short/char promote to int like Java. */
  def typeUnaryIntegral(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    Option(onion.typeUnaryIntegral(node, symbol, kind, context))

  def typeUnaryBoolean(node: AST.UnaryExpression, symbol: String, kind: UnaryKind, context: LocalContext): Option[Term] =
    Option(onion.typeUnaryBoolean(node, symbol, kind, context))

  /**
   * A nullable operand (e.g. `n: Int?`) in a unary operator (`-x`, `+x`,
   * `~x`, `!x`) unboxes/dereferences it exactly like the equivalent binary
   * operators do (see `reportNullableOperandIfPresent` above), so it gets
   * the same null-safety diagnostic (E0070) those already report, instead
   * of the generic "operator X is not applicable" (E0001) a genuinely
   * incompatible type gets. Returns true when it reported, so the caller
   * can skip its own generic report.
   */
  private[typing] def reportNullableUnaryOperandIfPresent(node: AST.UnaryExpression, term: Term): Boolean =
    onion.reportNullableUnaryOperandIfPresent(node, term)

  def typePostUpdate(node: AST.Expression, termNode: AST.Expression, symbol: String, binaryKind: BinaryKind, context: LocalContext): Option[Term] =
    Option(onion.typePostUpdate(node, termNode, symbol, binaryKind, context))

  def processNumericExpression(kind: BinaryKind, node: AST.BinaryExpression, lt: Term, rt: Term): Term =
    onion.processNumericExpression(kind, node, lt, rt)

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def tryFindMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Either[Boolean, Method] =
    body.tryFindMethod(node, target, name, params)

  private def types(terms: Array[Term]): Array[Type] =
    body.types(terms)


  private def numeric(symbol: Type): Boolean =
    symbol.isBasicType && numericTypes.contains(symbol.asInstanceOf[BasicType])

  private def promote(left: Type, right: Type): Type =
    if (!numeric(left) || !numeric(right)) null
    else if ((left eq BasicType.DOUBLE) || (right eq BasicType.DOUBLE)) BasicType.DOUBLE
    else if ((left eq BasicType.FLOAT) || (right eq BasicType.FLOAT)) BasicType.FLOAT
    else if ((left eq BasicType.LONG) || (right eq BasicType.LONG)) BasicType.LONG
    else BasicType.INT

}

object OperatorTyping {
  // Constant tables, built once: they sat in the class body and were rebuilt per instance.
  private val operatorMethodNames: Map[String, String] =
    Map("+" -> "plus", "-" -> "minus", "*" -> "times", "/" -> "div", "%" -> "rem")

  private val numericTypes: Set[BasicType] = Set(
    BasicType.BYTE, BasicType.SHORT, BasicType.CHAR, BasicType.INT,
    BasicType.LONG, BasicType.FLOAT, BasicType.DOUBLE
  )
}
