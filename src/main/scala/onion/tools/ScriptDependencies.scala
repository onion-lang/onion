package onion.tools

import java.io.PrintStream
import java.nio.file.Path

import scala.jdk.CollectionConverters.*

/**
 * Turns a script's `//> using` directives (see [[ScriptDirectives]]) into classpath entries,
 * through the same [[DependencyResolver]] a project uses.
 *
 * A script has no lock file: the directives pin each direct dependency to an exact version,
 * but transitive versions are whatever resolution picks. A project (`onion.toml` plus
 * `onion.lock`) is the reproducible form.
 *
 * Resolution through coursier costs about a second even when every jar is already in its
 * cache, which is most of a small script's run time. So the resolved classpath is cached per
 * directive set, keyed by a hash of the sorted dependencies and the ordered repositories, in
 * `<cache dir>/script-deps/<hash>.classpath`, and reused as long as every jar it names still
 * exists. A cache that cannot be read or written only costs that second; it never fails a run.
 *
 * Written in Onion: `OnionScriptDirectives` (src/main/onion-late/onion/tools/OnionScriptDirectives.on).
 */
object ScriptDependencies {

  /**
   * The classpath entries a script's directives add, or the error to print (already rendered,
   * naming the script and the line). A script without directives, or one that cannot be read
   * (the compiler will report that), adds nothing.
   */
  def classpathFor(script: String, encoding: String, progress: PrintStream): Either[String, Seq[String]] =
    classpathForSources(Seq(script), encoding, progress)

  /**
   * The classpath entries the directives of several sources compiled together add (what
   * `onionc a.on b.on` uses): the union of their directives (see [[ScriptDirectives.parseAll]]),
   * resolved and cached exactly as a single script's are. Files that cannot be read add nothing.
   */
  def classpathForSources(files: Seq[String], encoding: String, progress: PrintStream): Either[String, Seq[String]] =
    answer(ScriptInOnion.parts.classpathForSources(files.asJava, encoding, progress))

  /** Resolves `directives`, through the cache under `cacheDir` when there is one. */
  def resolve(
    directives: ScriptDirectives.Directives,
    cacheDir: Option[Path],
    progress: PrintStream
  ): Either[String, Seq[String]] =
    resolve(directives, cacheDir, Some(progress))

  /**
   * [[resolve]], drawing download progress only when `progress` is given: the language
   * server passes None, because its stdout is the protocol and its stderr is a log.
   */
  def resolve(
    directives: ScriptDirectives.Directives,
    cacheDir: Option[Path],
    progress: Option[PrintStream]
  ): Either[String, Seq[String]] =
    answer(ScriptInOnion.parts.resolve(directives, cacheDir.orNull, progress.orNull))

  /**
   * The cached classpath for `directives`, without resolving: None when there is no usable
   * entry. Reads one small file and checks that its jars exist, so a caller that must not
   * block on the network (the language server) can ask before deciding to resolve.
   */
  def cached(directives: ScriptDirectives.Directives, cacheDir: Option[Path]): Option[Seq[String]] =
    Option(ScriptInOnion.parts.cached(directives, cacheDir.orNull)).map(_.asScala.toSeq)

  /** The cache key: see [[ScriptClasspathCache.key]] (written in Onion, with the cache file format). */
  private[tools] def cacheKey(directives: ScriptDirectives.Directives): String =
    ScriptInOnion.parts.cacheKey(directives)

  /**
   * Where Onion keeps caches: `-Donion.cache.dir`, else `$ONION_CACHE_DIR`, else the
   * platform's user cache directory (see [[ScriptClasspathCache.directory]]).
   */
  def cacheDirectory(): Option[Path] = Option(ScriptClasspathCache.directory())

  private def answer(result: AnyRef): Either[String, Seq[String]] = result match {
    case error: String => Left(error)
    case jars: java.util.List[?] => Right(jars.asScala.toSeq.map(_.toString))
    case other => throw new IllegalStateException(s"internal error: unexpected answer $other")
  }
}
