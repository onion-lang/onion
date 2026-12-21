package onion.tools

import java.io.PrintStream
import java.nio.file.Path
import java.util.List as JavaList

import scala.jdk.CollectionConverters.*

import onion.tools.project.Dependency

/**
 * `//> using` directives: the Maven dependencies a single-file script declares for itself.
 *
 * {{{
 * //> using dep "org.apache.poi:poi-ooxml:5.5.1"
 * //> using repository "https://nexus.example.com/repository/maven-public"
 * }}}
 *
 * The syntax is scala-cli's, because that is where a JVM script author has already seen it.
 * A project states its dependencies in `onion.toml`; a script had no way to at all (only
 * `-classpath`), which meant a `tool` using a library could not be run as a script, and so
 * could not get `--help` or `--plan` there either.
 *
 * Directives are read only from the **leading comment block**: an optional `#!` line, then
 * blank lines, `//` line comments and `/* */` block comments, up to the first token of code.
 * That is the part of the file a reader scans for "what does this need", and it keeps the
 * scan from depending on the Onion lexer. Nothing in `//>` form is ever ignored:
 *
 *  - in the leading block, a `//>` line must be a well-formed, supported directive;
 *  - after it, a `//> using` line is an error saying it must move up, rather than a comment
 *    that silently does nothing.
 *
 * What a directive means, and the classpath the directives add, are written in Onion:
 * `OnionScriptDirectives` (src/main/onion-late/onion/tools/OnionScriptDirectives.on). This object
 * and [[ScriptDependencies]] are the entry points for their callers.
 */
object ScriptDirectives {

  /** Everything the directives declared. `repositories` keeps declaration order: it is precedence. */
  final case class Directives(dependencies: Seq[Dependency], repositories: Seq[String]) {
    def isEmpty: Boolean = dependencies.isEmpty
  }

  object Directives {
    val empty: Directives = Directives(Seq.empty, Seq.empty)
  }

  /** A directive that could not be accepted, at a 1-based line and column of the script. */
  final case class DirectiveError(line: Int, column: Int, message: String) {
    def render(file: String): String = s"$file:$line:$column: error: $message"
  }

  /** One script's directives; a second version of one module is an error. */
  def parse(text: String): Either[DirectiveError, Directives] =
    ScriptInOnion.parts.parse(text) match {
      case directives: Directives => Right(directives)
      case error: DirectiveError => Left(error)
      case other => throw new IllegalStateException(s"internal error: unexpected answer $other")
    }

  /**
   * The directives of several sources compiled together (`onionc a.on b.on`), as their union:
   * the dependencies of every file, each module once, and the repositories in the order the
   * files and their lines declare them. Two versions of one module are the same error they
   * are within one script, wherever the two declarations are.
   *
   * @param sources (file name, text) pairs, in command-line order
   * @return the merged directives, or the error rendered like a compiler diagnostic
   */
  def parseAll(sources: Seq[(String, String)]): Either[String, Directives] =
    ScriptInOnion.parts.parseAll(sources.map(_._1).asJava, sources.map(_._2).asJava) match {
      case directives: Directives => Right(directives)
      case error: String => Left(error)
      case other => throw new IllegalStateException(s"internal error: unexpected answer $other")
    }

  /**
   * The 1-based lines of the `//>` lines in the leading comment block, well-formed or not:
   * where an editor anchors a diagnostic about the directives as a whole (a resolution
   * failure, or directives that a project does not use).
   */
  def directiveLines(text: String): Seq[Int] =
    ScriptDirectiveScanner.directiveLines(text).asScala.map(_.intValue).toSeq
}

/** [[ScriptDirectives]], written in Onion: each answer is one of the two sides of an `Either`. */
trait ScriptDirectiveRules {
  /** A [[ScriptDirectives.Directives]], or a [[ScriptDirectives.DirectiveError]]. */
  def parse(text: String): AnyRef
  /** A [[ScriptDirectives.Directives]], or the error rendered as a `String`; `files` and `texts` have the same length. */
  def parseAll(files: JavaList[String], texts: JavaList[String]): AnyRef
}

/** [[ScriptDependencies]], written in Onion: each classpath is a `JavaList[String]`, an error a `String`. */
trait ScriptClasspaths {
  def classpathForSources(files: JavaList[String], encoding: String, progress: PrintStream): AnyRef
  /** `cacheDir` and `progress` may be null. */
  def resolve(directives: ScriptDirectives.Directives, cacheDir: Path, progress: PrintStream): AnyRef
  /** The cached classpath, or null; `cacheDir` may be null. */
  def cached(directives: ScriptDirectives.Directives, cacheDir: Path): JavaList[String]
  def cacheKey(directives: ScriptDirectives.Directives): String
}

/** The Onion class behind [[ScriptDirectives]] and [[ScriptDependencies]], loaded by name. */
private[tools] object ScriptInOnion {
  lazy val parts: ScriptDirectiveRules & ScriptClasspaths =
    try Class.forName("onion.tools.OnionScriptDirectives").getConstructor().newInstance()
      .asInstanceOf[ScriptDirectiveRules & ScriptClasspaths]
    catch {
      case missing: ClassNotFoundException =>
        throw new IllegalStateException("internal error: this compiler was built without onion.tools.OnionScriptDirectives", missing)
    }
}
