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

/** The files a build keeps beside its output: the build state, its promotion, `onion.lock`, the classpath record. */
trait BuildRecords:
  def encodeState(state: BuildState): String
  /** [[BuildState.decode]]: the state, or a [[ProjectFailure]]. */
  def decodeState(text: String): BuildState
  def validatesOutputs(state: BuildState, classesRoot: Path): Boolean
  /** [[BuildOutputTransaction.promote]]: nothing, or a [[ProjectFailure]]. */
  def promote(paths: ProjectPaths, stagingRoot: Path, mover: PathMover): Unit
  /** The lock in `file`, or null when it is missing, unreadable or of another format. */
  def readLock(file: Path): DependencyLock.Locked
  /** Writes `locked` to `file`, or throws a [[ProjectFailure]]. */
  def writeLock(file: Path, locked: DependencyLock.Locked): Unit
  def lockKey(locked: DependencyLock.Locked): String
  /** Nothing when `resolved` is what `locked` records, else a [[ProjectFailure]] saying how it differs. */
  def verifyLock(locked: DependencyLock.Locked, resolved: ResolvedDependencies): Unit
  /** A file's SHA-256, or `unreadable`. */
  def sha256(file: Path): String
  /** The classpath recorded in `file` for exactly `locked`, or null. */
  def reuseClasspath(file: Path, locked: DependencyLock.Locked): ResolvedDependencies
  /** Records `resolved` for `locked` in `file`, or throws a [[ProjectFailure]]. */
  def writeClasspath(file: Path, locked: DependencyLock.Locked, resolved: ResolvedDependencies): Unit

/** `onion.toml`, read and checked. */
trait ManifestReader:
  /** [[ProjectManifest.load]]: the manifest, or a [[ProjectFailure]]. */
  def load(path: Path): ProjectManifest
  def validName(value: String): Boolean
  def validVersion(value: String): Boolean
  def validRepository(value: String): Boolean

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
  lazy val records: BuildRecords = load("OnionBuildRecords")
  lazy val manifest: ManifestReader = load("OnionManifest")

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

  def buildState(schemaVersion: Int, fingerprint: String, classes: JavaList[String], entryPoints: JavaList[EntryPoint]): BuildState =
    BuildState(schemaVersion, fingerprint, classes.asScala.toVector, entryPoints.asScala.toVector)
  def locked(dependencies: JavaList[String], repositories: JavaList[String], coordinates: JavaList[String],
             artifacts: JavaList[DependencyLock.LockedArtifact]): DependencyLock.Locked =
    DependencyLock.Locked(dependencies.asScala.toSeq, repositories.asScala.toSeq, coordinates.asScala.toSeq, artifacts.asScala.toSet)
  def artifacts(locked: DependencyLock.Locked): JavaList[DependencyLock.LockedArtifact] = locked.artifacts.toSeq.asJava
  def resolved(coordinates: JavaList[String], classpath: JavaList[Path]): ResolvedDependencies =
    ResolvedDependencies(coordinates.asScala.toSeq, classpath.asScala.toSeq)
  /** Where a class's file goes under an output directory, or null for an unsafe class name. */
  def classFile(className: String): Path = onion.tools.CompiledClassWriter.relativePath(className).toOption.orNull

  def validName(name: String): Boolean = ProjectManifest.validName(name)
  def manifest(name: String, version: String, path: Path, bytes: Array[Byte], dependencies: JavaList[Dependency],
               repositories: JavaList[String]): ProjectManifest =
    ProjectManifest(name, version, path, bytes, dependencies.asScala.toSeq, repositories.asScala.toSeq)
  def paths(root: Path): ProjectPaths =
    val target = root.resolve("target")
    val onionState = target.resolve(".onion")
    ProjectPaths(root, root.resolve("onion.toml"), target, target.resolve("classes"), onionState, onionState.resolve("build-state.json"))
