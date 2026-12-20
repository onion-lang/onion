package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.TypedAST._
import org.objectweb.asm.commons.GeneratorAdapter

/** What the emitters of locals written in Onion ask of code generation: the code of a value, in the method `gen` writes. */
trait LocalHost {
  def emitValue(gen: GeneratorAdapter, value: Term, className: String, localVars: LocalVarContext): Unit
}

/**
 * The bytecode that reads and writes a local variable (a parameter, a slot, a box shared
 * with a closure, a field of the closure), as code generation asks the emitter written in
 * Onion for it (`src/main/onion-late/onion/compiler/backend/asm/OnionLocals.on`, a late
 * source loaded by name).
 */
trait LocalEmitter {
  def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit
  def emitSetLocal(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext): Unit
}

object LocalEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.locals", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionLocals").getConstructor(classOf[LocalHost])
      catch { case _: ClassNotFoundException => null }

  /** An emitter written in Onion; null in the build step that compiles it and with `-Donion.locals=scala`. */
  def create(host: LocalHost): LocalEmitter =
    if (implementation == null) null else implementation.newInstance(host).asInstanceOf[LocalEmitter]
}

/**
 * The bodies of the methods the compiler writes for a record (`equals`, `hashCode`,
 * `toString`, `copy`) and for an enum (`values`, `valueOf`), as code generation asks the
 * emitter written in Onion for them
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionRecordMethods.on`).
 * `names` and `types` are a record's components, in order.
 */
trait RecordMethodEmitter {
  def emitEquals(gen: GeneratorAdapter, className: String, names: Array[String], types: Array[TypedAST.Type]): Unit
  def emitHashCode(gen: GeneratorAdapter, className: String, names: Array[String], types: Array[TypedAST.Type]): Unit
  def emitToString(gen: GeneratorAdapter, className: String, printedName: String, names: Array[String], types: Array[TypedAST.Type]): Unit
  def emitCopy(gen: GeneratorAdapter, className: String, types: Array[TypedAST.Type]): Unit
  def emitEnumValues(gen: GeneratorAdapter, className: String, constants: Array[String]): Unit
  def emitEnumValueOf(gen: GeneratorAdapter, className: String): Unit
}

object RecordMethodEmitter {
  private val implementation: RecordMethodEmitter =
    if (System.getProperty("onion.recordmethods", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionRecordMethods").getConstructor().newInstance().asInstanceOf[RecordMethodEmitter]
      catch { case _: ClassNotFoundException => null }

  /** The emitter written in Onion; null in the build step that compiles it, with `-Donion.recordmethods=scala` and inside `StandIns.run`. */
  def inOnion: RecordMethodEmitter = if (onion.compiler.StandIns.forced) null else implementation
}
