package onion.compiler.typing

import onion.compiler.{AST, LocalContext}

/**
 * Keeps a `var`'s flow narrowing honest across the elements of a block.
 *
 * A null check narrows a `var` until the path reassigns it. An assignment
 * written directly in the block clears the narrowing itself. One nested in an
 * element does not: the element may run it zero times (a branch), many times
 * (a loop), or the enclosing construct may restore the narrowing afterwards.
 * So an element that assigns a narrowed var is typed like this:
 *
 *  - `v = e` at block level: nothing to do, the assignment clears it.
 *  - an `if` whose condition leaves the var alone: the condition still sees
 *    the narrowing, each branch applies this rule to its own block, and the
 *    narrowing is gone after the `if`.
 *  - anything else (a loop, a `select`, a declaration whose initializer
 *    assigns): the narrowing is dropped before the element.
 */
private[typing] object FlowNarrowingGuard {
  def typeElement[A](element: AST.Node, context: LocalContext, assigned: AST.Node => Set[String])(typeIt: => A): A = {
    val narrowed = context.flowNarrowedNames
    if (narrowed.isEmpty) return typeIt
    val hit = assigned(element).intersect(narrowed)
    if (hit.isEmpty) return typeIt
    element match {
      case AST.Assignment(_, _: AST.Id, rhs) if assigned(rhs).intersect(hit).isEmpty =>
        typeIt
      case node: AST.IfExpression if assigned(node.condition).intersect(hit).isEmpty =>
        try typeIt
        finally hit.foreach(context.clearFlowNarrowing)
      case _ =>
        hit.foreach(context.clearFlowNarrowing)
        typeIt
    }
  }
}
