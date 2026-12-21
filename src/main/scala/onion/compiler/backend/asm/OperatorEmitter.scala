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
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    try Class.forName("onion.compiler.backend.asm.OnionOperators").getConstructor(classOf[GeneratorAdapter], classOf[TermSink])
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /**
   * An emitter written in Onion for the method `gen` writes.
   */
  def create(gen: GeneratorAdapter, sink: TermSink): OperatorEmitter =
    implementation.newInstance(gen, sink).asInstanceOf[OperatorEmitter]
}
