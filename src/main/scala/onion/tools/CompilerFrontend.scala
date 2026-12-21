/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.tools

import onion.compiler.{CompiledClass, CompilerConfig}
import onion.compiler.exceptions.ScriptException
import onion.tools.option._
import scala.jdk.CollectionConverters.*
import onion.tools.CompilerOptions.*

/**
 * `onionc`. The implementation is written in Onion (`src/main/onion-late/onion/tools/OnionCompilerFrontend.on`),
 * reached through [[FrontEnds]]; the Scala bodies (`standIn...`) stand in for it while the
 * build compiles the late sources with this very class, and with `-Donion.frontends=scala`.
 *
 * @author Kota Mizushima
 *
 */
object CompilerFrontend {
  val VERSION = OnionVersion.value

  def main(args: Array[String]): Unit = {
    ConsoleEncoding.install()
    val inOnion = FrontEnds.current
    val exitCode = if (inOnion != null) inOnion.compilerMain(args) else standInMain(args)
    if (exitCode != 0) System.exit(exitCode)
  }

  /** The Scala stand-in for `main`, without the console setup and the exit. */
  private def standInMain(args: Array[String]): Int = {
    // With ONION_DAEMON set, the command line goes to the resident compile daemon (see
    // onion.tools.daemon.DaemonClient); when the daemon cannot be reached, compile here.
    val viaDaemon =
      // --print-classpath compiles nothing, so there is nothing to hand the daemon.
      if (onion.tools.daemon.DaemonClient.enabledByEnvironment && !args.exists(a => a == "-h" || a == "--help" || a == "-v" || a == "--version" || a == PRINT_CLASSPATH)) {
        if (!new CompilerFrontend().prefetchDependencies(args.filterNot(_ == "--verbose"))) Some(-1)
        else Option(onion.tools.daemon.DaemonClient.compile(args)).map(_.intValue)
      }
      else None
    viaDaemon.getOrElse(runCommandLine(args))
  }

  /** `main` without the exit: runs a complete `onionc` command line and returns its exit code. */
  def runCommandLine(args: Array[String]): Int = {
    val inOnion = FrontEnds.current
    if (inOnion != null) inOnion.compilerCommandLine(args) else standInRunCommandLine(args)
  }

  private def standInRunCommandLine(args: Array[String]): Int = {
    // Handle help and version flags early
    if (args.exists(a => a == "-h" || a == "--help")) {
      new CompilerFrontend().printUsage()
      return 0
    }
    if (args.exists(a => a == "-v" || a == "--version")) {
      println(s"Onion Compiler version $VERSION")
      return 0
    }
    val verbose = args.exists(_ == "--verbose")
    val filteredArgs = args.filterNot(_ == "--verbose")
    try new CompilerFrontend().run(filteredArgs, verbose)
    catch {
      case e: ScriptException => throw e.getCause
    }
  }

}

class CompilerFrontend {


  private val commandLineParser = new CommandLineParser(
    (sharedOptionConfigs :+ OptionConfig(OUTPUT, true) :+ OptionConfig(NO_DEBUG_INFO, false) :+
      OptionConfig(PRINT_CLASSPATH, false)).asJava
  )

  /** Compiles a command line (without `--verbose`); the Scala body is the stand-in for [[FrontEnds.compilerRun]]. */
  def run(commandLine: Array[String], verbose: Boolean = false): Int = {
    val inOnion = FrontEnds.current
    if (inOnion != null) inOnion.compilerRun(commandLine, verbose) else standInRun(commandLine, verbose)
  }

  private def standInRun(commandLine: Array[String], verbose: Boolean): Int = {
    if (commandLine.length == 0) {
      printUsage()
      return -1
    }
    val result: Option[ParseSuccess] = parseCommandLine(commandLine)
    result match {
      case None => -1
      case Some(success) =>
        val params: Array[String] = success.arguments.asScala.toArray
        if (params.length == 0) {
          printUsage()
          return -1
        }
        createConfig(success, verbose) match {
          case None => -1
          case Some(baseConfig) if success.options.containsKey(PRINT_CLASSPATH) =>
            printClasspath(success.options.asScala.toMap, baseConfig, params.toSeq)
          case Some(baseConfig) =>
            // `//> using dep` directives of the files being compiled, as `onion script.on`
            // reads them: their union joins the compile classpath (after -classpath).
            val dependencyJars = ScriptDependencies.classpathForSources(params.toSeq, baseConfig.encoding, System.err) match {
              case Left(message) =>
                System.err.println(message)
                return -1
              case Right(jars) => jars
            }
            val config =
              if (dependencyJars.isEmpty) baseConfig
              else baseConfig.copy(classPath = baseConfig.classPath ++ dependencyJars)
            val result = compile(config, params)
            if (config.dumpAst) emitAstDump(result)
            if (config.dumpTypedAst) emitTypedAstDump(result)
            emitDiagnostics(result)
            emitProfile(config, result)
            if (!result.hasErrors && success.options.containsKey(SHOW_EFFECTS)) emitEffects(config, result)
            if (result.hasErrors) -1
            else if (generateFiles(result.classes)) 0
            else -1
        }
    }
  }

