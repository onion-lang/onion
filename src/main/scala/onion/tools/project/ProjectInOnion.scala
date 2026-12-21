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
  /** [[CompilerIdentity.locations]]. */
  def locations(): JavaList[Path]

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

/** Running a built program and resolving dependencies. */
trait ProjectRunning:
  /** [[ProjectClassRunner.run]]. */
  def runClass(classPath: JavaList[Path], className: String, args: Array[String], parent: ClassLoader): ProgramResult
  /** A failure to restore or close after a run, kept with `current` (null when the run gave nothing). */
  def lifecycleFailure(current: ProgramResult, action: String, error: Throwable): ProgramResult
  /** [[DependencyResolver.resolve]]: the result, or a [[ProjectFailure]]; `progress` may be null. */
  def resolve(dependencies: JavaList[Dependency], repositories: JavaList[String], progress: java.io.PrintStream,
              forced: JavaList[Dependency]): ResolvedDependencies

/** [[ProjectBuilder.build]]: the build, or a [[ProjectFailure]]. */
trait ProjectBuilding:
  def build(host: BuilderHost, paths: ProjectPaths, manifest: ProjectManifest, layout: ProjectLayout,
            err: java.io.PrintStream): ProjectBuild

/** What a build needs from its [[ProjectBuilder]]: who is compiling, where output moves, and the resolver it was given. */
final class BuilderHost(val compilerIdentity: String, val javaFeature: Int, val mover: PathMover,
                        resolver: DependencyResolver.Resolution):
  /** The resolver's answer, or a [[ProjectFailure]]. */
  def resolve(dependencies: JavaList[Dependency], repositories: JavaList[String], err: java.io.PrintStream,
              forced: JavaList[Dependency]): ResolvedDependencies =
    resolver(dependencies.asScala.toSeq, repositories.asScala.toSeq, Some(err), forced.asScala.toSeq) match
      case Right(resolved) => resolved
      case Left(error) => throw ProjectFailure(error)

/** One compilation's outcome: whether it failed, its classes and parsed units (null when it kept none). */
final class CompiledProject(val hasErrors: Boolean, val classes: JavaList[onion.compiler.CompiledClass],
                            val units: JavaList[AST.CompilationUnit])

/** [[ProjectTestRunner.run]] over a backend, and the exit code a program's result means. */
trait ProjectTesting:
  def run(backend: ProjectTestBackend, build: ProjectBuild, out: java.io.PrintStream, err: java.io.PrintStream,
          verbose: Boolean): TestRunResult
  def exitCode(value: Object): Int

