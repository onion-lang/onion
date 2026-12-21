package onion.compiler.backend.asm

import org.objectweb.asm.{Type as AsmType}
import org.objectweb.asm.commons.GeneratorAdapter

import scala.collection.mutable

/** One LocalVariableTable row: the JVM slot, the author's name for it, and its type. */
final case class DebugLocal(slot: Int, name: String, descriptor: String)

/**
 * The JVM slots of one method's locals: which typed-AST index lives in which slot, which
 * are parameters, which live in a box shared with a closure, and the debug table's rows.
 * The one written in Onion is `src/main/onion-late/onion/compiler/backend/asm/OnionLocalSlots.on`,
 * a late source loaded by name; [[LocalSlots]] makes them.
 */
trait LocalVarContext {
  /** Must be called before slots are allocated, or those allocations go unnamed. */
  def withNames(frame: onion.compiler.LocalFrame): LocalVarContext
  /** Register JVM parameter slots. Slot 0 is `this` for instance methods. */
  def withParameters(isStatic: Boolean, argTypes: Array[AsmType]): LocalVarContext
  /** Records slot 0 of an instance method, which no frame knows about. */
  def withThis(ownerDescriptor: String): LocalVarContext
  /** Mark variables as boxed based on LocalFrame information. */
  def withBoxedVariables(frame: onion.compiler.LocalFrame): LocalVarContext
  /** The LocalVariableTable rows so far, in the order the slots were given out. */
  def debugLocalArray: Array[DebugLocal]
  /** The slot of a typed-AST index, or -1 when it has none yet. */
  def slotIndex(typedIndex: Int): Int
  def getOrAllocateSlot(typedIndex: Int, tp: AsmType): Int
  def allocateSlot(typedIndex: Int, tp: AsmType): Int
  def isParameter(typedIndex: Int): Boolean
  def isBoxed(typedIndex: Int): Boolean
  def markAsBoxed(typedIndex: Int): Unit
}

object LocalVarContext {
  extension (locals: LocalVarContext)
    def declaredLocals: Seq[DebugLocal] = locals.debugLocalArray.toSeq
    def slotOf(typedIndex: Int): Option[Int] = {
      val slot = locals.slotIndex(typedIndex)
      if (slot < 0) None else Some(slot)
    }
}

/** The locals of a closure's method, which also reads what the closure captured from its own fields. */
trait ClosureLocalVarContext extends LocalVarContext {
  def closureClassName: String
  /** The captured binding at this frame and index, or null. */
  def capturedAt(frameIndex: Int, typedIndex: Int): onion.compiler.ClosureLocalBinding
  def capturedFieldName(frameIndex: Int, typedIndex: Int): String
  def capturedFieldName(binding: onion.compiler.ClosureLocalBinding): String
}

object ClosureLocalVarContext {
  extension (closure: ClosureLocalVarContext)
    def capturedBinding(frameIndex: Int, typedIndex: Int): Option[onion.compiler.ClosureLocalBinding] =
      Option(closure.capturedAt(frameIndex, typedIndex))
    def capturedBinding(typedIndex: Int): Option[onion.compiler.ClosureLocalBinding] = Option(closure.capturedAt(0, typedIndex))
    def isCapturedVariable(frameIndex: Int, typedIndex: Int): Boolean = closure.capturedAt(frameIndex, typedIndex) != null
    def isCapturedVariable(typedIndex: Int): Boolean = closure.capturedAt(0, typedIndex) != null
}

/** Makes the slot tables of methods. */
trait LocalSlotFactory {
  def fresh(gen: GeneratorAdapter): LocalVarContext
  def closure(gen: GeneratorAdapter, closureClassName: String, captured: Array[onion.compiler.ClosureLocalBinding]): ClosureLocalVarContext
}

object LocalSlots {
  private lazy val chosen: LocalSlotFactory =
    try Class.forName("onion.compiler.backend.asm.OnionLocalSlots").getConstructor().newInstance().asInstanceOf[LocalSlotFactory]
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /** The factory written in Onion. */
  def inOnion: LocalSlotFactory = chosen

  /** The slots of a method with nothing allocated yet. */
  def fresh(gen: GeneratorAdapter): LocalVarContext = chosen.fresh(gen)

  /** The slots of a closure's method that captured `captured`. */
  def closure(gen: GeneratorAdapter, closureClassName: String, captured: Seq[onion.compiler.ClosureLocalBinding]): ClosureLocalVarContext =
    chosen.closure(gen, closureClassName, captured.toArray)
}
