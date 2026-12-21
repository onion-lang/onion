package onion.tools.project

import java.nio.file.Path

/** A single `group:artifact = "version"` entry from the manifest's `[dependencies]`. */
final case class Dependency(group: String, artifact: String, version: String):
  /** The Maven coordinate, which is also what a resolver and a lock file want. */
  def render: String = s"$group:$artifact:$version"

/**
 * `onion.toml`. Reading and checking it is written in Onion: `OnionManifest`
 * (src/main/onion-late/onion/tools/project).
 */
final case class ProjectManifest(
  name: String,
  version: String,
  path: Path,
  bytes: Array[Byte],
  dependencies: Seq[Dependency] = Seq.empty,
  /**
   * Extra Maven repositories, searched in the order written and *in addition to* Maven
   * Central rather than instead of it. Unlike [[dependencies]] this is deliberately not
   * sorted: repository order is resolution precedence, so reordering it is a real change.
   */
  repositories: Seq[String] = Seq.empty
)

object ProjectManifest:
  def load(path: Path): Either[ProjectError, ProjectManifest] =
    ProjectInOnion.answer(ProjectInOnion.manifest.load(path))

  /** Only absolute `http`/`https`/`file` URLs. */
  private[tools] def validRepository(value: String): Boolean = ProjectInOnion.manifest.validRepository(value)

  private[project] def validName(value: String): Boolean = ProjectInOnion.manifest.validName(value)

  private[project] def validVersion(value: String): Boolean = ProjectInOnion.manifest.validVersion(value)
