package onion.tools.project

import java.io.PrintStream
import java.nio.file.Path

import scala.jdk.CollectionConverters.*


/**
 * The outcome of resolving a manifest's `[dependencies]`.
 *
 * @param coordinates the whole transitive set as `group:artifact:version`, sorted. This is
 *                    what goes in the lock file and into the build fingerprint — the direct
 *                    dependencies alone are not enough, because a transitive version can
 *                    change without `onion.toml` changing a byte.
 * @param classpath   the jars, in resolution order.
 */
final case class ResolvedDependencies(coordinates: Seq[String], classpath: Seq[Path]):
  def isEmpty: Boolean = classpath.isEmpty

object ResolvedDependencies:
  val empty: ResolvedDependencies = ResolvedDependencies(Seq.empty, Seq.empty)

/**
 * Resolves Maven coordinates to a classpath, through coursier.
 *
 * Before this existed, `ProjectBuilder` compiled every project with an empty classpath and
 * `onion.toml` rejected any key outside `[package]`, so a project could not reference a
 * single third-party jar — while the README described Onion as a language that "runs on the
 * JVM and calls Java directly". Scripts could always take `-classpath`; projects could not.
 *
 * Resolution is not a compiler concern, so failures come back as `ProjectError` with
 * coursier's own message, which already names the coordinate it could not find.
 *
 * Written in Onion: `OnionProjectRunning.resolve` (src/main/onion-late/onion/tools/project).
 */
object DependencyResolver:

  /**
   * The shape of [[resolve]], so a caller that owns resolution (`ProjectBuilder`) can be
   * handed a different one — a test counting how often the network would have been asked.
   */
  type Resolution = (
    Seq[Dependency],
    Seq[String],
    Option[PrintStream],
    Seq[Dependency]
  ) => Either[ProjectError, ResolvedDependencies]

  /**
   * @param progress where to draw download progress. Fetching a driver jar for the first
   *                 time can take a while and silence looks like a hang, so this is on by
   *                 default; pass `None` when the caller owns the terminal (the LSP does).
   * @param forced   versions to impose on modules wherever they appear in the graph — the
   *                 lock's transitive set. They are forced rather than added as roots:
   *                 promoting a transitive to a direct dependency takes it out from under
   *                 the POM that manages its version (`<dependencyManagement>`, a parent
   *                 BOM), and resolution then answers a different question than the one the
   *                 lock recorded.
   */
  def resolve(
    dependencies: Seq[Dependency],
    repositories: Seq[String] = Seq.empty,
    progress: Option[PrintStream] = None,
    forced: Seq[Dependency] = Seq.empty
  ): Either[ProjectError, ResolvedDependencies] =
    if dependencies.isEmpty then Right(ResolvedDependencies.empty)
    else
      ProjectInOnion.answer(ProjectInOnion.running.resolve(dependencies.asJava, repositories.asJava, progress.orNull,
        forced.asJava))
