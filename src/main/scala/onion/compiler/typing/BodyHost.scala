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

  /** A type written in the source; null when it does not resolve (its error reported). */
  def mapFrom(node: AST.TypeNode): Type = body.owner.mapFrom(node).orNull
  def addArgument(arg: AST.Argument, context: LocalContext): Type = body.addArgument(arg, context)
  /** `body` run in a new scope of `context`. */
  def inScope(context: LocalContext, body: java.util.function.Supplier[Term]): Term = context.openScope(body.get())
  def typeBlockExpression(node: AST.BlockExpression, context: LocalContext, expected: Type): Term =
    body.controlExpressionTyping.typeBlockExpression(node, context, expected).orNull
  def termToStatement(node: AST.Node, term: Term): ActionStatement = body.controlExpressionTyping.termToStatement(node, term)
  def assignBranch(node: AST.Node, term: Term, resultVar: ClosureLocalBinding, resultType: Type): ActionStatement =
    body.controlExpressionTyping.assignBranch(node, term, resultVar, resultType)
  def statementTerm(statement: ActionStatement, termType: Type, location: Location): Term =
    body.controlExpressionTyping.statementTerm(statement, termType, location)
  /** The join of branch types, checked against the expected type; null when there is none (reported). */
  def foldLubAgainst(node: AST.Node, expected: Type, types: Array[Type]): Type = {
    val control = body.controlExpressionTyping
    control.foldLub(node, types.toSeq).map(control.checkErasedJoinAgainst(expected, _, types.toSeq)).orNull
  }
  def voidType: Type = BasicType.VOID
  def catchCount(node: AST.TryExpression): Int = node.recClauses.length
  def catchArgument(node: AST.TryExpression, i: Int): AST.Argument = node.recClauses(i)._1
  def catchBody(node: AST.TryExpression, i: Int): AST.BlockExpression = node.recClauses(i)._2
  def checkUnreachableCatchClause(node: AST.TryExpression, catchTypes: Array[Type], valid: Array[Boolean], i: Int,
                                  argument: AST.Argument, argType: Type, catchBody: AST.BlockExpression): Unit =
    DuplicationChecks.checkUnreachableCatchClause(bodyContext, node.recClauses, catchTypes, valid, i, argument, argType, catchBody)
  def countTry(): Unit = bodyContext.tryCount += 1
  def tryStatement(location: Location, bindings: Array[ClosureLocalBinding], inits: Array[Term], tryStatement: ActionStatement,
                   catchBindings: Array[ClosureLocalBinding], catchStatements: Array[ActionStatement], finallyStatement: ActionStatement): ActionStatement =
    new Try(location, bindings.zip(inits), tryStatement, catchBindings, catchStatements, finallyStatement)

  def NULLABLE_MEMBER_ACCESS: SemanticError = SemanticError.NULLABLE_MEMBER_ACCESS
  def boxedType(bt: BasicType): ClassType = onion.compiler.toolbox.Boxing.boxedType(bodyContext.table, bt)
  def isChar(bt: BasicType): Boolean = bt eq BasicType.CHAR
  /** The numeric primitives codegen unboxes through `java.lang.Number`, in the stand-in's order. */
  def numericCastTypes: Array[BasicType] =
    Array(BasicType.INT, BasicType.LONG, BasicType.SHORT, BasicType.BYTE, BasicType.FLOAT, BasicType.DOUBLE)
  def boxSupertypeAccepts(ct: ClassType, boxed: ClassType): Boolean = TypeRelations.boxSupertypeAccepts(bodyContext.table, ct, boxed)
  def ownViewRejects(expected: Type, actual: Type): Boolean = TypeRelations.ownViewRejects(bodyContext.table, expected, actual)
  /** A type written in the source, read with this body's names; null when it does not resolve. */
  def mapFromBody(node: AST.TypeNode): Type = body.owner.mapFrom(node, bodyContext.mapper).orNull
  /** The item an E0000 for a cast carries: the variable cast, and whether its `?` was dropped. */
  def castSource(name: String, nullable: Boolean): AnyRef = SemanticErrorReporter.CastSource(name, nullable)
  def warnUncheckedCast(location: Location, source: String, destination: String): Unit = {
    bodyContext.warningReporter.setSourceFile(bodyContext.sourceFile)
    bodyContext.warningReporter.uncheckedCast(location, source, destination)
  }
  def asReference(term: Term): Term = onion.compiler.toolbox.Boxing.asReference(bodyContext.table, term)

  def INCOMPATIBLE_OPERAND_TYPE: SemanticError = SemanticError.INCOMPATIBLE_OPERAND_TYPE
  def IS_NOT_BOXABLE_TYPE: SemanticError = SemanticError.IS_NOT_BOXABLE_TYPE
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def CONSTRUCTOR_NOT_FOUND: SemanticError = SemanticError.CONSTRUCTOR_NOT_FOUND
  def METHOD_NOT_FOUND: SemanticError = SemanticError.METHOD_NOT_FOUND
}
