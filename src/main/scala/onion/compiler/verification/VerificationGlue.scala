package onion.compiler.verification

import onion.compiler.{AST, CompileError, CompileWarning, CompilerConfig, Location, SemanticError, TypedAST}
import onion.compiler.contracts.ContractTable
import onion.compiler.effects.{Effect, EffectInference, EffectTable}
import onion.compiler.pipeline.PhaseContext
import onion.compiler.typing.HistoryWritePass

import scala.jdk.CollectionConverters._

/**
 * What the build-time contract checks written in Onion (`OnionContractChecks.on`) need from
 * Scala: options, default arguments, Scala functions and the effect inference's own sets.
 */
object VerificationGlue {
  def rewrittenUnits(ctx: PhaseContext): Seq[AST.CompilationUnit] = ctx.debugArtifacts.rewrittenUnits.orNull
  def typedClasses(ctx: PhaseContext): Seq[TypedAST.ClassDefinition] = ctx.debugArtifacts.typedClasses.getOrElse(Nil)
  def seq[A](list: java.util.List[A]): Seq[A] = list.asScala.toSeq
  def list[A](s: Seq[A]): java.util.List[A] = s.asJava

  def error(file: String, location: Location, message: String, code: String): CompileError =
    CompileError(file, location, message, Some(code))
  def closedPredicateFalse: String = SemanticError.CLOSED_PREDICATE_FALSE.errorCode
  def historyReproduced: String = SemanticError.HISTORY_REPRODUCED.errorCode
  def shapeContractBroken: String = SemanticError.SHAPE_CONTRACT_BROKEN.errorCode

  /** Drops what `--warn off` and `--Wno` silence. */
  def shown(config: CompilerConfig, warnings: java.util.List[CompileWarning]): Seq[CompileWarning] =
    if (config.warningLevel == onion.compiler.WarningLevel.Off) Nil
    else warnings.asScala.toSeq.filterNot(w => config.suppressedWarnings.contains(w.category))

  def classPath(config: CompilerConfig): java.util.List[String] = config.classPath.asJava

  /** `onion.Shape`'s round-trip entry in the contract table. */
  def shapeEntry: ContractTable.RoundTrip =
    ContractTable.forInterface("onion.Shape").collect { case r: ContractTable.RoundTrip => r }.get

  // ---- history replays ------------------------------------------------------------------------

  /** The history analysis, over the classes this module is built against and its own typed nodes. */
  def historyAnalysis(config: CompilerConfig, ctx: PhaseContext): HistoryWritePass = {
    // A contract crosses a module boundary as `@onion.Contract` (RFC #2557); a type this
    // compilation defines itself is read from its own AST.
    val table = new onion.compiler.ClassTable(config.classPath.mkString(java.io.File.pathSeparator), Some(onion.compiler.ClassTable.shared))
    val bindings = ctx.debugArtifacts.typedBindings.getOrElse(Map.empty)
    new HistoryWritePass(null, name => table.load(name), bindings.get)
  }
  def counterexamples(analysis: HistoryWritePass, units: Seq[AST.CompilationUnit]): java.util.List[HistoryWritePass.Repro] =
    analysis.counterexamples(units).asJava
  def proved(analysis: HistoryWritePass): java.util.List[String] = analysis.proved.toSeq.asJava
  def unchecked(analysis: HistoryWritePass): java.util.List[HistoryWritePass.Unchecked] = analysis.unchecked.toSeq.asJava

  def before(r: HistoryWritePass.Repro): java.util.Map[String, Integer] = r.before.map { case (k, v) => k -> Integer.valueOf(v) }.asJava
  def argNames(r: HistoryWritePass.Repro): java.util.List[String] = r.method.args.map(_.name).asJava
  def argCount(m: AST.MethodDeclaration): Int = m.args.size

  def history(u: HistoryWritePass.Unchecked): String = u.history.orNull
  def fieldType(u: HistoryWritePass.Unchecked): String = u.fieldType.orNull
  def reasonKind(u: HistoryWritePass.Unchecked): String = u.reason.map(_._1).orNull
  def reasonDetail(u: HistoryWritePass.Unchecked): String = u.reason.map(_._2).orNull

  // ---- effects --------------------------------------------------------------------------------

  /** The whole program's effects, as the build run reads them: the names outside `mutate`. */
  final class UnitEffects(config: CompilerConfig, typed: Seq[TypedAST.ClassDefinition]) {
    private val table: EffectTable.Table = EffectTable.forClasspath(config.classPath).table
    private val effects: Map[EffectInference.Unit0, Set[Effect]] =
      EffectInference.inferUnits(typed, table, callbacks = true)._2

    private def names(set: Set[Effect]): java.util.List[String] = (set - Effect.Mutate).toSeq.map(_.name).sorted.asJava

    /** A unit's outside effects; `unknown` when it is not one. */
    def outside(unit: AnyRef): java.util.List[String] = names(effects.getOrElse(unit, Set(Effect.Unknown)))
    def known(unit: AnyRef): Boolean = effects.contains(unit)
    def classInit(cd: TypedAST.ClassDefinition): AnyRef = EffectInference.ClassInit(cd)

    /**
     * The first call in `body` that has an outside effect: `"init:" + class` when it is the
     * first use of a program class whose initializer has one, `"call:" + callee` otherwise,
     * or null.
     */
    def firstOutsideCall(body: TypedAST.ActionStatement, owner: TypedAST.ClassDefinition): String =
      EffectInference.callSites(body, typed, effects, table, owner, callbacks = true).iterator
        .collectFirst { case site if (site.effects - Effect.Mutate).nonEmpty =>
          site.initializerOf.map("init:" + _).getOrElse("call:" + site.callee)
        }.orNull
  }
}
