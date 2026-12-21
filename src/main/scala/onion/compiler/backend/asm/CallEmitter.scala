package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.TypedAST._
import org.objectweb.asm.{Type => AsmType}
import org.objectweb.asm.commons.GeneratorAdapter

/** What the call emitter written in Onion asks of the code generation of the class a method is in. */
trait CallHost {
  /** Boxes, unboxes or casts the value on the stack, of type `actual`, to `expected`. */
  def adapt(actual: TypedAST.Type, expected: AsmType): Unit
  /** The accessor a closure calls for a protected method of the host's superclass; null for a direct call. */
  def methodAccessor(method: TypedAST.Method, targetType: TypedAST.Type): String
  /** The same for a field read or write; `targetType` is null for a static field. */
  def fieldAccessor(field: FieldRef, owner: String, write: Boolean, targetType: TypedAST.Type): String
  def fieldAccessorDescriptor(field: FieldRef, write: Boolean): String
  /** The class whose methods and closures are being generated. */
  def hostName: String
  /** The method `super.f()` runs when the superclass fills `f`'s slot with a bridge; null for the slot itself. */
  def superTarget(superClass: ClassType, method: TypedAST.Method): TypedAST.Method
}

/**
 * The bytecode of calls, `new` and field access, as code generation asks the emitter
 * written in Onion for it (`src/main/onion-late/onion/compiler/backend/asm/OnionCalls.on`,
 * a late source loaded by name). One instance serves one method.
 */
trait CallEmitter {
  def emitCall(node: Call): Unit
  def emitCallStatic(node: CallStatic): Unit
  def emitCallSuper(node: CallSuper): Unit
  def emitSafeCall(node: SafeCall): Unit
  def emitSafeStaticExtensionCall(node: SafeStaticExtensionCall): Unit
  def emitSafeFieldAccess(node: SafeFieldAccess): Unit
  def emitRefField(node: RefField): Unit
  def emitSetField(node: SetField): Unit
  def emitNewObject(node: NewObject): Unit
  def emitRefStaticField(node: RefStaticField): Unit
  def emitSetStaticField(node: SetStaticField): Unit
}

object CallEmitter {
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    try Class.forName("onion.compiler.backend.asm.OnionCalls").getConstructor(classOf[GeneratorAdapter], classOf[TermSink], classOf[CallHost])
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /**
   * An emitter written in Onion for the method `gen` writes.
   */
  def create(gen: GeneratorAdapter, sink: TermSink, host: CallHost): CallEmitter =
    implementation.newInstance(gen, sink, host).asInstanceOf[CallEmitter]
}
