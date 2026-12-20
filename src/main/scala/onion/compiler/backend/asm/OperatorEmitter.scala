package onion.compiler.backend.asm

import onion.compiler.TypedAST.{BinaryTerm, Term, UnaryTerm}
import org.objectweb.asm.commons.GeneratorAdapter

/** Where an emitter written in Onion hands a sub-term back to the code generation that owns the method. */
trait TermSink {
  def visit(term: Term): Unit
}

/**
 * The bytecode of the unary and binary operators, as code generation asks the emitter
 * written in Onion for it (`src/main/onion-late/onion/compiler/backend/asm/OnionOperators.on`,
 * a late source loaded by name). One instance serves one method.
 */
trait OperatorEmitter {
  def emitBinaryTerm(node: BinaryTerm): Unit
  def emitUnaryTerm(node: UnaryTerm): Unit
}

object OperatorEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.operators", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionOperators").getConstructor(classOf[GeneratorAdapter], classOf[TermSink])
      catch { case _: ClassNotFoundException => null }

  /**
   * An emitter written in Onion for the method `gen` writes; null in the build step that
   * compiles it, with `-Donion.operators=scala` and inside `StandIns.run`.
   */
  def create(gen: GeneratorAdapter, sink: TermSink): OperatorEmitter =
    if (implementation == null || onion.compiler.StandIns.forced) null
    else implementation.newInstance(gen, sink).asInstanceOf[OperatorEmitter]
}
