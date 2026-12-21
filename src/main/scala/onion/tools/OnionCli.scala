package onion.tools

import java.io.PrintStream
import java.nio.file.Path
import java.nio.file.Paths

import onion.tools.project.ProjectCommands

private[tools] trait LegacyCommands:
  def script(args: Array[String]): Int
  def repl(args: Array[String]): Int

object OnionCli:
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
    dispatch.run(args, cwd, out, err, legacy, projects)

  /** The dispatch, written in Onion: `OnionCliDispatch` (src/main/onion-late/onion/tools/OnionShell.on). */
  private lazy val dispatch: CliDispatch =
    try Class.forName("onion.tools.OnionCliDispatch").getConstructor().newInstance().asInstanceOf[CliDispatch]
    catch
      case missing: ClassNotFoundException =>
        throw new IllegalStateException("internal error: this compiler was built without onion.tools.OnionCliDispatch", missing)

/** [[OnionCli]]'s dispatch, written in Onion. */
private[tools] trait CliDispatch:
  def run(args: Array[String], cwd: Path, out: PrintStream, err: PrintStream, legacy: LegacyCommands,
          projects: ProjectCommands): Int
