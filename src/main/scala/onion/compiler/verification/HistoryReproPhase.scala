package onion.compiler.verification

import onion.compiler.{CompileError, CompileWarning, CompiledClass, CompilerConfig, ContractMode, Location, OnionClassLoader, SemanticError, WarningCategory, WarningLevel}
import onion.compiler.exceptions.CompilationException
import onion.compiler.pipeline.{CompilerPhase, PhaseContext}
import onion.compiler.toolbox.Message
import onion.compiler.typing.HistoryWritePass
import onion.compiler.typing.HistoryWritePass.Repro

import scala.collection.mutable.ArrayBuffer

/**
 * Confirms the solver's history counterexamples by running the code (RFC #2557, design 7.4).
 *
 * For each counterexample the phase builds an instance of the compiled class, sets the fields to
 * the values the solver found, calls the method, and checks the history on the values before and
 * after. A history that really fails is `E0112`: the contract, as written, is wrong, and the
 * message says what to run to see it. One that does not fail on the compiled code, or that cannot
 * be run (no no-argument constructor, a field it cannot set, the call throws), stays the warning
 * `W0021`, since the solver's model may not match what the program does.
 *
 * Only runs with `--contracts check`, and only for classes that have a `history`.
 */
final class HistoryReproPhase(config: CompilerConfig) extends CompilerPhase[Seq[CompiledClass], Seq[CompiledClass]] {
  def name: String = "HistoryRepro"

  def run(classes: Seq[CompiledClass], ctx: PhaseContext): Seq[CompiledClass] = {
    // `runtime` is `check` plus guards, so it replays the same counterexamples (#3614, RFC #3630).
    if ((config.contracts != ContractMode.Check && config.contracts != ContractMode.Runtime) || !config.runContracts) return classes
    val units = ctx.debugArtifacts.rewrittenUnits.getOrElse(return classes)
    // The classes this module is built against: their `@onion.Contract` is how a contract crosses a
    // module boundary (RFC #2557). A type this compilation defines itself is read from its own AST.
    val table = new onion.compiler.ClassTable(config.classPath.mkString(java.io.File.pathSeparator), Some(onion.compiler.ClassTable.shared))
    val bindings = ctx.debugArtifacts.typedBindings.getOrElse(Map.empty)
    val analysis = new HistoryWritePass(null, name => table.load(name), bindings.get)
    val repros = analysis.counterexamples(units)
    // A proved history prints nothing by default; --verbose lists what the solver proved.
    if (config.verbose) analysis.proved.foreach(p => System.err.println(s"[history] proved: $p"))
    // What nothing settled is said, never left to look like a proof (#2574).
    ctx.addWarnings(shown(analysis.unchecked.toSeq.map(notChecked)))
    if (repros.isEmpty) return classes

    val loader = new OnionClassLoader(classOf[OnionClassLoader].getClassLoader, config.classPath, classes)
    val thread = Thread.currentThread
    val previous = thread.getContextClassLoader
    thread.setContextClassLoader(loader)
    val errors = ArrayBuffer.empty[CompileError]
    val warnings = ArrayBuffer.empty[CompileWarning]
    try {
      val build = new BuildRun(config, ctx.debugArtifacts.typedClasses.getOrElse(Nil))
      // Chosen here, on the compiling thread: the replay runs on a thread of their own.
      val running = BuildRunning.inOnion
      for (r <- repros) {
        val location = r.method.location
        // An inherited method is reported at the superclass's body, so the message names both classes
        // and offers the override, as E0109 does for the same situation (panel block on #2953).
        val inherited = r.owner != r.cls.name
        // A replay runs the constructor and the method; it runs only when neither reaches the
        // outside world, and only for as long as the build waits (#2601). Otherwise it stays W0021.
        // A replay that is not run, or not waited for, also gets W0023 saying why (panel block on #2610).
        val effects = build.constructorEffects(r.cls.name) ++
          build.methodEffects(Some(r.owner), r.method.name, r.method.args.size, static = false)
        def notRun(message: String): Unit =
          warnings += CompileWarning(r.sourceFile, location, WarningCategory.PredicateNotRun, message)
        val replayed =
          if (effects.nonEmpty) { notRun(BuildRun.replayNotRunMessage(r.method.name, r.history, effects)); false }
          else build.timed(loader) {
            import scala.jdk.CollectionConverters._
            running.reproduce(r.cls.name, r.before.map { case (k, v) => k -> Integer.valueOf(v) }.asJava,
              r.method.args.map(_.name).asJava, r.method.name, r.owner, r.field, r.op, loader)
          } match {
            case None =>
              notRun(BuildRun.replayTimeoutMessage(r.method.name, r.history, config.contractTimeoutMillis)); false
            case Some(result) => result.contains(true)
          }
        if (replayed) {
          errors += CompileError(r.sourceFile, location,
            if (inherited) Message("error.semantic.historyReproduced.inherited", Array[Any](r.cls.name, r.method.name, r.owner, r.history, r.shown))
            else Message("error.semantic.historyReproduced", Array[Any](r.method.name, r.history, r.shown)),
            Some(SemanticError.HISTORY_REPRODUCED.errorCode))
        } else {
          warnings += CompileWarning(r.sourceFile, location, WarningCategory.HistoryNotProved,
            if (inherited) Message("warning.historyNotProved.inherited", Array[Any](r.cls.name, r.method.name, r.owner, r.history, r.shown))
            else Message("warning.historyNotProved", Array[Any](r.method.name, r.history, r.shown)))
        }
      }
    } finally thread.setContextClassLoader(previous)
    ctx.addWarnings(shown(warnings.toSeq))
    if (errors.nonEmpty) throw new CompilationException(errors.toSeq)
    classes
  }

  /** This phase runs after typing's warning filter, so it applies `--warn off` and `--Wno` itself. */
  private def shown(ws: Seq[CompileWarning]): Seq[CompileWarning] =
    if (config.warningLevel == WarningLevel.Off) Nil
    else ws.filterNot(w => config.suppressedWarnings.contains(w.category))

  private def notChecked(u: HistoryWritePass.Unchecked): CompileWarning = {
    val method = s"${u.cls.name}.${u.method.name}"
    val message = u.history match {
      case Some(h) =>
        val reason = (u.reason, u.fieldType) match {
          // A write the checks cannot follow names its line and why (#2599).
          case (Some(("lambda", _)), _)   => Message("warning.historyNotChecked.reason.lambda", u.line.toString)
          case (Some(("invariant", _)), _) => Message("warning.historyNotChecked.reason.invariant")
          case (Some(("inherited", sub)), _) => Message("warning.historyNotChecked.reason.inherited", sub, Option(u.via).getOrElse(u.method.name))
          case (Some(("super", from)), _) => Message("warning.historyNotChecked.reason.super", Option(u.via).getOrElse(u.method.name), from)
          case (_, Some(t))               => Message("warning.historyNotChecked.reason.type", u.field, t)
          case _                          => Message("warning.historyNotChecked.reason.body")
        }
        Message("warning.historyNotChecked", Array[Any](method, u.field, h, reason))
      case None => Message("warning.historyNotChecked.form", Array[Any](method, u.field, u.line.toString))
    }
    CompileWarning(u.sourceFile, Option(u.at).getOrElse(u.method.location), WarningCategory.HistoryNotChecked, message)
  }
}
