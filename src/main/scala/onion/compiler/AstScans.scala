package onion.compiler

/** One step of a walk over the untyped AST: what a scan does at a node. */
trait NodeVisitor {
  def visit(node: AST.Node): Unit
}

/**
 * The walks over the untyped AST that typing relies on, as the compiler calls the ones
 * written in Onion (`src/main/onion-late/onion/compiler/OnionAstScans.on`, a late source
 * loaded by name). [[ASTWalk]] and [[CapturedVariableScanner]] delegate here.
 */
trait AstScans {
  /** Calls `visitor` on each direct child of `node`, and nothing else. */
  def visitChildren(node: AST.Node, visitor: NodeVisitor): Unit
  /** The closures in `node`, outermost only: a closure inside a closure is not listed. */
  def closures(node: AST.Node): java.util.List[AST.ClosureExpression]
  /** The names the closures in `elements` capture, `parameterNames` excluded. */
  def captured(elements: java.util.List[AST.BlockElement], parameterNames: java.util.Set[String]): java.util.Set[String]
  /** Whether `node` holds a `return`, a nested closure's aside. */
  def containsReturn(node: AST.Node): Boolean
}

object AstScans {
  /** The scans written in Onion. */
  val inOnion: AstScans =
    try Class.forName("onion.compiler.OnionAstScans").getConstructor().newInstance().asInstanceOf[AstScans]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the compiler's Onion classes are missing (OnionAstScans)", e) }
}
