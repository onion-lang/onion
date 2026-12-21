package onion.tools

import java.io.PrintStream
import java.nio.charset.{Charset, StandardCharsets}
import java.nio.file.{Files, Path, Paths}

import scala.jdk.CollectionConverters.*
import scala.util.control.NonFatal

import onion.tools.project.DependencyResolver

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
   * `onionc a.on b.on` uses): the union of their directives (see [[ScriptDirectives.parseAll]];
   * two versions of one module across files is an error, as it is within one), resolved and
   * cached exactly as a single script's are. Files that cannot be read add nothing.
   */
  def classpathForSources(files: Seq[String], encoding: String, progress: PrintStream): Either[String, Seq[String]] = {
    val sources = files.flatMap { file =>
      try Some(file -> new String(Files.readAllBytes(Paths.get(file)), charset(encoding)))
      catch { case NonFatal(_) => None }
    }
    ScriptDirectives.parseAll(sources) match {
      case Left(error) => Left(error)
      case Right(directives) if directives.isEmpty => Right(Seq.empty)
      case Right(directives) =>
        resolve(directives, cacheDirectory(), progress).left.map { message =>
          // Name the files that asked for something: they are where the fix goes.
          val declaring = sources.collect {
            case (file, text) if ScriptDirectives.parse(text).exists(!_.isEmpty) => file
          }
          s"${declaring.mkString(", ")}: error: $message"
        }
    }
  }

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
  ): Either[String, Seq[String]] = {
    val cacheFile = cacheFileFor(directives, cacheDir)
    cacheFile.flatMap(readCache) match {
      case Some(hit) => Right(hit)
      case None =>
        DependencyResolver.resolve(directives.dependencies, directives.repositories, progress) match {
          case Left(error) => Left(error.message)
          case Right(resolved) =>
            val jars = resolved.classpath.map(_.toAbsolutePath.toString)
            cacheFile.foreach(writeCache(_, jars))
            Right(jars)
        }
    }
  }

  /**
   * The cached classpath for `directives`, without resolving: None when there is no usable
   * entry. Reads one small file and checks that its jars exist, so a caller that must not
   * block on the network (the language server) can ask before deciding to resolve.
   */
  def cached(directives: ScriptDirectives.Directives, cacheDir: Option[Path]): Option[Seq[String]] =
    cacheFileFor(directives, cacheDir).flatMap(readCache)

  private def cacheFileFor(directives: ScriptDirectives.Directives, cacheDir: Option[Path]): Option[Path] =
    cacheDir.map(ScriptClasspathCache.file(_, cacheKey(directives)))

  /** The cache key: see [[ScriptClasspathCache.key]] (written in Onion, with the cache file format). */
  private[tools] def cacheKey(directives: ScriptDirectives.Directives): String =
    ScriptClasspathCache.key(directives.dependencies.map(_.render).asJava, directives.repositories.asJava)

  private def readCache(file: Path): Option[Seq[String]] =
    Option(ScriptClasspathCache.read(file)).map(_.asScala.toSeq)

  private def writeCache(file: Path, jars: Seq[String]): Unit =
    ScriptClasspathCache.write(file, jars.asJava)

  /**
   * Where Onion keeps caches: `-Donion.cache.dir`, else `$ONION_CACHE_DIR`, else the
   * platform's user cache directory (see [[ScriptClasspathCache.directory]]).
   */
  def cacheDirectory(): Option[Path] = Option(ScriptClasspathCache.directory())

  private def charset(name: String): Charset =
    try Charset.forName(name) catch { case NonFatal(_) => StandardCharsets.UTF_8 }
}
