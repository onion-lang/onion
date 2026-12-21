package onion.tools.project

import java.io.PrintStream
import java.nio.file.Path

/**
 * `onion new`, `build`, `run`, `test`, `clean` and `doc` inside a project, each answering with
 * the exit code. Written in Onion: `OnionProjectCommands` (src/main/onion-late/onion/tools/project).
 * A class so the CLI can be handed another one in tests.
 */
class ProjectCommands:
  def create(name: String, cwd: Path, out: PrintStream, err: PrintStream): Int =
    ProjectInOnion.commands.create(name, cwd, out, err)

  def build(cwd: Path, verbose: Boolean, out: PrintStream, err: PrintStream): Int =
    ProjectInOnion.commands.build(cwd, verbose, out, err)

  def run(
    cwd: Path,
    verbose: Boolean,
    args: Array[String],
    out: PrintStream,
    err: PrintStream
  ): Int =
    ProjectInOnion.commands.run(cwd, verbose, args, out, err)

  /** @param reportXml where to write a JUnit XML report, if anywhere: the machine-readable half for CI. */
  def test(
    cwd: Path,
    verbose: Boolean,
    out: PrintStream,
    err: PrintStream,
    reportXml: Option[Path] = None
  ): Int =
    ProjectInOnion.commands.test(cwd, verbose, out, err, reportXml.orNull)

  def clean(cwd: Path, out: PrintStream, err: PrintStream): Int =
    ProjectInOnion.commands.clean(cwd, out, err)

  /** `onion doc [-d <dir>] [<source.on>...]`: with no files, the project's sources into `target/doc`. */
  def doc(cwd: Path, args: Array[String], out: PrintStream, err: PrintStream): Int =
    ProjectInOnion.commands.doc(cwd, args, out, err)

object ProjectCommands:
  /** 1 for a nonzero number, else 0. */
  private[project] def programExitCode(value: Any): Int =
    ProjectInOnion.testing.exitCode(value.asInstanceOf[Object])
