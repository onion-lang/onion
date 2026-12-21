package onion.compiler.pipeline

import onion.compiler.*
import onion.compiler.parser.ParsingPhase
import onion.compiler.rewrite.RewritingPhase
import onion.compiler.source.SourceHandle
import onion.compiler.typing.{TypingPhase, TypingPhaseResult}

final case class CompilationPhases(
  parsing: CompilerPhase[Seq[SourceHandle], Seq[AST.CompilationUnit]],
  rewriting: CompilerPhase[Seq[AST.CompilationUnit], Seq[AST.CompilationUnit]],
  typing: CompilerPhase[Seq[AST.CompilationUnit], TypingPhaseResult],
  tailCallOptimization: CompilerPhase[Seq[TypedAST.ClassDefinition], Seq[TypedAST.ClassDefinition]],
  mutualRecursionOptimization: CompilerPhase[Seq[TypedAST.ClassDefinition], Seq[TypedAST.ClassDefinition]],
  bytecodeGeneration: CompilerPhase[Seq[TypedAST.ClassDefinition], Seq[CompiledClass]],
  lawCheck: CompilerPhase[Seq[CompiledClass], Seq[CompiledClass]]
)

object PipelineRunner {
  def defaultPhases(config: CompilerConfig): CompilationPhases =
    CompilationPhases(
      parsing = new ParsingPhase(config),
      rewriting = new RewritingPhase(config),
      typing = new TypingPhase(config),
      tailCallOptimization = new optimization.TailCallOptimization(config) with CompilerPhase[Seq[TypedAST.ClassDefinition], Seq[TypedAST.ClassDefinition]] {
        override def name: String = "TailCallOptimization"
        override def run(input: Seq[TypedAST.ClassDefinition], ctx: PhaseContext): Seq[TypedAST.ClassDefinition] = process(input)
      },
      mutualRecursionOptimization = new optimization.MutualRecursionOptimization(config) with CompilerPhase[Seq[TypedAST.ClassDefinition], Seq[TypedAST.ClassDefinition]] {
        override def name: String = "MutualRecursionOptimization"
        override def run(input: Seq[TypedAST.ClassDefinition], ctx: PhaseContext): Seq[TypedAST.ClassDefinition] = {
          val result = process(input)
          // Honour --warn off and --Wno like every other warning (#2654).
          if (config.warningLevel != WarningLevel.Off)
            ctx.addWarnings(collectedWarnings.filterNot(w => config.suppressedWarnings.contains(w.category)))
          result
        }
      },
      // Both written in Onion (src/main/onion-late), so loaded by name.
      bytecodeGeneration = PhaseLoader.load("onion.compiler.backend.OnionBytecodeGenerationPhase", config),
      lawCheck = PhaseLoader.load("onion.compiler.verification.OnionContractChecksPhase", config)
    )
}

/**
 * The phases run in order. `OnionPipelineRunner.on` implements it (docs/design/self-hosting-pipeline.md);
 * [[PipelineRunner]] calls it.
 */
trait PhaseSequence {
  def run(phases: CompilationPhases, request: CompilationRequest): CompilationResult
}

object PhaseSequence {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.pipeline.OnionPipelineRunner")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the phase runner (OnionPipelineRunner) is missing from this build", e)
    }
  def create(): PhaseSequence = implementation.getConstructor().newInstance().asInstanceOf[PhaseSequence]
}

final class PipelineRunner(phases: CompilationPhases) {
  def run(request: CompilationRequest): CompilationResult = PhaseSequence.create().run(phases, request)
}