/** [[ProjectCommands]]: each command's exit code. `reportXml` may be null. */
trait ProjectCommandLine:
  def create(name: String, cwd: Path, out: java.io.PrintStream, err: java.io.PrintStream): Int
  def build(cwd: Path, verbose: Boolean, out: java.io.PrintStream, err: java.io.PrintStream): Int
  def run(cwd: Path, verbose: Boolean, args: Array[String], out: java.io.PrintStream, err: java.io.PrintStream): Int
  def test(cwd: Path, verbose: Boolean, out: java.io.PrintStream, err: java.io.PrintStream, reportXml: Path): Int
  def clean(cwd: Path, out: java.io.PrintStream, err: java.io.PrintStream): Int
  def doc(cwd: Path, args: Array[String], out: java.io.PrintStream, err: java.io.PrintStream): Int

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
  lazy val running: ProjectRunning = load("OnionProjectRunning")
  lazy val building: ProjectBuilding = load("OnionProjectBuilder")
  lazy val testing: ProjectTesting = load("OnionProjectTests")
  lazy val testBackend: ProjectTestBackend = load("OnionTestBackend")
  lazy val commands: ProjectCommandLine = load("OnionProjectCommands")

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
  /** As Scala's `NonFatal`. */
  def nonFatal(error: Throwable): Boolean = scala.util.control.NonFatal(error)

  /** Compiles `contents` (named by `names`) to `outputDirectory` with warnings on, printing the diagnostics to `diagnostics`. */
  def compileSources(classPath: JavaList[String], outputDirectory: String, names: JavaList[String],
                     contents: JavaList[Array[Byte]], diagnostics: java.io.PrintStream): CompiledProject =
    import java.nio.charset.StandardCharsets.UTF_8
    val config = onion.compiler.CompilerConfig(
      classPath = classPath.asScala.toSeq,
      superClass = "",
      encoding = UTF_8.name(),
      outputDirectory = outputDirectory,
      maxErrorReports = 10,
      verbose = false,
      warningLevel = onion.compiler.WarningLevel.On
    )
    val inputs = names.asScala.toSeq.zip(contents.asScala.toSeq).map { (name, bytes) =>
      new onion.compiler.StreamInputSource(
        () => java.io.InputStreamReader(java.io.ByteArrayInputStream(bytes), UTF_8),
        name
      )
    }
    val compiled = onion.compiler.OnionCompiler(config).compileDetailed(inputs)
    onion.compiler.diagnostics.DiagnosticRenderer.printDiagnostics(compiled.diagnostics, diagnostics)
    CompiledProject(compiled.hasErrors, compiled.classes.asJava, compiled.debugArtifacts.parsedUnits.map(_.asJava).orNull)

  /** Writes compiled classes where each says, or throws a [[ProjectFailure]] with the writer's message. */
  def writeClasses(classes: JavaList[onion.compiler.CompiledClass]): Unit =
    onion.tools.CompiledClassWriter.writeAll(classes.asScala.toSeq) match
      case Left(error) => throw ProjectFailure(ProjectError(error.message, error.cause))
      case Right(_) => ()

  def build(paths: ProjectPaths, manifest: ProjectManifest, layout: ProjectLayout, state: BuildState, cached: Boolean,
            dependencies: ResolvedDependencies): ProjectBuild =
    ProjectBuild(paths, manifest, layout, state, cached, dependencies)
  def productionSources(layout: ProjectLayout): JavaList[ProjectSource] = layout.productionSources.asJava

  /** The error's message, or null when there is none. */
  def messageOf(result: Either[ProjectError, ?]): String = result.left.toOption.map(_.message).orNull

  /** The value of a `Right`, or a [[ProjectFailure]] with the `Left`'s error. */
  def orFail[A](result: Either[ProjectError, A]): A = result match
    case Right(value) => value
    case Left(error) => throw ProjectFailure(error)
  def locate(cwd: Path): Either[ProjectError, ProjectPaths] = ProjectLocator.locate(cwd)
  def discover(paths: ProjectPaths): Either[ProjectError, ProjectLayout] = ProjectLayout.discover(paths)
  def newBuilder(): ProjectBuilder = ProjectBuilder()
  def generateDoc(args: Array[String]): Int = onion.tools.doc.OnionDoc.run(args)
  /** Writes a new project's file, refusing one that is already there. */
  def writeNewFile(path: Path, name: String): Unit =
    java.nio.file.Files.writeString(path, ProjectInOnion.files.scaffoldContents(path.getFileName.toString, name),
      java.nio.charset.StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW, java.nio.file.StandardOpenOption.WRITE)
  /** The loader a project's program runs under. */
  def runnerLoader(): ClassLoader = ProjectClassRunner.getClass.getClassLoader
  def systemTestBackend(): ProjectTestBackend = ProjectTestBackend.system

  def testRun(cases: JavaList[TestCaseResult]): TestRunResult = TestRunResult(cases.asScala.toVector)
  def testCase(source: String, passed: Boolean, stdout: String, stderr: String, failure: String, location: String,
               line: Int, lineText: String): TestCaseResult =
    TestCaseResult(source, passed, stdout, stderr, Option(failure), Option(location), Option(lineText).map(line -> _))
  /** The same case, failed with `failure`. */
  def failedCase(result: TestCaseResult, failure: String): TestCaseResult = result.copy(passed = false, failure = Some(failure))
  /** The same case, at `location` and, when `lineText` is not null, showing that line. */
  def located(result: TestCaseResult, location: String, line: Int, lineText: String): TestCaseResult =
    result.copy(location = Some(location), sourceLine = Option(lineText).map(line -> _))
  def sourceLineText(result: TestCaseResult): String = result.sourceLine.map(_._2).orNull
  def sourceLineNumber(result: TestCaseResult): Int = result.sourceLine.map(_._1).getOrElse(0)
  def firstUserFrame(error: Throwable): StackTraceElement = onion.tools.RuntimeErrorReporter.firstUserFrame(error)
  def sourceLine(path: Path, line: Int): String = onion.tools.RuntimeErrorReporter.sourceLine(path, line)
  def excerpt(line: Int, text: String): String = onion.tools.RuntimeErrorReporter.excerpt(line, text)
  def leftOrNull[A, B](result: Either[A, B]): A = result.left.toOption.getOrElse(null.asInstanceOf[A])
  def rightOf[A, B](result: Either[A, B]): B = result.toOption.get
  def testFailure(message: String, stderr: String): Either[ProjectTestFailure, PreparedProjectTest] =
    Left(ProjectTestFailure(message, stderr))
  def prepared(className: String, diagnostics: String): Either[ProjectTestFailure, PreparedProjectTest] =
    Right(PreparedProjectTest(className, diagnostics))
  def programValue(result: ProgramResult): Object = result.asInstanceOf[ProgramResult.Success].value.asInstanceOf[Object]

  def programSuccess(value: Any): ProgramResult = ProgramResult.Success(value)
  def programFailure(message: String, cause: Throwable): ProgramResult = ProgramResult.Failure(message, Option(cause))
  def isProgramFailure(result: ProgramResult): Boolean = result.isInstanceOf[ProgramResult.Failure]
  def programMessage(result: ProgramResult): String = result.asInstanceOf[ProgramResult.Failure].message
  def programCause(result: ProgramResult): Throwable = result.asInstanceOf[ProgramResult.Failure].cause.orNull
  def manifest(name: String, version: String, path: Path, bytes: Array[Byte], dependencies: JavaList[Dependency],
               repositories: JavaList[String]): ProjectManifest =
    ProjectManifest(name, version, path, bytes, dependencies.asScala.toSeq, repositories.asScala.toSeq)
  def paths(root: Path): ProjectPaths =
    val target = root.resolve("target")
    val onionState = target.resolve(".onion")
    ProjectPaths(root, root.resolve("onion.toml"), target, target.resolve("classes"), onionState, onionState.resolve("build-state.json"))
