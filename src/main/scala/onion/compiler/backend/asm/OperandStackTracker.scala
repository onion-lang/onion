package onion.compiler.backend.asm

import org.objectweb.asm.{Handle, Label, MethodVisitor, Opcodes}
import org.objectweb.asm.commons.AnalyzerAdapter

import java.util.{ArrayList as JArrayList, List as JList}
import scala.collection.mutable
import scala.util.control.NonFatal

/** What code generation asks of the tracker that follows a method's operand stack. */
trait StackTracking {
  /** The stack's size in entries (a long or double takes two), or -1 when unknown. */
  def depth: Int
  /**
   * The pops (`Opcodes.POP` or `Opcodes.POP2`) that bring the stack down to `target`
   * entries, top first; null when the stack is unknown or already at or below it.
   */
  def popsDownTo(target: Int): Array[Int]
  /** Stop following the method: every later question gets "unknown". */
  def markBroken(): Unit
}

/**
 * Puts a tracker between a method's code and the class writer: the visitor it returns
 * forwards every instruction to `primary` and is a [[StackTracking]] for that method. The
 * one written in Onion is `src/main/onion-late/onion/compiler/backend/asm/OnionStackTracking.on`,
 * a late source loaded by name.
 */
trait StackTrackers {
  def track(primary: MethodVisitor, access: Int, name: String, descriptor: String): MethodVisitor
}

object StackTrackers {
  private lazy val chosen: StackTrackers =
    try Class.forName("onion.compiler.backend.asm.OnionStackTrackers").getConstructor().newInstance().asInstanceOf[StackTrackers]
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /** The trackers written in Onion. */
  def inOnion: StackTrackers = chosen

  /** A visitor writing to `primary` that follows the operand stack. */
  def track(primary: MethodVisitor, access: Int, name: String, descriptor: String): MethodVisitor & StackTracking =
    chosen.track(primary, access, name, descriptor).asInstanceOf[MethodVisitor & StackTracking]
}
