package onion.tools.project

import java.nio.file.Path
import java.util.List as JavaList

import onion.compiler.AST

import scala.jdk.CollectionConverters.*

/**
 * The parts of `onion build`/`run`/`test` written in Onion: late sources under
 * `src/main/onion-late/onion/tools/project/`, loaded by name (docs/design/self-hosting-project.md).
 *
 * The Scala objects that answered before (`DependencyVersion`, `EntryPointDiscovery`, ...) stay as
 * thin entry points for their callers. They have no Scala stand-in: nothing here runs while the
 * build compiles the late sources. Every answer that can be absent is `null`, never an `Option`;
 * a failure the caller turns into a [[ProjectError]] is thrown as a [[ProjectFailure]].
 */
trait ProjectFiles:
  /** [[DependencyVersion.isExact]]. */
  def isExactVersion(version: String): Boolean
  /** [[BuildFingerprint.compute]], with the sources as two lists of the same length. */
  def fingerprint(manifestBytes: Array[Byte], relatives: JavaList[String], contents: JavaList[Array[Byte]],
                  compilerIdentity: String, javaFeature: Int, dependencyCoordinates: JavaList[String]): String
  /** The nearest directory from `start` up that holds `onion.toml`, or null. */
  def projectRoot(start: Path): Path
  /** The `.on` files under `directory` (only `*_test.on` when `testsOnly`), by relative path; throws IOException. */
  def sourceFiles(directory: Path, root: Path, testsOnly: Boolean): JavaList[ProjectSource]
  /** [[FileTree.delete]]. */
  def deleteTree(path: Path, trustedBoundary: Path): Unit
  /** [[ProjectTemporaryDirectory.create]]. */
  def temporaryDirectory(parent: Path, prefix: String, trustedBoundary: Path,
                         canonicalize: java.util.function.UnaryOperator[Path]): Path
  /** [[ProjectScaffolder.create]]: the new project's paths, or a [[ProjectFailure]]. */
  def scaffold(parent: Path, name: String, writeFile: java.util.function.Consumer[Path]): ProjectPaths
  /** The text a new project's file starts with: `onion.toml`, `main.on` or `main_test.on`. */
  def scaffoldContents(fileName: String, name: String): String
  /** [[JUnitXmlReport.render]]. */
  def junitXml(result: TestRunResult, suiteName: String): String

/** [[CompilerIdentity]]'s digests. */
trait CompilerIdentityParts:
  /** [[CompilerIdentity.compute]]; `cacheDir` may be null. */
  def compute(version: String, locations: JavaList[Path], cacheDir: Path): String
  /** [[CompilerIdentity.jarDigest]]; `cacheDir` may be null. Throws IOException when the jar cannot be read. */
  def jarDigest(jar: Path, cacheDir: Path): String

/** [[EntryPointDiscovery]]: both answers, or a [[ProjectFailure]]. */
trait EntryPoints:
  def discover(root: Path, units: JavaList[AST.CompilationUnit]): JavaList[EntryPoint]
  def testEntry(root: Path, unit: AST.CompilationUnit): EntryPoint

/** A failure the Onion code reports as a [[ProjectError]]. */
final class ProjectFailure(val error: ProjectError) extends RuntimeException(error.message, error.cause.orNull, false, false)

object ProjectInOnion:
  private def load[A](name: String): A =
    try Class.forName(s"onion.tools.project.$name").getConstructor().newInstance().asInstanceOf[A]
    catch
      case missing: ClassNotFoundException =>
        throw IllegalStateException(s"this compiler was built without its Onion class onion.tools.project.$name", missing)

  /** The parts written in Onion. */
  lazy val files: ProjectFiles = load("OnionProjectFiles")
  lazy val identity: CompilerIdentityParts = load("OnionCompilerIdentity")
  lazy val entryPoints: EntryPoints = load("OnionEntryPoints")

  /** Runs `body`, turning a [[ProjectFailure]] into a `Left`. */
  def answer[A](body: => A): Either[ProjectError, A] =
    try Right(body)
    catch case failure: ProjectFailure => Left(failure.error)

/** What the Onion code needs from Scala: views of Scala collections and options, and the failure it throws. */
object ProjectGlue:
  def failure(message: String): ProjectFailure = ProjectFailure(ProjectError(message))
  def failure(message: String, cause: Throwable): ProjectFailure = ProjectFailure(ProjectError(message, Option(cause)))

  def cases(result: TestRunResult): JavaList[TestCaseResult] = result.cases.asJava
  def failed(result: TestRunResult): Int = result.failed
  def orNull[A](option: Option[A]): A = if option.isDefined then option.get else null.asInstanceOf[A]
  def list[A](xs: Seq[A]): JavaList[A] = xs.asJava

  def validName(name: String): Boolean = ProjectManifest.validName(name)
  def paths(root: Path): ProjectPaths =
    val target = root.resolve("target")
    val onionState = target.resolve(".onion")
    ProjectPaths(root, root.resolve("onion.toml"), target, target.resolve("classes"), onionState, onionState.resolve("build-state.json"))
