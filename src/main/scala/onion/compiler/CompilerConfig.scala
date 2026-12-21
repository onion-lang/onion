/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler


/**
 * @author Kota Mizushima
 *
 */
case class CompilerConfig(
  classPath: Seq[String],
  superClass: String,
  encoding: String,
  outputDirectory: String,
  maxErrorReports: Int,
  verbose: Boolean = false,
  warningLevel: WarningLevel = WarningLevel.On,
  suppressedWarnings: Set[WarningCategory] = Set.empty,
  dumpAst: Boolean = false,
  dumpTypedAst: Boolean = false,
  compileProfile: onion.compiler.pipeline.CompileProfileSettings = onion.compiler.pipeline.CompileProfileSettings.disabled(),
  // Sample count and RNG seed for `law` checking. Settings rather than constants so a
  // reported counterexample can be reproduced, and so a run can be widened to look for
  // others (issue #346).
  /** Whether the build runs contract predicates and reproduces history counterexamples. The editor turns it off: it validates on every keystroke and must not execute half-typed user code (issue #346). */
  runContracts: Boolean = true,
  contractSamples: Int = onion.compiler.verification.ArgGenerator.DefaultSamples,
  contractSeed: Long = onion.compiler.verification.ArgGenerator.DefaultSeed,
  /** How long the build waits for one contract predicate run before it gives up on it with W0023 (#2601). */
  contractTimeoutMillis: Long = 10000L,
  // Whether to emit a LocalVariableTable. On by default, because a debugger that can step
  // through `.on` source but shows nothing for any variable is most of the way to useless,
  // and the cost is a few bytes per method. `-g:none` turns it off.
  emitDebugInfo: Boolean = true,
  // Contract clauses are a preview feature (RFC #2557): off unless asked for.
  contracts: ContractMode = ContractMode.Check
)

object CompilerConfig {
  /**
   * The settings the language server validates a document with, for callers that cannot use
   * Scala's default arguments (the server is written in Onion).
   *
   * `runContracts = false` is the load-bearing part: a closed predicate (`ensures result`) and a
   * history counterexample are executed by the build, so leaving them on means the editor runs
   * whatever the file currently says on every keystroke, in a half-typed state (issue #346).
   */
  def forEditor(classPath: java.util.List[String]): CompilerConfig =
    CompilerConfig(scala.jdk.javaapi.CollectionConverters.asScala(classPath).toSeq, null, "UTF-8", "", 100, runContracts = false)

  /** The five settings without a default, the rest at their defaults: for callers written in Onion. `superClass` may be null. */
  def basic(classPath: java.util.List[String], superClass: String | Null, encoding: String, outputDirectory: String,
            maxErrorReports: Int): CompilerConfig =
    CompilerConfig(scala.jdk.javaapi.CollectionConverters.asScala(classPath).toSeq, superClass, encoding, outputDirectory,
      maxErrorReports)

  /**
   * Every setting a command line of `onionc` or `onion` can change, the rest at their defaults:
   * for the front ends, which are written in Onion.
   */
  def forTools(
    classPath: java.util.List[String],
    superClass: String | Null,
    encoding: String,
    outputDirectory: String,
    maxErrorReports: Int,
    verbose: Boolean,
    warningLevel: WarningLevel,
    suppressedWarnings: java.util.Set[WarningCategory],
    dumpAst: Boolean,
    dumpTypedAst: Boolean,
    compileProfile: onion.compiler.pipeline.CompileProfileSettings,
    emitDebugInfo: Boolean,
    contractSeed: Long,
    contractSamples: Int,
    contracts: ContractMode
  ): CompilerConfig =
    CompilerConfig(
      scala.jdk.javaapi.CollectionConverters.asScala(classPath).toSeq,
      superClass,
      encoding,
      outputDirectory,
      maxErrorReports,
      verbose = verbose,
      warningLevel = warningLevel,
      suppressedWarnings = scala.jdk.javaapi.CollectionConverters.asScala(suppressedWarnings).toSet,
      dumpAst = dumpAst,
      dumpTypedAst = dumpTypedAst,
      compileProfile = compileProfile,
      emitDebugInfo = emitDebugInfo,
      contractSeed = contractSeed,
      contractSamples = contractSamples,
      contracts = contracts
    )

  /** `config` at another warning level. */
  def withWarningLevel(config: CompilerConfig, level: WarningLevel): CompilerConfig = config.copy(warningLevel = level)

  /** `config` with `jars` after its class path. */
  def withJars(config: CompilerConfig, jars: java.util.List[String]): CompilerConfig =
    if (jars.isEmpty) config
    else config.copy(classPath = config.classPath ++ scala.jdk.javaapi.CollectionConverters.asScala(jars))
}
