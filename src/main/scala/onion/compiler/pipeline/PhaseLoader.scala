package onion.compiler.pipeline

import onion.compiler.CompilerConfig

/** Makes a phase written in Onion (a late source, which Scala cannot name) from its class name. */
object PhaseLoader {
  def load[I, O](className: String, config: CompilerConfig): CompilerPhase[I, O] =
    try Class.forName(className).getConstructor(classOf[CompilerConfig]).newInstance(config).asInstanceOf[CompilerPhase[I, O]]
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException(s"internal error: $className, a compiler phase written in Onion, is missing from this build", e)
    }
}
