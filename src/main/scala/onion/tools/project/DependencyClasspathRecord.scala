package onion.tools.project

import java.nio.file.Path

/**
 * A machine-local record of the classpath a locked resolution produced, so the next build
 * can reuse it instead of asking coursier the same question again.
 *
 * Every `onion build`/`run`/`test` of a project with dependencies used to resolve, even
 * when `onion.lock` matched the manifest and every jar was already in the local cache:
 * about a second per command on a POI project, against a third of one without
 * dependencies. With a matching lock the answer is already known — the lock says which
 * artifacts, and this record says where they are on this machine.
 *
 * It lives in `target/.onion/` beside the build state, because it is neither portable nor
 * worth committing: it holds absolute paths into this machine's coursier cache.
 *
 * '''When the record is trusted.''' It is keyed by [[DependencyLock.Locked.key]], a digest
 * of the lock's contents, so an edited or replaced lock never reuses a classpath recorded
 * for a different one. It is used only if every recorded jar is still a regular file, and
 * the set of (file name, SHA-256) it records equals the lock's artifact set exactly. A
 * jar's recorded SHA-256 is re-used only while its size and modification time are the
 * ones recorded; if either moved, the jar is hashed again and must still agree with the
 * lock. Hashing every jar on every command would cost a noticeable share of what the fast
 * path saves (POI's thirteen jars are ~20 MB), and a same-size, same-mtime rewrite of a
 * file inside coursier's cache is not a failure the resolving path would catch either —
 * coursier does not re-verify a cached file before handing it back.
 *
 * Anything else — no record, an unreadable one, a different key, a missing or changed
 * jar — is a miss, and the build resolves as it would have without this file. A record
 * is a cache: it can only make a build faster, never make one succeed that would fail.
 *
 * Written in Onion: `OnionBuildRecords` (src/main/onion-late/onion/tools/project).
 */
object DependencyClasspathRecord:

  val FileName = "dependency-classpath.json"

  def path(paths: ProjectPaths): Path = paths.onionState.resolve(FileName)

  /** The classpath recorded for exactly this lock, if it is still what the lock says; `None` means resolve. */
  def reuse(file: Path, locked: DependencyLock.Locked): Option[ResolvedDependencies] =
    Option(ProjectInOnion.records.reuseClasspath(file, locked))

  /** Records `resolved` as the classpath for `locked`, written to a sibling and moved into place. */
  def write(
    file: Path,
    locked: DependencyLock.Locked,
    resolved: ResolvedDependencies
  ): Either[ProjectError, Unit] =
    ProjectInOnion.answer(ProjectInOnion.records.writeClasspath(file, locked, resolved))
