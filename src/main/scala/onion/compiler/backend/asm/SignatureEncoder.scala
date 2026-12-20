package onion.compiler.backend.asm

import onion.compiler.TypedAST.{ClassType, Type, TypeParameter}

/**
 * The JVM generic signatures of a class, a method and a field, as code generation asks
 * the encoder written in Onion for them
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionGenericSignatures.on`, a late
 * source loaded by name). Each answer is null when there is nothing generic to record.
 */
trait SignatureEncoder {
  def typeSignature(tp: Type): String
  def classSignature(typeParameters: Array[TypeParameter], superClass: ClassType, interfaces: java.util.List[ClassType]): String
  def methodSignature(typeParameters: Array[TypeParameter], argumentTypes: Array[Type], returnType: Type): String
  def fieldSignature(fieldType: Type): String
  /** The `OnionSignature` text of a method or constructor, or null when its descriptor and `Signature` say it all. */
  def onionMethodText(arguments: Array[Type], returnType: Type): String
  /** The `OnionSignature` text of a field, or null. */
  def onionFieldText(fieldType: Type): String
}

object SignatureEncoder {
  private val chosen: SignatureEncoder =
    if (System.getProperty("onion.signatures", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionGenericSignatures").getConstructor().newInstance().asInstanceOf[SignatureEncoder]
      catch { case _: ClassNotFoundException => null }

  /**
   * The encoder written in Onion; null in the build step that compiles it, with
   * `-Donion.signatures=scala` and inside `StandIns.run`.
   */
  def inOnion: SignatureEncoder = if (chosen == null || onion.compiler.StandIns.forced) null else chosen

  /** A primitive's descriptor (`I`, `J`, ...), or the boxed class's for a nullable primitive. */
  def descriptor(tp: Type): String = AsmCodeGeneration.asmType(tp).getDescriptor
}
