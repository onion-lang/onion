package onion.tools

import scala.jdk.CollectionConverters.*

import onion.compiler.{CompilerConfig, ContractMode, WarningCategory, WarningLevel}
import onion.compiler.pipeline.CompileProfileSettings

/**
 * The `onionc` and `onion script.on` front ends as the Scala entry points call them. The
 * implementation is written in Onion (`src/main/onion-late/onion/tools/OnionFrontEnds.on` and
 * the files beside it), a late source loaded by name. [[CompilerFrontend]] and
 * [[ScriptRunner]] keep their Scala bodies as the stand-in: the build runs `onionc` to compile
 * the late sources, before they exist (docs/design/self-hosting-cli.md).
 *
 * `-Donion.frontends=scala` forces the stand-in, and so does [[onion.compiler.StandIns.run]].
 */
trait FrontEnds {
  /** `onionc`'s `main` without the console setup and the exit: the daemon, else [[compilerCommandLine]]. */
  def compilerMain(args: Array[String]): Int
  /** [[CompilerFrontend.runCommandLine]]. */
  def compilerCommandLine(args: Array[String]): Int
  /** [[CompilerFrontend.run]]. */
  def compilerRun(commandLine: Array[String], verbose: Boolean): Int
  /** [[CompilerFrontend.prefetchDependencies]]. */
  def compilerPrefetch(commandLine: Array[String]): Boolean
  /** [[ScriptRunner.runMain]]. */
  def scriptMain(args: Array[String]): Int
  /** [[ScriptRunner.run]]. */
  def scriptRun(commandLine: Array[String], verbose: Boolean): Int
  /** [[ScriptRunner.prepare]]: what to run, or the exit code when there is nothing to run. */
  def scriptPrepare(commandLine: Array[String], verbose: Boolean): ScriptPreparation
  /** [[ScriptRunner.execute]]. */
  def scriptExecute(prepared: ScriptRunner.Prepared): Int
}

/** [[ScriptRunner.prepare]]'s answer without an `Either`: `prepared` is null when there is nothing to run. */
final class ScriptPreparation(val exitCode: Int, val prepared: ScriptRunner.Prepared | Null) {
  def toEither: Either[Int, ScriptRunner.Prepared] =
    if (prepared == null) Left(exitCode) else Right(prepared.nn)
}

object FrontEnds {
  /** The front ends written in Onion; null in the build step that compiles them. */
  lazy val inOnion: FrontEnds | Null =
    try Class.forName("onion.tools.OnionFrontEnds").getConstructor().newInstance().asInstanceOf[FrontEnds]
    catch { case _: ClassNotFoundException => null }

  /** The front ends to use: null for the Scala stand-in. */
  def current: FrontEnds | Null =
    if (onion.compiler.StandIns.forced || System.getProperty("onion.frontends", "onion") == "scala") null
    else inOnion
}

/** What the Onion front ends need from Scala: a [[CompilerConfig]] built with its defaults, and Scala collections. */
object FrontEndGlue {
  def config(
    classPath: java.util.List[String],
    encoding: String,
    outputDirectory: String,
    maxErrorReports: Int,
    verbose: Boolean,
    warningLevel: WarningLevel,
    suppressedWarnings: java.util.Set[WarningCategory],
    dumpAst: Boolean,
    dumpTypedAst: Boolean,
    compileProfile: CompileProfileSettings,
    emitDebugInfo: Boolean,
    contractSeed: Long,
    contractSamples: Int,
    contracts: ContractMode
  ): CompilerConfig =
    new CompilerConfig(
      classPath.asScala.toIndexedSeq,
      "",
      encoding,
      outputDirectory,
      maxErrorReports,
      verbose = verbose,
      warningLevel = warningLevel,
      suppressedWarnings = suppressedWarnings.asScala.toSet,
      dumpAst = dumpAst,
      dumpTypedAst = dumpTypedAst,
      compileProfile = compileProfile,
      emitDebugInfo = emitDebugInfo,
      contractSeed = contractSeed,
      contractSamples = contractSamples,
      contracts = contracts
    )

  /** `config` with `jars` after its class path. */
  def withJars(config: CompilerConfig, jars: java.util.List[String]): CompilerConfig =
    if (jars.isEmpty) config else config.copy(classPath = config.classPath ++ jars.asScala)

}
