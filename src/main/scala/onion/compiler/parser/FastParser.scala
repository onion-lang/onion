package onion.compiler.parser

import onion.compiler.AST

/**
 * What the compiler asks of the handwritten parser. The parser itself is written in Onion
 * and compiled after the Scala sources, so they reach it through this interface
 * ([[OnionParser.create]]).
 */
trait FastParser {
  /** The whole file. Throws [[OnionParser.Fail]] on a syntax error, unless error recovery is on. */
  def unit(): AST.CompilationUnit

  /** Collect up to `maxErrors` syntax errors instead of failing on the first; `unit()` then never throws. */
  def enableErrorRecovery(maxErrors: Int): Unit

  def hasErrors(): Boolean

  def getCollectedErrors(): List[OnionParser.CollectedError]
}
