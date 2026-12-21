package onion.compiler

/**
 * Structural traversal of the untyped AST: `visitChildren(n)(visit)` calls `visit` on each
 * direct child of `n`, and nothing else. A scan decides at each node whether to recurse
 * (usually by calling `visitChildren(n)(visit)` again from its own `visit`), so that stopping
 * at closures, declarations or any other node kind is the scan's decision, not the walk's.
 *
 * Shared by [[CapturedVariableScanner]] and `typing.ReturnNodeDetector`, which each used to
 * carry an identical copy of this match.
 *
 * The walk itself is written in Onion ([[AstScans]]).
 */
object ASTWalk {
  def visitChildren(n: AST.Node)(visit: AST.Node => Unit): Unit =
    AstScans.inOnion.visitChildren(n, visit(_))
}
