package onion.tools.project

import java.nio.file.Path

import scala.jdk.CollectionConverters.*

import onion.tools.OnionVersion
import onion.tools.ScriptClasspathCache

/**
 * What "the same compiler" means to the build cache.
 *
 * The version string alone is not enough: a locally built or upgraded jar often reports the
 * same version, and a change to a compiler resource (`onion/effect-table.txt`, the error
 * message bundles) changes what a build reports without changing any version at all. With
 * only the version in the fingerprint, `onion build` kept answering "(cached)" after such a
 * change, so new diagnostics and effect checks never ran until `onion clean`.
 *
 * The identity is therefore the version plus a digest of where the compiler was loaded from:
 *
 *  - a **jar** (the normal, installed case) contributes a SHA-256 of its bytes. Hashing a
 *    ~30 MB jar on every build would cost more than the cached build it guards, so the
 *    digest is cached under the user cache directory, keyed by the jar's absolute path,
 *    size and modification time, and recomputed only when one of those changes;
 *  - a **directory** of classes (running from sbt) contributes each file's relative path,
 *    size and modification time — cheap, and a recompile touches exactly those.
 *
 * Anything that cannot be read contributes nothing rather than failing the build; at worst
 * the identity degrades to the version string, which is what it was before.
 *
 * The digests and the locations are written in Onion: `OnionCompilerIdentity` (src/main/onion-late/onion/tools/project).
 */
object CompilerIdentity:

  /** This JVM's compiler. Computed once: the classes it describes cannot change under it. */
  lazy val current: String = compute(OnionVersion.value, locations(), Option(ScriptClasspathCache.directory()))

  /**
   * The identity of the compiler `version` loaded from `locations` (jars or class
   * directories), caching jar digests under `cacheDir` when there is one.
   */
  def compute(version: String, locations: Seq[Path], cacheDir: Option[Path]): String =
    ProjectInOnion.identity.compute(version, locations.asJava, cacheDir.orNull)

  /** Where the compiler and its runtime library were loaded from: jars or class directories. */
  private[project] def locations(): Seq[Path] = ProjectInOnion.identity.locations().asScala.toSeq

  /** The SHA-256 of a jar's bytes, through the (path, size, mtime)-keyed cache. */
  private[project] def jarDigest(jar: Path, cacheDir: Option[Path]): Option[String] =
    Some(ProjectInOnion.identity.jarDigest(jar, cacheDir.orNull))
