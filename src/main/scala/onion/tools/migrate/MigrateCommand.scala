package onion.tools.migrate

import java.io.PrintStream
import java.nio.file.Path

import onion.compiler.{CompilerConfig, OnionCompiler, StringInputSource}
import onion.tools.format.FormatCommand

/**
 * `onion migrate [--check] [-classpath <path>] <path>...`, written in Onion: the command is
 * `src/main/onion-late/onion/tools/migrate/OnionMigrateCommand.on` and its rewrite rules are
 * `OnionMigrationRules.on` there (late sources, loaded by name). `onion migrate` never runs
 * while the compiler builds its late sources, so nothing stands in for them.
 */
object MigrateCommand:
  def run(cwd: Path, args: Array[String], out: PrintStream, err: PrintStream): Int =
    tool.run(cwd, args, out, err)

  private lazy val tool: MigrateTool =
    try Class.forName("onion.tools.migrate.OnionMigrateCommand").getConstructor().newInstance().asInstanceOf[MigrateTool]
    catch
      case e: ClassNotFoundException =>
        throw new IllegalStateException("this compiler was built without onion migrate (onion.tools.migrate.OnionMigrateCommand)", e)

/** What the Onion command offers the CLI. */
trait MigrateTool:
  def run(cwd: Path, args: Array[String], out: PrintStream, err: PrintStream): Int

/** One compile error; `file` (the name it was compiled under) and `code` are null when it has none. */
final class CompileProblem(val file: String, val line: Int, val column: Int, val message: String, val code: String)

/** The errors of one compile, and whether it got as far as type checking. */
final class CompileOutcome(val problems: java.util.List[CompileProblem], val typed: Boolean)

/** What the Onion command asks of the compiler and of `onion fmt`. */
object MigrateGlue:
  private val TypingPhaseName = "Typing"

  /** `path`, or the `.on` files under it, as `onion fmt` walks them. */
  def expand(path: Path): java.util.List[Path] =
    scala.jdk.javaapi.CollectionConverters.asJava(FormatCommand.expand(path))

  /** Compiles `texts` together under `names` against `classpath`, writing and running nothing. */
  def check(names: java.util.List[String], texts: java.util.List[String], classpath: java.util.List[String], maxErrors: Int): CompileOutcome =
    val config = CompilerConfig(scala.jdk.javaapi.CollectionConverters.asScala(classpath).toSeq, null, "UTF-8", "", maxErrors,
      warningLevel = onion.compiler.WarningLevel.Off)
    try
      val inputs = (0 until names.size).map(i => StringInputSource(texts.get(i), names.get(i)))
      val result = new OnionCompiler(config).compileDetailed(inputs)
      val problems = result.allErrors.map { e =>
        val location = Option(e.location)
        new CompileProblem(e.sourceFile, location.fold(0)(_.line), location.fold(0)(_.column), e.message, e.errorCode.orNull)
      }
      new CompileOutcome(scala.jdk.javaapi.CollectionConverters.asJava(problems), result.timings.exists(_.name == TypingPhaseName))
    catch
      case error: (Exception | StackOverflowError) =>
        new CompileOutcome(java.util.List.of(new CompileProblem(null, 0, 0, s"the compiler failed: $error", null)), false)
