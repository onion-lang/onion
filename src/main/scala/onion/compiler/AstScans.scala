package onion.compiler

/** One step of a walk over the untyped AST: what a scan does at a node. */
trait NodeVisitor {
  def visit(node: AST.Node): Unit
}

/**
 * The walks over the untyped AST that typing relies on, as the compiler calls the ones
 * written in Onion (`src/main/onion-late/onion/compiler/OnionAstScans.on`, a late source
 * loaded by name). [[ASTWalk]] and [[CapturedVariableScanner]] delegate here and keep
 * their Scala bodies as the stand-in for a compiler built without it.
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
  private val chosen: AstScans =
    if (System.getProperty("onion.scans", "onion") == "scala") null
    else available

  /**
   * The scans written in Onion; null in the build step that compiles them, with
   * `-Donion.scans=scala` and inside [[StandIns.run]].
   */
  def inOnion: AstScans = if (chosen == null || StandIns.forced) null else chosen

  /** The scans written in Onion, whatever `-Donion.scans` says; null only in the build step that compiles them. */
  lazy val available: AstScans =
    try Class.forName("onion.compiler.OnionAstScans").getConstructor().newInstance().asInstanceOf[AstScans]
    catch { case _: ClassNotFoundException => null }
}
