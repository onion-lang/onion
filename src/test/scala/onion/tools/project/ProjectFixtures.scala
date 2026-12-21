package onion.tools.project

import java.io.PrintStream
import java.nio.file.Path
import scala.jdk.CollectionConverters.*

/** ScalaTest adapters for the Onion APIs. Keep collection and error conversions in tests. */
private[project] object ProjectFixtures:
  def attempt[A](operation: => A): Either[ProjectError, A] =
    try Right(operation)
    catch case failure: ProjectFailure => Left(failure.error)

  def locateProject(path: Path) = attempt(ProjectLocator.locate(path))
  def loadManifest(path: Path) = attempt(ProjectManifest.load(path))
  def discoverLayout(paths: ProjectPaths) = attempt(ProjectLayout.discover(paths))

  def makeBuilder(
    compilerIdentity: String = CompilerIdentity.current,
    javaFeature: Int = Runtime.version.feature,
    mover: PathMover = new SystemPathMover(),
    resolver: DependencyResolver = new OnionProjectRunning()
  ) = new ProjectBuilder(compilerIdentity, javaFeature, mover, resolver)

  def resolveDependencies(
    dependencies: Seq[Dependency],
    repositories: Seq[String] = Seq.empty,
    progress: Option[PrintStream] = None,
    forced: Seq[Dependency] = Seq.empty
  ) = attempt(new OnionProjectRunning().resolve(dependencies.asJava, repositories.asJava, progress.orNull, forced.asJava))

  def resolvedDependencies(coordinates: Seq[String], classpath: Seq[Path]) =
    new ResolvedDependencies(coordinates.asJava, classpath.asJava)

  def makeLock(dependencies: Seq[String], repositories: Seq[String], coordinates: Seq[String],
               artifacts: Set[DependencyLock.LockedArtifact]) =
    new DependencyLock.Locked(dependencies.asJava, repositories.asJava, coordinates.asJava, artifacts.asJava)

  def verifyLock(lock: DependencyLock.Locked, resolved: ResolvedDependencies) =
    attempt(new OnionBuildRecords().verifyLock(lock, resolved))

  def makeState(schemaVersion: Int, fingerprint: String, classes: Seq[String], entryPoints: Seq[EntryPoint]) =
    new BuildState(schemaVersion, fingerprint, classes.asJava, entryPoints.asJava)

  def compilerId(version: String, locations: Seq[Path], cacheDir: Option[Path]) =
    new OnionCompilerIdentity().compute(version, locations.asJava, cacheDir.orNull)
