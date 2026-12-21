package onion.tools.project

import java.nio.file.Path

/**
 * `onion.lock` — the exact artifacts a build resolved, so the next build gets the same ones.
 *
 * `[dependencies]` names direct dependencies at a version each, and that is not enough to
 * reproduce a build. A transitive dependency's version is chosen at resolution time, so two
 * builds of a byte-identical `onion.toml` can compile against different jars — a new
 * transitive release is all it takes. The failure that produces is the worst kind: it
 * appears on one machine, cannot be reproduced on another, and nothing in the project
 * changed.
 *
 * The lock records two things, and deliberately keeps them apart:
 *
 *   - the '''whole transitive coordinate set''', whose versions a later build ''forces'' while
 *     resolving the manifest's own dependencies, so every version is pinned including the
 *     ones nobody wrote down. They are forced, not resolved as a flat list of roots: a flat
 *     list takes each transitive out from under the POM that manages its version, and the
 *     answer changes (anthropic-java's `<dependencyManagement>` holds kotlin-reflect at
 *     1.9.0, while the flattened graph lets jackson-module-kotlin pull it to 1.9.25);
 *   - a SHA-256 per artifact '''file''', compared as a set before anything is compiled.
 *
 * They are separate because coursier's result exposes resolved coordinates and downloaded
 * files as two lists with no stated correspondence — the coordinates arrive sorted and the
 * files in resolution order. Zipping them looks obvious, produces a plausible-looking lock
 * file, and pairs the wrong hash with the wrong coordinate; the mismatch then surfaces as a
 * spurious integrity failure on a perfectly good build. Comparing sets needs no
 * correspondence at all, and tolerates two artifacts sharing a file name.
 *
 * A hash mismatch is a hard failure rather than a warning. The bytes behind a published
 * version are supposed to be immutable, and a repository that serves different ones is
 * either broken or hostile — neither is something to compile against.
 *
 * The lock is keyed to the manifest input that produced it. Change a version in
 * `onion.toml`, or add a repository, and the lock no longer applies: it is discarded and
 * rewritten rather than half-honoured, because a lock that answers a different question is
 * not an answer.
 *
 * Reading, writing and verifying the lock are written in Onion: `OnionBuildRecords`
 * (src/main/onion-late/onion/tools/project).
 *
 * '''This is not an offline mode.''' coursier's embedding API (`coursierapi.Cache`) exposes
 * a location, a thread pool and a logger, and no cache policy whatsoever, so there is no
 * honest way to promise a build that never reaches the network. What the lock gives is the
 * same answer every time, not the absence of the question.
 */
object DependencyLock:

  val FileName = "onion.lock"

  /**
   * @param dependencies the direct dependencies this lock was resolved from, sorted
   * @param repositories the repositories in the order they were searched
   * @param coordinates  the whole transitive set, sorted — the versions a later build forces
   * @param artifacts    a SHA-256 per artifact file name, compared as a set
   */
  final case class Locked(
    dependencies: Seq[String],
    repositories: Seq[String],
    coordinates: Seq[String],
    artifacts: Set[LockedArtifact]
  ):
    /** Whether this lock answers the question the manifest is asking. */
    def matches(manifest: ProjectManifest): Boolean =
      dependencies == inputOf(manifest) && repositories == manifest.repositories

    /**
     * A digest of everything this lock says, and nothing about how the file spells it —
     * a comment or a reordered artifact table does not change it. It keys the
     * machine-local classpath record ([[DependencyClasspathRecord]]), so an edited lock
     * never reuses a classpath recorded for a different one.
     */
    lazy val key: String = ProjectInOnion.records.lockKey(this)

  final case class LockedArtifact(file: String, sha256: String)

  def path(paths: ProjectPaths): Path = paths.root.resolve(FileName)

  private def inputOf(manifest: ProjectManifest): Seq[String] =
    manifest.dependencies.map(d => s"${d.group}:${d.artifact}:${d.version}").sorted

  /**
   * The lock, if there is one that can be read. A lock that is missing, unreadable, or
   * written by a newer Onion is simply absent, and the build re-resolves and rewrites it.
   * A lock that is present and disagrees is [[verify]]'s job.
   */
  def read(paths: ProjectPaths): Option[Locked] = read(path(paths))

  private[project] def read(file: Path): Option[Locked] = Option(ProjectInOnion.records.readLock(file))

  def write(
    paths: ProjectPaths,
    manifest: ProjectManifest,
    resolved: ResolvedDependencies
  ): Either[ProjectError, Unit] =
    write(
      path(paths),
      Locked(
        dependencies = inputOf(manifest),
        repositories = manifest.repositories,
        coordinates = resolved.coordinates,
        artifacts = resolved.classpath.map(file => LockedArtifact(file.getFileName.toString, sha256(file))).toSet))

  private[project] def write(file: Path, locked: Locked): Either[ProjectError, Unit] =
    ProjectInOnion.answer(ProjectInOnion.records.writeLock(file, locked))

  /**
   * Compares what was just resolved against what the lock recorded. The same file name with
   * other bytes (the repository changed a published version) and another set of files (the
   * manifest resolves differently now) are worded apart.
   */
  def verify(locked: Locked, resolved: ResolvedDependencies): Either[ProjectError, Unit] =
    ProjectInOnion.answer(ProjectInOnion.records.verifyLock(locked, resolved))

  /** A file's SHA-256; `unreadable` when it cannot be read, which is not a checksum mismatch. */
  private[project] def sha256(file: Path): String = ProjectInOnion.records.sha256(file)
