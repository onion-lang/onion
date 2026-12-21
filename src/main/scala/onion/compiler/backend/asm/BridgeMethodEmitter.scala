package onion.compiler.backend.asm

import onion.compiler.TypedAST.*
import org.objectweb.asm.ClassWriter

/** The bridge methods of a class, written by the emitter written in Onion ([[BridgeEmitter]]). */
final class BridgeMethodEmitter(private val codegen: AsmCodeGeneration) {
  // The emitter written in Onion: one for this code generation.
  private val inOnion: BridgeEmitter = BridgeEmitter.create()

  def emitBridges(cw: ClassWriter, classDef: ClassDefinition): Unit = inOnion.emitBridges(cw, classDef)
}
