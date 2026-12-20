package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

/**
 * What the expression typing written in Onion reaches of the typing in progress: typing a
 * subexpression, loading a class, reporting an error. Each Onion part takes one of these;
 * the Scala classes it replaces stay as their stand-ins.
 */
final class BodyHost(bodyContext: TypingBodyContext, body: TypingBodyPass) {
  /** `node` typed against `expected` (null for none); null when it fails, its error reported. */
  def typed(node: AST.Expression, context: LocalContext, expected: Type): Term = body.typed(node, context, expected).orNull
  def load(name: String): ClassType = bodyContext.load(name)
  def rootClass: ClassType = bodyContext.rootClass
  def definition: ClassDefinition = bodyContext.definition
  def isMemberAccessible(member: MemberRef, context: ClassType): Boolean = MemberAccess.isMemberAccessible(member, context)
  def report(error: SemanticError, node: AST.Node, items: Array[AnyRef]): Unit = bodyContext.report(error, node, items*)

  def table: ClassTable = bodyContext.table
  /** The method a call means, its error reported when there is none. */
  def findMethod(node: AST.Node, target: ObjectType, name: String, params: Array[Term]): Method =
    body.findMethod(node, target, name, params)
  /** A user-defined operator method for `symbol`; null when there is none. */
  def tryOperatorMethod(node: AST.Node, symbol: String, left: Term, right: Term): Term =
    body.operatorTyping.tryOperatorMethod(node, symbol, left, right).orNull
  def reportNullableOperandIfPresent(node: AST.BinaryExpression, left: Term, right: Term): Boolean =
    body.operatorTyping.reportNullableOperandIfPresent(node, left, right)
  def numericAddition(node: AST.BinaryExpression, left: Term, right: Term): Term =
    body.operatorTyping.processNumericExpression(BinaryTerm.Kind.ADD, node, left, right)
  def boxing(term: Term): Term = onion.compiler.toolbox.Boxing.boxing(bodyContext.table, term)
  def unboxing(term: Term, target: BasicType): Term = onion.compiler.toolbox.Boxing.unboxing(bodyContext.table, term, target)
  /** The primitive a box stands for; null for any other type. */
  def unboxedType(tp: Type): BasicType = onion.compiler.toolbox.Boxing.unboxedType(bodyContext.table, tp).orNull
  def isVoid(tp: Type): Boolean = tp eq BasicType.VOID
  def isNumeric(bt: BasicType): Boolean =
    (bt eq BasicType.BYTE) || (bt eq BasicType.SHORT) || (bt eq BasicType.CHAR) || (bt eq BasicType.INT) ||
      (bt eq BasicType.LONG) || (bt eq BasicType.FLOAT) || (bt eq BasicType.DOUBLE)

  def INCOMPATIBLE_OPERAND_TYPE: SemanticError = SemanticError.INCOMPATIBLE_OPERAND_TYPE
  def IS_NOT_BOXABLE_TYPE: SemanticError = SemanticError.IS_NOT_BOXABLE_TYPE
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def CONSTRUCTOR_NOT_FOUND: SemanticError = SemanticError.CONSTRUCTOR_NOT_FOUND
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
}
