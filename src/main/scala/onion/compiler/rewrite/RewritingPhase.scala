package onion.compiler.rewrite

import onion.compiler.pipeline.{CompilerPhase, PhaseContext}
import onion.compiler.{AST, CompilerConfig}

import scala.jdk.CollectionConverters._

/**
 * The rewriting phase. The implementation is `OnionRewriting`, written in Onion
 * (`src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`) and loaded by name.
 */
final class RewritingPhase(config: CompilerConfig) extends CompilerPhase[Seq[AST.CompilationUnit], Seq[AST.CompilationUnit]] {
  override val name: String = "Rewriting"

  override def run(input: Seq[AST.CompilationUnit], ctx: PhaseContext): Seq[AST.CompilationUnit] =
    RewritingPhase.rewrite(config, input)
}

object RewritingPhase {
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    try Class.forName("onion.compiler.rewrite.OnionRewriting").getConstructor(classOf[CompilerConfig])
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: onion.compiler.rewrite.OnionRewriting is not on the classpath", e)
    }

  def rewrite(config: CompilerConfig, input: Seq[AST.CompilationUnit]): Seq[AST.CompilationUnit] =
    create(config).rewriteAll(input.asJava).asScala.toSeq

  /** The phase written in Onion. */
  def create(config: CompilerConfig): UnitRewriter =
    try implementation.newInstance(config).asInstanceOf[UnitRewriter]
    catch { case e: java.lang.reflect.InvocationTargetException => throw e.getCause }
}
