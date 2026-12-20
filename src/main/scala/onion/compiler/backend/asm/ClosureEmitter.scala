package onion.compiler.backend.asm

import onion.compiler.TypedAST._
import org.objectweb.asm.commons.GeneratorAdapter

/** What the closure emitter written in Onion asks of the code generation of the class a closure is in. */
trait ClosureHost {
  /** The number of the next closure class of this host class. */
  def nextClosureId(): Int
  /** Adds the closure's class file to the classes of this compilation. */
  def register(className: String, bytes: Array[Byte]): Unit
  def sourceFile: String
  def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit
  /** Emits a closure body as the code of the method `gen` writes. */
  def emitBody(gen: GeneratorAdapter, body: ActionStatement, className: String, localVars: LocalVarContext): Unit
  def hasReturn(body: ActionStatement): Boolean
}

/**
 * The class of a closure and the code that creates an instance of it, as code generation
 * asks the emitter written in Onion for them
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionClosures.on`, a late source loaded
 * by name).
 */
trait ClosureEmitter {
  def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit
}

object ClosureEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.closures", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionClosures").getConstructor(classOf[ClosureHost])
      catch { case _: ClassNotFoundException => null }

  /**
   * An emitter written in Onion for the closures of one class; null in the build step that
   * compiles it, with `-Donion.closures=scala` and inside `StandIns.run`.
   */
  def create(host: ClosureHost): ClosureEmitter =
    if (implementation == null || onion.compiler.StandIns.forced) null
    else implementation.newInstance(host).asInstanceOf[ClosureEmitter]
}
