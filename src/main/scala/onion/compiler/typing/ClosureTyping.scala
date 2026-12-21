package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.jdk.CollectionConverters.*

final class ClosureTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val closures: Closures = Closures.create(new ClosureHost(typing, bodyContext, body))
  private def inOnion: Closures = closures

  def typeClosure(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term] =
    Option(inOnion.typeClosure(node, context, expected))

  /**
   * For SAM overload disambiguation (e.g. ExecutorService.submit): whether this
   * lambda is value/void compatible with `target` treated as a functional
   * interface. A value-producing body matches a non-void SAM (Callable), a void
   * body matches a void SAM (Runnable). Returns None when `target` is not a
   * single-abstract-method interface, the arities differ, the body's type can't
   * be inferred, or the body never returns normally (throw-only: compatible with
   * both) -- callers must not filter on None.
   */
  private[typing] def matchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] =
    inOnion.matchesSam(node, context, target) match {
      case 1 => Some(true)
      case 0 => Some(false)
      case _ => None
    }

  // SAM disambiguation asks this once per candidate overload, and the candidates of one
  // call site nearly always hand the lambda the same parameter types -- so the speculative
  // typing of the body (a full walk under suppressed reporting) is memoized per
  // (closure, parameter types, what the body sees around it). Types are interned, so the
  // list compares by identity.
  private type View = (Map[String, Type], Map[String, Type], Map[String, Type])

  private def leastUpperBound(node: AST.Node, left: Type, right: Type): Type =
    TypeCheckingHelpers.leastUpperBound(bodyContext.table, node, left, right, bodyContext.rootClass,
      (n, l, r) => bodyContext.report(INCOMPATIBLE_TYPE, n, l, r))

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  private def defaultValue(tp: Type): Term =
    body.defaultValue(tp)

  /** Recursively check if a type contains any type variables */
  private def containsTypeVariable(typ: Type): Boolean =
    TypeCheckingHelpers.containsTypeVariable(typ)

  private def containsReturn(node: AST.Node): Boolean =
    ReturnNodeDetector.containsReturn(node)

  private def sameOrBoxed(expected: Type, actual: Type): Boolean =
    TypeCheckingHelpers.sameOrBoxed(bodyContext.table, expected, actual)
}
