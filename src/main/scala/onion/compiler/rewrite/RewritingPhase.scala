package onion.compiler.rewrite

import onion.compiler.exceptions.CompilationException
import onion.compiler.pipeline.{CompilerPhase, PhaseContext}
import onion.compiler.{AST, CompilerConfig, Rewriting}

import scala.jdk.CollectionConverters._

/**
 * The rewriting phase. The implementation is `OnionRewriting`, written in Onion
 * (`src/main/onion-late/onion/compiler/rewrite/OnionRewriting.on`) and loaded by name;
 * the Scala `Rewriting` stands in for it in a compiler built without it (the one that
 * compiles it).
 *
 * `-Donion.rewriting=scala` forces the stand-in. `-Donion.rewriting=check` runs both and
 * fails with an internal error when they disagree.
 */
final class RewritingPhase(config: CompilerConfig) extends CompilerPhase[Seq[AST.CompilationUnit], Seq[AST.CompilationUnit]] {
  override val name: String = "Rewriting"

  override def run(input: Seq[AST.CompilationUnit], ctx: PhaseContext): Seq[AST.CompilationUnit] =
    RewritingPhase.rewrite(config, input)
}

object RewritingPhase {
  private val implementation: Option[java.lang.reflect.Constructor[?]] =
    try Some(Class.forName("onion.compiler.rewrite.OnionRewriting").getConstructor(classOf[CompilerConfig]))
    catch { case _: ClassNotFoundException => None }

  /** Whether the phase written in Onion is on the classpath; false only in the build step that compiles it. */
  def isAvailable: Boolean = implementation.isDefined

  def rewrite(config: CompilerConfig, input: Seq[AST.CompilationUnit]): Seq[AST.CompilationUnit] =
    System.getProperty("onion.rewriting", "onion") match {
      case "scala" => standIn(config, input)
      case "check" if isAvailable => checked(config, input)
      case _ => if (isAvailable && !onion.compiler.StandIns.forced) inOnion(config, input) else standIn(config, input)
    }

  private def standIn(config: CompilerConfig, input: Seq[AST.CompilationUnit]): Seq[AST.CompilationUnit] =
    new Rewriting(config).process(input)

  /** The phase written in Onion; only when [[isAvailable]]. */
  def create(config: CompilerConfig): UnitRewriter =
    try implementation.get.newInstance(config).asInstanceOf[UnitRewriter]
    catch { case e: java.lang.reflect.InvocationTargetException => throw e.getCause }

  private def inOnion(config: CompilerConfig, input: Seq[AST.CompilationUnit]): Seq[AST.CompilationUnit] =
    create(config).rewriteAll(input.asJava).asScala.toSeq

  /** Both implementations over the same input: the Onion one's answer, once it equals the Scala one's. */
  def checked(config: CompilerConfig, input: Seq[AST.CompilationUnit]): Seq[AST.CompilationUnit] = {
    def attempt(run: => Seq[AST.CompilationUnit]): Either[CompilationException, Seq[AST.CompilationUnit]] =
      try Right(run) catch { case e: CompilationException => Left(e) }
    val expected = attempt(standIn(config, input))
    val actual = attempt(inOnion(config, input))
    (expected, actual) match {
      case (Right(e), Right(a)) =>
        if (e != a || hiddenMarks(e) != hiddenMarks(a)) disagree(input, s"expected:\n$e\nactual:\n$a")
        a
      case (Left(e), Left(a)) =>
        if (e.problems.toList != a.problems.toList) disagree(input, s"expected errors:\n${e.problems}\nactual errors:\n${a.problems}")
        throw a
      case (Left(e), Right(_)) => disagree(input, s"expected errors:\n${e.problems}\nactual: no error")
      case (Right(_), Left(a)) => disagree(input, s"expected no error\nactual errors:\n${a.problems}")
    }
  }

  private def disagree(input: Seq[AST.CompilationUnit], detail: String): Nothing =
    throw new IllegalStateException(
      s"OnionRewriting and Rewriting disagree on ${input.map(_.sourceFile).mkString(", ")}\n$detail")

  /** What a rewritten tree carries outside its case-class fields: the marks on a do block's lambdas. */
  def hiddenMarks(units: Seq[Any]): List[(Boolean, Boolean, AST.TypeNode)] = {
    val marks = List.newBuilder[(Boolean, Boolean, AST.TypeNode)]
    def walk(value: Any): Unit = value match {
      case closure: AST.ClosureExpression =>
        marks += ((closure.isDoBind, closure.isDoStep, closure.doMonad))
        closure.productIterator.foreach(walk)
      case product: Product => product.productIterator.foreach(walk)
      case items: Iterable[?] => items.foreach(walk)
      case _ => ()
    }
    units.foreach(walk)
    marks.result()
  }
}
