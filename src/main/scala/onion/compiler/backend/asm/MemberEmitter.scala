package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.TypedAST._
import org.objectweb.asm.{ClassWriter, Type => AsmType}
import org.objectweb.asm.commons.GeneratorAdapter

/** What the emitter of a class's members written in Onion asks of the code generation of that class. */
trait MemberHost extends LocalHost {
  /** The code of these statements, in the method `gen` writes. */
  def emitStatements(gen: GeneratorAdapter, statements: Array[ActionStatement], className: String, localVars: LocalVarContext): Unit
  /** Boxes, unboxes or casts the value on the stack, of type `actual`, to `expected`. */
  def adapt(gen: GeneratorAdapter, actual: TypedAST.Type, expected: AsmType): Unit
  /** The JVM access flags of an Onion modifier. */
  def access(modifier: Int): Int
  /** Whether these statements end in a `return` on every path. */
  def hasReturn(statements: Array[ActionStatement]): Boolean
  def verbose: Boolean
  /** Whether to write the LocalVariableTable (not with `-g:none`). */
  def debugInfo: Boolean
}

/**
 * The constructors, methods and static initializer of a class, as code generation asks
 * the emitter written in Onion for them
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionMembers.on`, a late source loaded
 * by name). `className` is the JVM internal name of the class being written.
 */
trait MemberEmitter {
  def emitConstructor(cw: ClassWriter, ctor: ConstructorDefinition, className: String): Unit
  def emitStaticInitializer(cw: ClassWriter, className: String, statements: Array[ActionStatement]): Unit
  /** A method without code: abstract, or an interface method with no body. */
  def emitAbstractMethod(cw: ClassWriter, node: MethodDefinition): Unit
  def emitMethod(cw: ClassWriter, node: MethodDefinition, className: String): Unit
}

object MemberEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.members", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionMembers").getConstructor(classOf[MemberHost])
      catch { case _: ClassNotFoundException => null }

  /** An emitter written in Onion; null in the build step that compiles it and with `-Donion.members=scala`. */
  def create(host: MemberHost): MemberEmitter =
    if (implementation == null) null else implementation.newInstance(host).asInstanceOf[MemberEmitter]
}
