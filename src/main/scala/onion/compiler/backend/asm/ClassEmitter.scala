package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.TypedAST._
import org.objectweb.asm.ClassWriter

/** A synthetic method of a class through which its closures reach a protected member of its superclass. */
final class MemberAccessor(val name: String, val method: TypedAST.Method, val field: FieldRef, val owner: String, val write: Boolean)

/** What the class emitter written in Onion asks of the code generation of one compilation. */
trait ClassHost extends MemberHost {
  /** The nested types the body of the type with this JVM name declares. */
  def declaredIn(hostName: String): java.util.List[ClassDefinition]
  /** The nested type of this compilation with this JVM name; null when there is none. */
  def nestedType(name: String): ClassDefinition
  def emitBridges(cw: ClassWriter, classDef: ClassDefinition): Unit
  /** The accessors the closures of the class being generated asked for so far: fields first, then methods. */
  def accessors: java.util.List[MemberAccessor]
  def fieldAccessorDescriptor(field: FieldRef, write: Boolean): String
  /** The JVM names of the closure classes generated for the class so far. */
  def closureNames: java.util.List[String]
}

/**
 * A class file, as code generation asks the emitter written in Onion for it
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionClasses.on`, a late source loaded
 * by name).
 */
trait ClassEmitter {
  def emitClass(classDef: ClassDefinition): Array[Byte]
}

object ClassEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.classes", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionClasses").getConstructor(classOf[ClassHost])
      catch { case _: ClassNotFoundException => null }

  /** An emitter written in Onion; null in the build step that compiles it and with `-Donion.classes=scala`. */
  def create(host: ClassHost): ClassEmitter =
    if (implementation == null) null else implementation.newInstance(host).asInstanceOf[ClassEmitter]
}
