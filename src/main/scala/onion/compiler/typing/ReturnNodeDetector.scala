package onion.compiler.typing

import onion.compiler.AST

/**
 * Detects return statements in AST nodes.
 *
 * This is used to determine if a closure body contains explicit return
 * statements, which affects return type inference.
 *
 * Note: Nested closures are NOT inspected - returns in inner closures
 * don't affect the outer closure's return type.
 */
private[compiler] object ReturnNodeDetector {

  /**
   * Check if an AST node contains any return statements.
   * Does not descend into nested closures.
   */
  def containsReturn(node: AST.Node): Boolean = onion.compiler.AstScans.inOnion.containsReturn(node)
}
