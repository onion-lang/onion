package onion.tools.project

import java.io.PrintStream
import java.nio.file.Path

final case class TestCaseResult(
  source: String,
  passed: Boolean,
  stdout: String,
  stderr: String,
  failure: Option[String],
  /**
   * Where a runtime failure happened in the user's own source (`tests/x_test.on:12`),
   * read off the first frame the user wrote -- for a failed `Assert::` call, the line
   * of that call (FRICTION F12). None when no frame carries a position.
   */
  location: Option[String] = None,
  /** The source line at [[location]], when the file could be read. */
  sourceLine: Option[(Int, String)] = None
)

final case class TestRunResult(cases: Vector[TestCaseResult]):
  def passed: Int = cases.count(_.passed)
  def failed: Int = cases.size - passed
  def successful: Boolean = failed == 0

private[project] final case class ProjectTestWorkspace(
  root: Path,
  classes: Path
)

private[project] final case class PreparedProjectTest(
  className: String,
  diagnostics: String
)

private[project] final case class ProjectTestFailure(
  message: String,
  stderr: String = ""
)

private[project] trait ProjectTestBackend:
  def createWorkspace(
    build: ProjectBuild,
    source: ProjectSource
  ): ProjectTestWorkspace

  def compile(
    build: ProjectBuild,
    source: ProjectSource,
    workspace: ProjectTestWorkspace
  ): Either[ProjectTestFailure, PreparedProjectTest]

  def invoke(
    build: ProjectBuild,
    workspace: ProjectTestWorkspace,
    prepared: PreparedProjectTest
  ): ProgramResult

  def cleanup(
    build: ProjectBuild,
    source: ProjectSource,
    workspace: ProjectTestWorkspace
  ): Unit

/** How `onion test` runs: written in Onion, `OnionTestBackend` (src/main/onion-late/onion/tools/project). */
private[project] object ProjectTestBackend:
  lazy val system: ProjectTestBackend = ProjectInOnion.testBackend

/**
 * `onion test`: each test source under `tests/` compiles and runs on its own, with its output captured.
 * Written in Onion: `OnionProjectTests` (src/main/onion-late/onion/tools/project).
 */
final class ProjectTestRunner private[project] (backend: ProjectTestBackend):
  def this() = this(ProjectTestBackend.system)

  def run(
    build: ProjectBuild,
    out: PrintStream,
    err: PrintStream,
    verbose: Boolean
  ): TestRunResult =
    ProjectInOnion.testing.run(backend, build, out, err, verbose)
