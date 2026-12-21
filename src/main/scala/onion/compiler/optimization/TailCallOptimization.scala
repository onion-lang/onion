package onion.compiler.optimization

import onion.compiler._
import onion.compiler.TypedAST._

import scala.jdk.CollectionConverters._

/**
 * Tail call optimization: a self-recursive method in tail position becomes a loop.
 * The phase is written in Onion (`OnionTailCallOptimization`, a late source, loaded by name);
 * this class is how the pipeline calls it.
 */
class TailCallOptimization(config: CompilerConfig)
  extends Processor[Seq[ClassDefinition], Seq[ClassDefinition]] {

  class OptimizationEnvironment
  type Environment = OptimizationEnvironment

  def newEnvironment(source: Seq[ClassDefinition]): Environment =
    new OptimizationEnvironment

  def processBody(source: Seq[ClassDefinition], environment: OptimizationEnvironment): Seq[ClassDefinition] = {
    TailCallOptimization.create(config).optimize(source.asJava)
    source
  }
}

object TailCallOptimization {
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    OptimizationLoader.load("onion.compiler.optimization.OnionTailCallOptimization")

  /** Whether the phase written in Onion is on the classpath; an internal error when it is not. */
  def isAvailable: Boolean = implementation != null

  /** Runs `body` with the Scala stand-ins doing this thread's work (every part that still has one, see [[onion.compiler.StandIns]]); for the parity spec. */
  def withStandIn[A](body: => A): A = onion.compiler.StandIns.run(body)

  private def create(config: CompilerConfig): ClassOptimizer =
    try implementation.newInstance(config).asInstanceOf[ClassOptimizer]
    catch { case e: java.lang.reflect.InvocationTargetException => throw e.getCause }

  /** A method of a `final` class or a record has no subclass to override it (#3256). */
  def ownerCannotBeExtended(method: TypedAST.MethodDefinition): Boolean =
    method.classType match {
      case c: TypedAST.ClassDefinition => c.isRecord || (c.modifier & AST.M_FINAL) != 0
      case _ => false
    }
}

private[optimization] object OptimizationLoader {
  /** The constructor taking a [[CompilerConfig]]; an internal error when the class is missing. */
  def load(className: String): java.lang.reflect.Constructor[?] =
    try Class.forName(className).getConstructor(classOf[CompilerConfig])
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException(s"internal error: $className is not on the classpath", e)
    }
}
