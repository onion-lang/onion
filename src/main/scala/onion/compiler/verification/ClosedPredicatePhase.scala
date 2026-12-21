package onion.compiler.verification

import onion.compiler.{AST, CompileError, CompileWarning, CompiledClass, CompilerConfig, ContractMode, Modifier, OnionClassLoader, SemanticError, WarningCategory, WarningLevel}
import onion.compiler.exceptions.CompilationException
import onion.compiler.pipeline.{CompilerPhase, PhaseContext}
import onion.compiler.toolbox.Message

import java.lang.reflect.Method
import scala.collection.mutable.ArrayBuffer

/**
 * Runs the closed predicates of a program at build time (RFC #2557, design 7.2): the replacement
 * for `example`. A closed predicate is a `static def` with no parameters that returns `Boolean`
 * and carries the clause `ensures result`, in a class, record or at the top level:
 *
 * {{{
 * def example_1(): Boolean ensures result = 1 + 1 == 2
 * }}}
 *
 * A predicate that returns `false` is `E0113`; one that throws is also `E0113`, naming the
 * exception. Only with `--contracts check`. The predicate runs once, in a class loader of its own.
 * One whose effects reach the outside world, or that does not finish in time, is not run and
 * gets W0023 instead (#2601, [[BuildRun]]).
 */
final class ClosedPredicatePhase(config: CompilerConfig) extends CompilerPhase[Seq[CompiledClass], Seq[CompiledClass]] {
  def name: String = "ClosedPredicate"

  /** `owner` is the class to look in; for a top-level function (`topLevel`) it is the unit's own top-level class. */
  private final case class Candidate(owner: Option[String], name: String, arity: Int, sourceFile: String, location: onion.compiler.Location, topLevel: Boolean = false, readsGlobal: Option[String] = None)

  def run(classes: Seq[CompiledClass], ctx: PhaseContext): Seq[CompiledClass] = {
    if (config.contracts != ContractMode.Check || !config.runContracts) return classes
    val units = ctx.debugArtifacts.rewrittenUnits.getOrElse(return classes)
    // Chosen here, on the compiling thread: the predicates run on a thread of their own.
    val running = BuildRunning.inOnion
    val candidates = units.flatMap(u => candidatesInOnion(running, u))
    if (candidates.isEmpty) return classes

    val loader = new OnionClassLoader(classOf[OnionClassLoader].getClassLoader, config.classPath, classes)
    val thread = Thread.currentThread
    val previous = thread.getContextClassLoader
    thread.setContextClassLoader(loader)
    val errors = ArrayBuffer.empty[CompileError]
    val warnings = ArrayBuffer.empty[CompileWarning]
    val build = new BuildRun(config, ctx.debugArtifacts.typedClasses.getOrElse(Nil))
    def notRun(c: Candidate, message: String): Unit =
      warnings += CompileWarning(c.sourceFile, c.location, WarningCategory.PredicateNotRun, message)
    try {
      for (c <- candidates) {
        // The build runs only what cannot reach the outside world (#2601); the rest is said, not run.
        if (c.readsGlobal.isDefined) notRun(c, Message("warning.predicateNotRun.global", c.name, c.readsGlobal.get))
        else {
        val (effects, from) = build.source(c.owner, c.name, c.arity, static = true)
        val (sampled, sampledFrom) = build.sampleEffects(c.owner, c.name, c.arity, static = true)
        if (effects.nonEmpty) notRun(c, BuildRun.notRunMessage(c.name, effects, from))
        else if (sampled.nonEmpty) notRun(c, BuildRun.notSampledMessage(c.name, sampled, sampledFrom.getOrElse("?")))
        else build.timed(loader)(
          running.runPredicate(new PredicateCandidate(c.owner.orNull, c.name, c.arity, c.sourceFile,
            c.location, c.topLevel, c.readsGlobal.orNull), scala.jdk.CollectionConverters.SeqHasAsJava(classes.map(_.className)).asJava,
            loader, config.contractSamples, config.contractSeed).toOption) match {
          case None =>
            notRun(c, Message("warning.predicateNotRun.timeout", c.name, config.contractTimeoutMillis.toString))
          case Some(Left(e)) =>
            errors += falseOrThrew(c, Message("error.semantic.predicateReason.threw",
              Array[Any](e.getClass.getSimpleName, String.valueOf(e.getMessage), "")))
          case Some(Right(outcome)) =>
            outcome.foreach {
              case Left(type0) => errors += notSampled(c, type0)
              case Right(why)  => errors += falseOrThrew(c, why)
            }
        }
        }
      }
    } finally thread.setContextClassLoader(previous)
    if (config.warningLevel != WarningLevel.Off)
      ctx.addWarnings(warnings.toSeq.filterNot(w => config.suppressedWarnings.contains(w.category)))
    if (errors.nonEmpty) throw new CompilationException(errors.toSeq)
    classes
  }

  private def falseOrThrew(c: Candidate, why: String): CompileError =
    CompileError(c.sourceFile, c.location,
      Message(if (c.arity == 0) "error.semantic.closedPredicateFalse" else "error.semantic.sampledPredicateFalse",
        Array[Any](c.name, why)),
      Some(SemanticError.CLOSED_PREDICATE_FALSE.errorCode))

  /** The predicate was not run at all: say so, rather than claiming it "did not hold" (#2752). */
  private def notSampled(c: Candidate, typeName: String): CompileError =
    CompileError(c.sourceFile, c.location,
      Message("error.semantic.predicateNotSampled", Array[Any](c.name, typeName)),
      Some(SemanticError.CLOSED_PREDICATE_FALSE.errorCode))

  private def candidatesInOnion(running: BuildRunning, unit: AST.CompilationUnit): Seq[Candidate] = {
    import scala.jdk.CollectionConverters._
    running.candidates(unit).asScala.toSeq.map(p =>
      Candidate(Option(p.owner), p.name, p.arity, p.sourceFile, p.location, p.topLevel, Option(p.readsGlobal)))
  }
}
