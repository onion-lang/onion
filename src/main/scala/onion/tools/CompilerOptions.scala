package onion.tools

import java.io.UnsupportedEncodingException
import onion.compiler.{CompilerConfig, ContractMode, Location, OnionCompiler, WarningCategory, WarningLevel, WarningReporter}
import onion.compiler.diagnostics.DiagnosticRenderer
import onion.compiler.pipeline.{CompilationResult, CompileProfileFormat, CompileProfileReporter, CompileProfileSettings}
import onion.compiler.toolbox.{Message, Systems}
import onion.compiler.verification.ArgGenerator
import onion.tools.option._

/**
 * The command-line options `onionc` and `onion` share: their names, how each is validated,
 * and how a parsed command line becomes a [[CompilerConfig]]. The two front ends differ only
 * in what they do with the result (write class files / run the script) and in a few options
 * of their own (`-d` and `-g:none` for `onionc`, `--watch` and `--stacktrace` for `onion`).
 */
object CompilerOptions {
  final val CLASSPATH: String = "-classpath"
  final val SCRIPT_SUPER_CLASS: String = "-super"
  final val ENCODING: String = "-encoding"
  final val OUTPUT: String = "-d"
  final val MAX_ERROR: String = "-maxErrorReport"
  final val VERBOSE: String = "--verbose"
  final val DUMP_AST: String = "--dump-ast"
  final val DUMP_TYPED_AST: String = "--dump-typed-ast"
  final val PROFILE_COMPILE: String = "--profile-compile"
  final val PROFILE_FORMAT: String = "--profile-format"
  final val PROFILE_OUTPUT: String = "--profile-output"
  final val WARN_LEVEL: String = "--warn"
  final val SUPPRESS_WARNINGS: String = "--Wno"
  final val CONTRACT_SEED: String = "--contract-seed"
  final val CONTRACT_SAMPLES: String = "--contract-samples"
  final val SHOW_EFFECTS: String = "--effects"
  /** `off` (default), `runtime` or `verify`: whether contract clauses are accepted (RFC #2557). */
  final val CONTRACTS: String = "--contracts"
  /** Named after javac's -g:none, and meaning the same thing: no LocalVariableTable. */
  final val NO_DEBUG_INFO: String = "-g:none"
  final val STACKTRACE: String = "--stacktrace"
  /** `onionc` only: print the classpath to run the output with (directives resolved), compile nothing. */
  final val PRINT_CLASSPATH: String = "--print-classpath"

  final val DEFAULT_CLASSPATH: Array[String] = Array[String](".")
  // UTF-8, not the platform default: JDK 18+ already defaults to it (JEP 400), and so do
  // projects and the LSP. On JDK 17 under a Japanese Windows locale the platform default is
  // MS932, which read every UTF-8 script's non-ASCII literal as mojibake. `-encoding` still
  // names another one.
  final val DEFAULT_ENCODING: String = "UTF-8"
  final val DEFAULT_OUTPUT: String = "."
  final val DEFAULT_MAX_ERROR: Int = 10

  /** The option configurations both front ends accept, in `onionc`'s order. */
  def sharedOptionConfigs: Seq[OptionConfig] = Seq(
    OptionConfig(CLASSPATH, true),
    OptionConfig(SCRIPT_SUPER_CLASS, true),
    OptionConfig(ENCODING, true),
    OptionConfig(MAX_ERROR, true),
    OptionConfig(DUMP_AST, false),
    OptionConfig(DUMP_TYPED_AST, false),
    OptionConfig(PROFILE_COMPILE, false),
    OptionConfig(PROFILE_FORMAT, true),
    OptionConfig(PROFILE_OUTPUT, true),
    OptionConfig(WARN_LEVEL, true),
    OptionConfig(SUPPRESS_WARNINGS, true),
    OptionConfig(CONTRACT_SEED, true),
    OptionConfig(CONTRACT_SAMPLES, true),
    OptionConfig(SHOW_EFFECTS, false),
    OptionConfig(CONTRACTS, true)
  )

  /** The shared options that take a value (their value is skipped when locating a script file). */
  final val VALUE_OPTIONS: Set[String] = Set(
    CLASSPATH, SCRIPT_SUPER_CLASS, ENCODING, MAX_ERROR,
    PROFILE_FORMAT, PROFILE_OUTPUT, WARN_LEVEL, SUPPRESS_WARNINGS,
    CONTRACT_SEED, CONTRACT_SAMPLES, CONTRACTS
  )

  private def printError(message: String): Unit = System.err.println(message)

  def pathArray(path: String): Array[String] = path.split(Systems.pathSeparator)

