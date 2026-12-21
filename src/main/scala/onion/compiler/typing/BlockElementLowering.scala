package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.TypedAST.BinaryTerm.Kind.*
import onion.compiler.typing.session.TypingBodyContext

import scala.collection.mutable.Buffer

final class BlockElementLowering(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  /**
   * Checks if a statement is "terminating" (never falls through to the next statement).
   */
  private def isTerminating(stmt: ActionStatement): Boolean = stmt match {
    case _: Return | _: Throw | _: Break | _: Continue => true
    case block: StatementBlock =>
      block.statements.nonEmpty && isTerminating(block.statements.last)
    case ifStmt: IfStatement =>
      // If statement only terminates if both branches exist and both terminate
      ifStmt.elseStatement != null &&
        isTerminating(ifStmt.thenStatement) &&
        isTerminating(ifStmt.elseStatement)
    case _ => false
  }

  /** The Onion lowering (`OnionBlockElements.on`. */
  private val inOnion: BlockElements = BlockElements.create(new LoweringHost(typing, bodyContext, body))
  private def onion: BlockElements = inOnion

  def translate(node: AST.BlockElement, context: LocalContext): ActionStatement =
    onion.translate(node, context)

  private def typed(node: AST.Expression, context: LocalContext, expected: Type = null): Option[Term] =
    body.typed(node, context, expected)

  private def addArgument(arg: AST.Argument, context: LocalContext): Type =
    body.addArgument(arg, context)

  /** The element type of a collection, via its java.lang.Iterable view. */
  private def iterableElementType(tp: Type): Option[Type] = tp match {
    // `[T extends Iterable[Int]]`: the bound carries the element type.
    case tv: TypeVariableType => iterableElementType(tv.upperBound)
    case ct: ClassType =>
      bodyContext.table.appliedViewsOf(ct)(AppliedTypeViews.collectAppliedViewsFrom(ct)).collectFirst {
        case (raw, applied) if raw.name == "java.lang.Iterable" && applied.typeArguments.nonEmpty =>
          applied.typeArguments.head
      }
    case _ => None
  }

  private val boxTypeNames: Set[String] = Set(
    "java.lang.Integer", "java.lang.Long", "java.lang.Double", "java.lang.Float",
    "java.lang.Short", "java.lang.Byte", "java.lang.Character", "java.lang.Boolean"
  )

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  private def defaultValue(typeRef: Type): Term =
    body.defaultValue(typeRef)

  private def findMethod(node: AST.Node, target: ObjectType, name: String): Method =
    body.findMethod(node, target, name)

  /** The `prelude` of a pair foreach whose target is not a Map: E0103 was reported. */
  private val PairForeachRejected: ActionStatement = new NOP(null: Location)

  /**
   * Attaches a label to the loop produced by translating a labeled
   * statement. for/foreach lower to a block whose last statement is the
   * loop, so the search recurses into trailing positions.
   */
  private def attachLoopLabel(stmt: ActionStatement, name: String): ActionStatement = stmt match {
    case loop: ConditionalLoop =>
      new ConditionalLoop(loop.location, loop.condition, loop.stmt, loop.isPostTest, name, loop.update)
    case block: StatementBlock if block.statements.nonEmpty =>
      val relabeled = block.statements.dropRight(1) :+ attachLoopLabel(block.statements.last, name)
      new StatementBlock(relabeled.toIndexedSeq*)
    case other => other
  }

}

object BlockElementLowering {
  /** Whether a `val`'s initializer is a call, which decides the wording of the void hint (#3544). */
  private[typing] def isCallExpression(e: AST.Expression): Boolean = e match
    case _: AST.MethodCall | _: AST.SafeMethodCall | _: AST.UnqualifiedMethodCall | _: AST.StaticMethodCall |
         _: AST.TraitMethodCall | _: AST.SuperMethodCall => true
    case _ => false
}
