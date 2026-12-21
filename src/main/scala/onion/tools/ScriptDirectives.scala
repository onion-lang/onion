package onion.tools

import scala.util.boundary
import scala.util.boundary.break
import scala.jdk.CollectionConverters.*

import onion.tools.project.{Dependency, DependencyVersion, ProjectManifest}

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

  /** A `using dep` value with the 1-based position it was written at. */
  private final case class Declared(dependency: Dependency, line: Int, column: Int)

  /**
   * One file's directives, every check applied except the one between declarations (two
   * versions of a module), which [[parse]] and [[parseAll]] apply over their own scope.
   * Where directives may stand and how a line splits is [[ScriptDirectiveScanner]]'s (in
   * Onion); what a value means is checked here, in file order, before the scanner's problem.
   */
  private def scan(text: String): Either[DirectiveError, (Seq[Declared], Seq[String])] = boundary {
    val scanned = ScriptDirectiveScanner.scan(text)
    val dependencies = scala.collection.mutable.ArrayBuffer[Declared]()
    val repositories = scala.collection.mutable.ArrayBuffer[String]()

    scanned.directives.forEach { directive =>
      val line = directive.line
      directive.values.forEach { value =>
        if (ScriptDirectiveScanner.dependencyKey(directive.key)) {
          parseDependency(value.text) match {
            case Left(message) => break(Left(DirectiveError(line, value.column, message)))
            case Right(dependency) => dependencies += Declared(dependency, line, value.column)
          }
        } else {
          if (!ProjectManifest.validRepository(value.text))
            break(Left(DirectiveError(line, value.column,
              s"Invalid repository URL: ${value.text} (expected an absolute http, https or file URL)")))
          if (!repositories.contains(value.text)) repositories += value.text
        }
      }
    }

    val problem = scanned.problem
    if (problem != null) Left(DirectiveError(problem.line, problem.column, problem.message))
    else Right((dependencies.toSeq, repositories.toSeq))
  }

  def parse(text: String): Either[DirectiveError, Directives] =
    scan(text).flatMap { case (declared, repositories) =>
      // A second version of the same module is a contradiction, not a preference; say so
      // rather than letting the resolver pick one.
      firstConflict(declared.map(("", _))) match {
        case Some((_, previous, _, conflicting)) =>
          Left(DirectiveError(conflicting.line, conflicting.column, declaredTwice(previous, conflicting.dependency)))
        case None => Right(Directives(distinctModules(declared), repositories))
      }
    }

  /**
   * The directives of several sources compiled together (`onionc a.on b.on`), as their union:
   * the dependencies of every file, each module once, and the repositories in the order the
   * files and their lines declare them. Two versions of one module are the same error they
   * are within one script, wherever the two declarations are; the error names the second
   * declaration's file and position (and the first's file, when it is another one).
   *
   * @param sources (file name, text) pairs, in command-line order
   * @return the merged directives, or the error rendered like a compiler diagnostic
   */
  def parseAll(sources: Seq[(String, String)]): Either[String, Directives] = boundary {
    val declared = scala.collection.mutable.ArrayBuffer[(String, Declared)]()
    val repositories = scala.collection.mutable.ArrayBuffer[String]()
    for ((file, text) <- sources) {
      scan(text) match {
        case Left(error) => break(Left(error.render(file)))
        case Right((fileDeclared, fileRepositories)) =>
          declared ++= fileDeclared.map((file, _))
          fileRepositories.foreach(r => if (!repositories.contains(r)) repositories += r)
      }
    }
    firstConflict(declared.toSeq) match {
      case Some((previousFile, previous, file, conflicting)) =>
        val message =
          if (previousFile == file) declaredTwice(previous, conflicting.dependency)
          else s"${conflicting.dependency.group}:${conflicting.dependency.artifact} is declared at " +
            s"${previous.version} in $previousFile and at ${conflicting.dependency.version} here"
        Left(DirectiveError(conflicting.line, conflicting.column, message).render(file))
      case None => Right(Directives(distinctModules(declared.map(_._2).toSeq), repositories.toSeq))
    }
  }

  /**
   * The 1-based lines of the `//>` lines in the leading comment block, well-formed or not:
   * where an editor anchors a diagnostic about the directives as a whole (a resolution
   * failure, or directives that a project does not use).
   */
  def directiveLines(text: String): Seq[Int] =
    ScriptDirectiveScanner.directiveLines(text).asScala.map(_.intValue).toSeq

  private def declaredTwice(previous: Dependency, dependency: Dependency): String =
    s"${dependency.group}:${dependency.artifact} is declared twice, at ${previous.version} and ${dependency.version}"

  /** The first declaration naming a module already declared at another version, with that earlier one. */
  private def firstConflict(declared: Seq[(String, Declared)]): Option[(String, Dependency, String, Declared)] = {
    val byModule = scala.collection.mutable.HashMap[(String, String), (String, Dependency)]()
    declared.iterator.flatMap { case (file, d) =>
      val module = (d.dependency.group, d.dependency.artifact)
      byModule.get(module) match {
        case Some((previousFile, previous)) if previous.version != d.dependency.version =>
          Some((previousFile, previous, file, d))
        case Some(_) => None
        case None =>
          byModule(module) = (file, d.dependency)
          None
      }
    }.nextOption()
  }

  /** Each module once, in first-declaration order (callers have ruled out conflicts). */
  private def distinctModules(declared: Seq[Declared]): Seq[Dependency] =
    declared.map(_.dependency).distinctBy(d => (d.group, d.artifact))

  /** `group:artifact:version`, with an exact version. */
  private[tools] def parseDependency(value: String): Either[String, Dependency] = {
    if (value.contains("::"))
      Left(s"Invalid dependency coordinate: $value (`::` is scala-cli's Scala cross-version form; " +
        "an Onion script names the full artifact, e.g. \"org.example:lib_3:1.0.0\")")
    else value.split(":", -1) match {
      case Array(group, artifact, version) if group.nonEmpty && artifact.nonEmpty && version.nonEmpty =>
        if (exactVersion(version)) Right(Dependency(group, artifact, version))
        else Left(s"Dependency version must be exact: $value (no ranges, no `latest`, no `+`)")
      case _ =>
        Left(s"Invalid dependency coordinate: $value (expected \"group:artifact:version\")")
    }
  }

  /** The rule `onion.toml` applies too: see [[onion.tools.project.DependencyVersion]]. */
  private[tools] def exactVersion(version: String): Boolean =
    DependencyVersion.isExact(version)
}
