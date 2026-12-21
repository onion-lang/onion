package onion.compiler.typing

import onion.compiler.AST
import onion.compiler.TypedAST.Term

trait MethodTargetOps {
  /** The receiver to look a method up on: `[term, targetType]`, or null when an error was reported. */
  def normalizeMethodCallTarget(node: AST.MethodCall, target: Term): Array[AnyRef]
  def normalizeSafeMethodCallTarget(node: AST.SafeMethodCall, target: Term): Array[AnyRef]
}
