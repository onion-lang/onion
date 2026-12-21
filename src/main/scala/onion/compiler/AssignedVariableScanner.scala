package onion.compiler


/**
 * Scans untyped AST for simple names that are targets of assignments,
 * compound assignments or ++/--.
 *
 * Used to decide whether method parameters can participate in smart casts:
 * a parameter that is never assigned behaves like a val, so `if p != null`
 * and `if p is T` can safely narrow it.
 *
 * Written in Onion: `OnionAssignedNames.on`, see [[AssignedNames]].
 */
object AssignedVariableScanner {

  def scan(node: AST.Node): Set[String] =
    scan(node, new java.util.IdentityHashMap[AST.Node, Set[String]]())

  /**
   * The same answer, computed bottom-up with every visited node recorded in `memo`.
   *
   * Body typing asks this question for a method body and then again for each `if`,
   * `while` and `select` branch inside it, so a plain top-down scan re-walked the same
   * subtrees at every nesting level. Recording the answer for every node makes the
   * nested questions lookups, and the memo lives on the typing context, so the whole
   * unit is walked once. Subtrees without an assignment share the empty set.
   */
  def scan(node: AST.Node, memo: java.util.IdentityHashMap[AST.Node, Set[String]]): Set[String] =
    AssignedNames.inOnion.scan(node, memo)

  /**
   * Names assigned inside any lambda (or nested declaration) found under `nodes`. A lambda can
   * be stored and invoked at any later point, so such an assignment is not tied to its position
   * in the straight-line code around it.
   */
  def assignedInLambdas(nodes: Iterable[AST.Node]): Set[String] =
    AssignedNames.inOnion.assignedInLambdas(nodes.iterator.map(n => n: AnyRef).toArray)
}
