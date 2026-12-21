package onion.compiler


/**
 * Scans untyped AST for simple names that are targets of assignments,
 * compound assignments or ++/--.
 *
 * Used to decide whether method parameters can participate in smart casts:
 * a parameter that is never assigned behaves like a val, so `if p != null`
 * and `if p is T` can safely narrow it.
 *
 * The compiler calls the version written in Onion (`OnionAssignedNames.on`, see
 * [[AssignedNames]]); the bodies here are its stand-in.
 */
object AssignedVariableScanner {

  private val comparisonSymbols = Set("==", "!=", "<=", ">=", "===", "!==")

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
  def scan(node: AST.Node, memo: java.util.IdentityHashMap[AST.Node, Set[String]]): Set[String] = {
    val inOnion = AssignedNames.inOnion
    if (inOnion != null) inOnion.scan(node, memo) else standInScan(node, memo)
  }

  private def standInScan(node: AST.Node, memo: java.util.IdentityHashMap[AST.Node, Set[String]]): Set[String] = {
    def union(a: Set[String], b: Set[String]): Set[String] =
      if (b.isEmpty) a else if (a.isEmpty) b else a ++ b

    def target(e: AST.Expression, acc: Set[String]): Set[String] = e match {
      case id: AST.Id => acc + id.name
      case _ => acc // field/index assignment doesn't rebind the local name
    }

    // Only the nodes typing asks about are memoized -- method bodies and the control-flow
    // expressions whose branches it inspects. Recording every node made the memo writes
    // the walk's dominant cost; a miss on any other node is just a (small) re-walk.
    def memoizable(n: AST.Node): Boolean = n match {
      case _: AST.BlockExpression | _: AST.IfExpression | _: AST.WhileExpression | _: AST.DoWhileExpression |
           _: AST.ForExpression | _: AST.ForeachExpression | _: AST.SelectExpression | _: AST.TryExpression => true
      case _ => false
    }

    def visitNode(n: AST.Node): Set[String] = {
      n match {
        case b: AST.BlockExpression if b.assignedNames != null => return b.assignedNames // the parser's answer
        case _ =>
      }
      val remember = memoizable(n)
      if (remember) {
        val cached = memo.get(n)
        if (cached != null) return cached
      }
      var acc: Set[String] = n match {
        case b: AST.BinaryExpression if b.symbol.endsWith("=") && !comparisonSymbols.contains(b.symbol) =>
          target(b.lhs, Set.empty)
        case u: AST.UnaryExpression if u.symbol == "++" || u.symbol == "--" =>
          target(u.term, Set.empty)
        case _ => Set.empty
      }
      n match {
        case p: Product =>
          // productElement by index: the iterator form allocated per node and this is the
          // innermost loop of the walk.
          val arity = p.productArity
          var i = 0
          while (i < arity) {
            acc = union(acc, visitAny(p.productElement(i)))
            i += 1
          }
        case null =>
      }
      if (remember) memo.put(n, acc)
      acc
    }

    def visitAny(any: Any): Set[String] = any match {
      case _: String | _: java.lang.Number | _: java.lang.Boolean | _: Location | null => Set.empty
      case n: AST.Node => visitNode(n)
      case s: Iterable[_] =>
        var acc: Set[String] = Set.empty
        s.foreach(e => acc = union(acc, visitAny(e)))
        acc
      case a: Array[_] =>
        var acc: Set[String] = Set.empty
        a.foreach(e => acc = union(acc, visitAny(e)))
        acc
      case p: Product => // tuples in case classes
        var acc: Set[String] = Set.empty
        val it = p.productIterator
        while (it.hasNext) acc = union(acc, visitAny(it.next()))
        acc
      case _ => Set.empty
    }

    visitNode(node)
  }

  /**
   * Names assigned inside any lambda (or nested declaration) found under `nodes`. A lambda can
   * be stored and invoked at any later point, so such an assignment is not tied to its position
   * in the straight-line code around it.
   */
  def assignedInLambdas(nodes: Iterable[AST.Node]): Set[String] = {
    val inOnion = AssignedNames.inOnion
    if (inOnion != null) inOnion.assignedInLambdas(nodes.iterator.map(n => n: AnyRef).toArray)
    else standInAssignedInLambdas(nodes)
  }

  private def standInAssignedInLambdas(nodes: Iterable[AST.Node]): Set[String] = {
    var acc: Set[String] = Set.empty
    def walk(any: Any): Unit = any match {
      case c: AST.ClosureExpression => acc = acc ++ scan(c.body)
      case d: AST.TypeDeclaration => acc = acc ++ scan(d)
      case f: AST.FunctionDeclaration => acc = acc ++ scan(f)
      case _: String | _: java.lang.Number | _: java.lang.Boolean | _: Location | null =>
      case it: Iterable[_] => it.foreach(walk)
      case a: Array[_] => a.foreach(walk)
      case p: Product =>
        val n = p.productArity
        var i = 0
        while (i < n) { walk(p.productElement(i)); i += 1 }
      case _ =>
    }
    nodes.foreach(walk)
    acc
  }
}
