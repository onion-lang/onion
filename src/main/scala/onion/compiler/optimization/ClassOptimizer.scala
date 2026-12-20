package onion.compiler.optimization

import onion.compiler.{CompileWarning, TypedAST}

/**
 * An optimization over the typed classes, as the compiler calls one written in Onion (a
 * late source, loaded by name). It rewrites method bodies in place.
 */
trait ClassOptimizer {
  def optimize(classes: java.util.List[TypedAST.ClassDefinition]): Unit
}

/** A [[ClassOptimizer]] that can decline: the warnings of its most recent `optimize`. */
trait ReportingClassOptimizer extends ClassOptimizer {
  def warnings(): java.util.List[CompileWarning]
}