  /** Reports the invalid and value-less options of a failed parse, one line each. */
  def printFailure(failure: ParseFailure): Unit = {
    failure.invalidOptions.forEach { opt => printError(Message("error.command.invalidArgument", opt.value())) }
    failure.lackedOptions.forEach { opt => printError(Message("error.command.noArgument", opt.value())) }
  }

  /**
   * The [[CompilerConfig]] for a parsed command line, or None after reporting the first invalid
   * option. `outputDirectory` and `emitDebugInfo` are the two settings only `onionc` exposes.
   */
  def configFrom(
    option: Map[String, CommandLineParam],
    outputDirectory: String,
    verbose: Boolean,
    emitDebugInfo: Boolean = true
  ): Option[CompilerConfig] = {
    val classpath = checkClasspath(option.get(CLASSPATH))
    val dumpAst = option.get(DUMP_AST).exists(_.isInstanceOf[NoValuedParam])
    val dumpTypedAst = option.get(DUMP_TYPED_AST).exists(_.isInstanceOf[NoValuedParam])
    for {
      encoding <- checkEncoding(option.get(ENCODING))
      maxErrorReport <- checkMaxErrorReport(option.get(MAX_ERROR))
      profile <- parseCompileProfile(option)
      level <- parseWarningLevel(option.get(WARN_LEVEL))
      suppressed <- parseSuppressedWarnings(option.get(SUPPRESS_WARNINGS))
      contracts <- parseContractMode(option.get(CONTRACTS))
    } yield new CompilerConfig(
      classpath.toIndexedSeq,
      "",
      encoding,
      outputDirectory,
      maxErrorReport,
      verbose = verbose,
      warningLevel = level,
      suppressedWarnings = suppressed,
      dumpAst = dumpAst,
      dumpTypedAst = dumpTypedAst,
      compileProfile = profile,
      emitDebugInfo = emitDebugInfo,
      contractSeed = longParam(option, CONTRACT_SEED, ArgGenerator.DefaultSeed),
      contractSamples = intParam(option, CONTRACT_SAMPLES, ArgGenerator.DefaultSamples),
      contracts = contracts
    )
  }

  /** A positive integer option, falling back to `default` when absent or unparsable. */
  def intParam(option: Map[String, CommandLineParam], name: String, default: Int): Int =
    option.get(name).collect { case p: ValuedParam => p.value() }
      .flatMap(v => v.toIntOption).filter(_ > 0).getOrElse(default)

  /** A long option, falling back to `default` when absent or unparsable. */
  def longParam(option: Map[String, CommandLineParam], name: String, default: Long): Long =
    option.get(name).collect { case p: ValuedParam => p.value() }
      .flatMap(v => v.toLongOption).getOrElse(default)

  def parseCompileProfile(option: Map[String, CommandLineParam]): Option[CompileProfileSettings] = {
    val enabled = option.get(PROFILE_COMPILE).exists(_.isInstanceOf[NoValuedParam])
    val format = option.get(PROFILE_FORMAT) match {
      case Some(p: ValuedParam) =>
        val value = p.value()
        value.toLowerCase match {
          case "text" => Some(CompileProfileFormat.Text)
          case "json" => Some(CompileProfileFormat.Json)
          case _ =>
            printError(s"Invalid profile format: $value")
            None
        }
      case _ => Some(CompileProfileFormat.Text)
    }
    format.map { selected =>
      CompileProfileSettings(
        enabled = enabled,
        format = selected,
        output = option.get(PROFILE_OUTPUT).collect { case p: ValuedParam => p.value() }
      )
    }
  }

  def compile(config: CompilerConfig, fileNames: Array[String]): CompilationResult =
    new OnionCompiler(config).compileDetailed(fileNames)

  def emitDiagnostics(result: CompilationResult): Unit =
    DiagnosticRenderer.printDiagnostics(result.diagnostics)

  /**
   * `--effects`: the inferred effect set of every compiled method, to stderr, against the
   * same table the compilation's capability check uses — the built-in one plus the
   * library tables of `config`'s classpath. The compilation loads that table only when
   * the program declares a tool, so a library-table warning (W0017/W0018) it did not
   * already report is printed here, under the same `--warn`/`--Wno` settings.
   */
  def emitEffects(config: CompilerConfig, result: CompilationResult): Unit = {
    import onion.compiler.effects.EffectTable
    val classes = result.debugArtifacts.typedClasses.getOrElse(Seq.empty)
    val loaded = EffectTable.forClasspath(config.classPath)
    val already = result.diagnostics.warnings.map(w => (w.category, w.sourceFile, w.location)).toSet
    val reporter = new WarningReporter(config.warningLevel, config.suppressedWarnings)
    for (p <- loaded.problems) {
      val at = Location(p.line, 1)
      p.kind match {
        case EffectTable.ProblemKind.Malformed    => reporter.libraryEffectTableMalformed(p.source, at, p.message)
        case EffectTable.ProblemKind.ForeignClass => reporter.libraryEffectTableForeignClass(p.source, at, p.message)
      }
    }
    reporter.getWarnings.filterNot(w => already((w.category, w.sourceFile, w.location)))
      .foreach(w => System.err.println(DiagnosticRenderer.formatWarning(w)))
    // A default argument's synthesized method (`f$default$1$A`) is not listed: its effects
    // are charged to each caller that omits the argument, and its name is not one the user
    // wrote (#2548).
    onion.compiler.effects.EffectInference.infer(classes, loaded.table)
      .filterNot(_.methodName.contains("$default$"))
      .foreach { me => System.err.println(me.render) }
  }

