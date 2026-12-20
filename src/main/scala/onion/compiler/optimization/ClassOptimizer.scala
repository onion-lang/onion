package onion.compiler.optimization

import onion.compiler.TypedAST

/**
 * An optimization over the typed classes, as the compiler calls one written in Onion (a
 * late source, loaded by name). It rewrites method bodies in place.
 */
trait ClassOptimizer {
  def optimize(classes: java.util.List[TypedAST.ClassDefinition]): Unit
}
