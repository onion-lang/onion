package onion.compiler.backend.asm

import onion.compiler.TypedAST
import onion.compiler.toolbox.Boxing
import org.objectweb.asm.{ClassWriter, Type => AsmType}
import org.objectweb.asm.commons.GeneratorAdapter

import scala.jdk.CollectionConverters._

/**
 * The bridge methods of a class, as code generation asks the emitter written in Onion
 * for them (`src/main/onion-late/onion/compiler/backend/asm/OnionBridgeMethods.on`, a
 * late source loaded by name). One instance serves one code generation: it remembers
 * what each superclass inherits.
 */
trait BridgeEmitter {
  def emitBridges(cw: ClassWriter, classDef: TypedAST.ClassDefinition): Unit
}

object BridgeEmitter {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.bridges", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionBridgeMethods").getConstructor()
      catch { case _: ClassNotFoundException => null }

  /**
   * A fresh emitter written in Onion; null in the build step that compiles it, with
   * `-Donion.bridges=scala` and inside `StandIns.run`.
   */
  def create(): BridgeEmitter =
    if (implementation == null || onion.compiler.StandIns.forced) null
    else implementation.newInstance().asInstanceOf[BridgeEmitter]
}

/** What the code generation written in Onion asks of the Scala side. */
object CodegenGlue {
  def asmType(tp: TypedAST.Type): AsmType = AsmCodeGeneration.asmType(tp)
  def objectType(name: String): AsmType = AsmUtil.objectType(name)
  def newGenerator(cw: ClassWriter, access: Int, name: String, returnType: AsmType, argTypes: Array[AsmType]): GeneratorAdapter =
    MethodEmitter.newGenerator(cw, access, name, returnType, argTypes)
  def isSuperType(left: TypedAST.Type, right: TypedAST.Type): Boolean = TypedAST.TypeRules.isSuperType(left, right)
  def applied(raw: TypedAST.ClassType, arguments: java.util.List[TypedAST.Type]): TypedAST.Type =
    TypedAST.AppliedClassType(raw, arguments.asScala.toList)
  def nullable(tp: TypedAST.Type): TypedAST.Type = TypedAST.NullableType.of(tp)
  /** `java.lang.Integer` for `Int`; null for `void`. */
  def boxedClassName(primitive: TypedAST.BasicType): String = Boxing.boxedClassName(primitive).orNull
}
