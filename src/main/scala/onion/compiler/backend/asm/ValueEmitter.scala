package onion.compiler.backend.asm

import onion.compiler.TypedAST._
import org.objectweb.asm.commons.GeneratorAdapter

/**
 * The bytecode of the terms that build or take apart a value (array access and creation,
 * list and map literals, casts, `is`, `!!`, a sequence of terms), as code generation asks
 * the emitter written in Onion for it
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionValues.on`, a late source loaded
 * by name). One instance serves one method.
 */
trait ValueEmitter {
  def emitRefArray(node: RefArray): Unit
  def emitNonNullAssert(node: NonNullAssert): Unit
  def emitSafeRefArray(node: SafeRefArray): Unit
  def emitSetArray(node: SetArray): Unit
  def emitBegin(node: Begin): Unit
  def emitAsInstanceOf(node: AsInstanceOf): Unit
  def emitInstanceOf(node: InstanceOf): Unit
  def emitListLiteral(node: ListLiteral): Unit
  def emitMapLiteral(node: MapLiteral): Unit
  def emitNewArray(node: NewArray): Unit
  def emitNewArrayWithValues(node: NewArrayWithValues): Unit
}

object ValueEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.values", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionValues").getConstructor(classOf[GeneratorAdapter], classOf[TermSink])
      catch { case _: ClassNotFoundException => null }

  /**
   * An emitter written in Onion for the method `gen` writes; null in the build step that
   * compiles it, with `-Donion.values=scala` and inside `StandIns.run`.
   */
  def create(gen: GeneratorAdapter, sink: TermSink): ValueEmitter =
    if (implementation == null || onion.compiler.StandIns.forced) null
    else implementation.newInstance(gen, sink).asInstanceOf[ValueEmitter]
}
