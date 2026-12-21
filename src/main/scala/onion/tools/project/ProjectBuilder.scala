package onion.tools.project

import java.io.PrintStream

final case class ProjectBuild(
  paths: ProjectPaths,
  manifest: ProjectManifest,
  layout: ProjectLayout,
  state: BuildState,
  cached: Boolean,
  /**
   * The jars this project compiled against; whatever runs its classes needs them too.
   * Deliberately not defaulted — a default let the fresh-build path construct a
   * `ProjectBuild` with no dependencies and still compile, which would have shipped a
   * runner classpath silently missing every jar.
   */
  dependencies: ResolvedDependencies
)

object ProjectBuilder:
  private[project] def requireParsedUnits(
    units: Option[Seq[onion.compiler.AST.CompilationUnit]]
  ): Either[ProjectError, Seq[onion.compiler.AST.CompilationUnit]] =
    units.filter(_.nonEmpty).toRight(ProjectError(
      "Internal project error: successful compilation returned no parsed source units"
    ))

/**
 * `onion build`: check the output paths, read the sources, resolve the dependencies (through
 * `onion.lock`), and either reuse the last build when its fingerprint matches or compile into
 * a staging directory and promote it. Written in Onion: `OnionProjectBuilder`
 * (src/main/onion-late/onion/tools/project).
 */
final class ProjectBuilder(
  /**
   * Which compiler is building: its version plus a digest of its jar or class directory
   * (see [[CompilerIdentity]]), so that a new compiler with the same version string — or a
   * changed compiler resource — invalidates the build cache. Injectable for tests.
   */
  compilerIdentity: String = CompilerIdentity.current,
  javaFeature: Int = Runtime.version.feature,
  mover: PathMover = PathMover.system,
  resolver: DependencyResolver.Resolution = DependencyResolver.resolve
):
  def build(
    paths: ProjectPaths,
    manifest: ProjectManifest,
    layout: ProjectLayout,
    err: PrintStream
  ): Either[ProjectError, ProjectBuild] =
    ProjectInOnion.answer(ProjectInOnion.building.build(
      BuilderHost(compilerIdentity, javaFeature, mover, resolver), paths, manifest, layout, err))
