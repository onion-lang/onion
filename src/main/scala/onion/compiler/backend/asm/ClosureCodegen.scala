package onion.compiler.backend.asm

import onion.compiler.*
import onion.compiler.TypedAST.*
import org.objectweb.asm.commons.GeneratorAdapter

final class ClosureCodegen(
  asmCodeGen: onion.compiler.backend.asm.AsmCodeGeneration,
  outputDirectory: String,
  nextClosureId: () => Int,
  registerCompiledClass: CompiledClass => Unit,
  sourceFile: String
) {
  // The emitter written in Onion: one for the closures of this class.
  private val inOnion: ClosureEmitter = ClosureEmitter.create(new ClosureHost {
    def nextClosureId(): Int = ClosureCodegen.this.nextClosureId()
    def register(className: String, bytes: Array[Byte]): Unit =
      registerCompiledClass(CompiledClass(className, outputDirectory, bytes))
    def sourceFile: String = ClosureCodegen.this.sourceFile
    def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit =
      asmCodeGen.emitRefLocal(gen, ref, localVars)
    def emitBody(gen: GeneratorAdapter, body: ActionStatement, className: String, localVars: LocalVarContext): Unit =
      asmCodeGen.emitStatementWithContext(gen, body, className, localVars)
    def hasReturn(body: ActionStatement): Boolean = asmCodeGen.hasReturn(Array(body))
  })

  def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit =
    inOnion.emitNewClosure(gen, closure, className, localVars)
}