  /**
   * `--print-classpath`: the classpath to run what this command line compiles with `java`,
   * on stdout as one platform-separated line, and nothing compiled. In order: the output
   * directory (`-d`, else `.`, where the classes land), the `-classpath` entries when one is
   * given, then the jars the files' `//> using` directives resolve to (resolved, and cached,
   * exactly as a compile would). Each entry once. Resolution progress and errors go to
   * stderr, so the line can be captured: `java -cp "$(onionc --print-classpath -d out a.on)" A`.
   * A file that cannot be read is an error here rather than a file with no directives, since
   * a classpath silently missing its jars is worse than no answer.
   */
  private def printClasspath(options: Map[String, CommandLineParam], config: CompilerConfig, files: Seq[String]): Int = {
    val unreadable = files.filterNot(file => java.nio.file.Files.isReadable(java.nio.file.Paths.get(file)))
    if (unreadable.nonEmpty) {
      unreadable.foreach(file => System.err.println(onion.compiler.toolbox.Message("error.parsing.read_error", file)))
      return -1
    }
    ScriptDependencies.classpathForSources(files, config.encoding, System.err) match {
      case Left(message) =>
        System.err.println(message)
        -1
      case Right(jars) =>
        val explicit = options.get(CLASSPATH).collect { case p: ValuedParam => pathArray(p.value()).toSeq }.getOrElse(Seq.empty)
        val entries = (config.outputDirectory +: (explicit ++ jars)).filter(_.nonEmpty).distinct
        System.out.println(entries.mkString(java.io.File.pathSeparator))
        System.out.flush()
        0
    }
  }

  /**
   * Before a daemon compile: resolves the sources' `//> using` directives here, as
   * `onion script.on` does, so download progress reaches this terminal as it happens and the
   * daemon then finds the classpath cache warm. A directive error is printed here and ends
   * the compile; false then. A command line that does not parse is left to the daemon to
   * report.
   */
  private[tools] def prefetchDependencies(commandLine: Array[String]): Boolean = {
    val inOnion = FrontEnds.current
    if (inOnion != null) inOnion.compilerPrefetch(commandLine) else standInPrefetch(commandLine)
  }

  private def standInPrefetch(commandLine: Array[String]): Boolean =
    commandLineParser.parse(commandLine) match {
      case success: ParseSuccess if !success.arguments.isEmpty =>
        val encoding = success.options.get(ENCODING) match {
          case p: ValuedParam => p.value()
          case _ => DEFAULT_ENCODING
        }
        ScriptDependencies.classpathForSources(success.arguments.asScala.toSeq, encoding, System.err) match {
          case Left(message) =>
            System.err.println(message)
            false
          case Right(_) => true
        }
      case _ => true
    }

  private def generateFiles(binaries: Seq[CompiledClass]): Boolean =
    CompiledClassWriter.writeAll(binaries) match {
      case Right(_) => true
      case Left(error) =>
        System.err.println(error.message)
        false
    }

  protected def printUsage(): Unit = {
    println(
      s"""Onion Compiler version ${CompilerFrontend.VERSION}
         |
         |Usage: onionc [options] source_file ...
         |
         |Options:
         |  -classpath <path>           Specify classpath
         |  -d <path>                   Specify output directory
         |  -encoding <encoding>        Specify source file encoding
         |  -maxErrorReport <number>    Set maximum number of errors to report
         |  -super <super class>        Specify script's super class
         |  --verbose                   Show compilation phase timing
         |  --dump-ast                  Print parsed AST to stderr
         |  --dump-typed-ast            Print typed AST summary to stderr
         |  --profile-compile           Emit compile profile for all phases
         |  --profile-format <text|json>
         |                              Set profile output format (default: text)
         |  --profile-output <target>   Send profile to stderr, stdout, or a file path
         |  --warn <off|on|error>       Set warning level
         |  --Wno <codes>               Suppress warnings (e.g., W0001,unused-parameter)
         |  --contract-seed <n>         RNG seed for sampling a predicate with parameters
         |  --contract-samples <n>      Number of samples generated per predicate parameter
         |  --effects                   Print each method's inferred effect set to stderr
         |  --contracts <off|check>
         |                              Accept contract clauses (requires/ensures/invariant/history) and check them statically; default: off
         |  --print-classpath           Print the classpath to run the output with (the -d
         |                              directory, -classpath, and the jars of the files'
         |                              //> using directives) and exit without compiling
         |  -g:none                     Omit the LocalVariableTable (smaller class files,
         |                              but a debugger can no longer show variable values)
         |  -h, --help                  Show this help message
         |  -v, --version               Show version information
         |
         |Examples:
         |  onionc Hello.on
         |  onionc -d out -classpath lib/*.jar *.on
         |  java -cp "$$(onionc --print-classpath -d out Main.on)" Main""".stripMargin)
  }

  private def parseCommandLine(commandLine: Array[String]): Option[ParseSuccess] = {
    val result = commandLineParser.parse(commandLine)
    result match {
      case success: ParseSuccess => Some(success)
      case failure: ParseFailure =>
        printFailure(failure)
        None
    }
  }

  private def createConfig(result: ParseSuccess, verbose: Boolean): Option[CompilerConfig] = {
    val option: Map[String, CommandLineParam] = result.options.asScala.toMap
    val outputDirectory = option.get(OUTPUT).collect { case p: ValuedParam => p.value() }.getOrElse(DEFAULT_OUTPUT)
    configFrom(option, outputDirectory, verbose, emitDebugInfo = !option.get(NO_DEBUG_INFO).exists(_.isInstanceOf[NoValuedParam]))
  }
}