  /** `--dump-ast`: the parsed AST, to stderr. Available even if a later phase fails. */
  def emitAstDump(result: CompilationResult): Unit =
    result.debugArtifacts.parsedUnits.foreach(DiagnosticRenderer.dumpAst(_))

  /** `--dump-typed-ast`: the typed AST summary, to stderr. */
  def emitTypedAstDump(result: CompilationResult): Unit =
    result.debugArtifacts.typedClasses.foreach(DiagnosticRenderer.dumpTyped(_))

  def emitProfile(config: CompilerConfig, result: CompilationResult): Unit = {
    if (config.verbose) System.err.println(CompileProfileReporter.renderVerbose(result.toCompileProfile))
    if (config.compileProfile.enabled) CompileProfileReporter.report(result.toCompileProfile, config.compileProfile)
  }

  def checkClasspath(param: Option[CommandLineParam]): Array[String] = param match {
    case Some(p: ValuedParam) => pathArray(p.value())
    case _ => DEFAULT_CLASSPATH
  }

  def checkEncoding(param: Option[CommandLineParam]): Option[String] = param match {
    case Some(p: ValuedParam) =>
      val encoding = p.value()
      try { "".getBytes(encoding); Some(encoding) }
      catch {
        case _: UnsupportedEncodingException =>
          printError(Message("error.command.invalidEncoding", ENCODING))
          None
      }
    case _ => Some(DEFAULT_ENCODING)
  }

  def checkMaxErrorReport(param: Option[CommandLineParam]): Option[Int] = param match {
    case Some(p: ValuedParam) =>
      val text = p.value()
      text.toIntOption.filter(_ > 0).orElse {
        printError(Message("error.command.requireNaturalNumber", MAX_ERROR))
        None
      }
    case _ => Some(DEFAULT_MAX_ERROR)
  }

  def parseWarningLevel(param: Option[CommandLineParam]): Option[WarningLevel] = param match {
    case Some(p: ValuedParam) =>
      val value = p.value()
      value.toLowerCase match {
        case "off" => Some(WarningLevel.Off)
        case "on" => Some(WarningLevel.On)
        case "error" => Some(WarningLevel.Error)
        case _ =>
          printError(Message("error.command.invalidArgument", WARN_LEVEL))
          None
      }
    case Some(_) =>
      printError(Message("error.command.noArgument", WARN_LEVEL))
      None
    case None => Some(WarningLevel.On)
  }

  def parseContractMode(param: Option[CommandLineParam]): Option[ContractMode] = param match {
    case Some(p: ValuedParam) =>
      val value = p.value()
      ContractMode.fromName(value) match {
        case Some(mode) if ContractMode.isAvailable(mode) => Some(mode)
        case Some(reserved) =>
          // runtime and verify are reserved names: refuse them rather than accept a mode that checks nothing.
          printError(Message("error.command.contractsModeNotBuilt", CONTRACTS, ContractMode.flagName(reserved)))
          None
        case None =>
          printError(Message("error.command.contractsInvalidMode", CONTRACTS, value))
          None
      }
    case Some(_) =>
      printError(Message("error.command.noArgument", CONTRACTS))
      None
    case None => Some(ContractMode.Check)
  }

  def parseSuppressedWarnings(param: Option[CommandLineParam]): Option[Set[WarningCategory]] = param match {
    case Some(p: ValuedParam) =>
      val value = p.value()
      val tokens = value.split(",").map(_.trim).filter(_.nonEmpty)
      val parsed = tokens.flatMap(t => WarningCategory.fromString(t))
      if (parsed.length != tokens.length) {
        printError(Message("error.command.invalidArgument", SUPPRESS_WARNINGS))
        None
      } else Some(parsed.toSet)
    case Some(_) =>
      printError(Message("error.command.noArgument", SUPPRESS_WARNINGS))
      None
    case None => Some(Set.empty)
  }
}
