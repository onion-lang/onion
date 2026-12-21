package onion.compiler.backend.asm

/** The code generation parts are written in Onion (late sources) and loaded by name. */
private[asm] object BackendLoader {
  /** The internal error for a part that is not on the classpath. */
  def missing(e: ClassNotFoundException): IllegalStateException =
    new IllegalStateException(s"internal error: ${e.getMessage} is not on the classpath", e)
}
