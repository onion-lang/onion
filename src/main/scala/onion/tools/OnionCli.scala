package onion.tools

import java.io.PrintStream
import java.nio.file.Path
import java.nio.file.Paths

import onion.tools.project.ProjectCommands

private[tools] trait LegacyCommands:
  def script(args: Array[String]): Int
  def repl(args: Array[String]): Int

object OnionCli:
  /** The usage text: see [[OnionCliArguments]] (written in Onion), which also checks each subcommand's arguments. */
  private def Usage: String = OnionCliArguments.usage()

  def main(args: Array[String]): Unit =
    ConsoleEncoding.install()
    val exitCode = run(args, Paths.get("").toAbsolutePath, System.out, System.err)
    if exitCode != 0 then System.exit(exitCode)

  def run(
    args: Array[String],
    cwd: Path,
    out: PrintStream,
    err: PrintStream
  ): Int =
    val legacy = new LegacyCommands:
      override def script(args: Array[String]): Int =
        ScriptRunner.runMain(args)

      override def repl(args: Array[String]): Int =
        // The REPL is written in Onion (a late source), so it is reached by name.
        Class.forName("onion.tools.Repl").getMethod("main", classOf[Array[String]]).invoke(null, args)
        0

    run(args, cwd, out, err, legacy, ProjectCommands())

  private[tools] def run(
    args: Array[String],
    cwd: Path,
    out: PrintStream,
    err: PrintStream,
    legacy: LegacyCommands,
    projects: ProjectCommands
  ): Int =
    args.headOption match
      case None =>
        err.print(Usage)
        err.println()
        err.println(onion.compiler.toolbox.Message("cli.firstStep"))
        2
      case Some("new") =>
        val name = OnionCliArguments.projectName(args.drop(1))
        if name != null then projects.create(name, cwd, out, err)
        else usageError("new expects exactly one project name", err)
      case Some("build") =>
        val verbose = OnionCliArguments.optionalVerbose(args.drop(1))
        if verbose != null then projects.build(cwd, verbose.booleanValue, out, err)
        else usageError("build accepts only --verbose", err)
      case Some("run") =>
        val run = OnionCliArguments.run(args.drop(1))
        if run != null then projects.run(cwd, run.verbose, run.programArgs, out, err)
        else usageError("run arguments must follow --", err)
      case Some("test") =>
        val test = OnionCliArguments.test(args.drop(1))
        if test != null then projects.test(cwd, test.verbose, out, err, Option(test.report))
        else usageError("test accepts only --verbose and --report-xml <path>", err)
      case Some("clean") =>
        if args.length == 1 then projects.clean(cwd, out, err)
        else usageError("clean does not accept arguments", err)
      case Some("doc") =>
        projects.doc(cwd, args.drop(1), out, err)
      case Some("fmt") =>
        onion.tools.format.FormatCommand.run(cwd, args.drop(1), out, err)
      case Some("migrate") =>
        onion.tools.migrate.MigrateCommand.run(cwd, args.drop(1), out, err)
      case Some("repl") =>
        legacy.repl(args.drop(1))
      case Some(_) =>
        legacy.script(args)

  private def usageError(message: String, err: PrintStream): Int =
    OnionCliArguments.usageError(message, err)
