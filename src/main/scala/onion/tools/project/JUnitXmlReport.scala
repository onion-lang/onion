package onion.tools.project

import java.io.IOException
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path}

/**
 * Writes a test run as JUnit XML.
 *
 * `onion test` printed `N tests, N passed, N failed` and returned an exit code, which
 * tells CI *that* something broke and never *what*. Every CI system on the JVM reads this
 * format, so producing it is what turns a red build into an annotated diff.
 *
 * The escaping is the part that has to be right rather than approximately right. A test's
 * captured output is arbitrary — it can contain `&`, `<`, a stray `]]>`, or a raw control
 * character from a program writing bytes — and an XML file the CI parser rejects is worse
 * than no file at all, because the failure then looks like a broken pipeline instead of a
 * failing test.
 */
object JUnitXmlReport:

  /** Writes the report, creating parent directories as needed. */
  def write(result: TestRunResult, path: Path, suiteName: String): Either[ProjectError, Unit] =
    try
      Option(path.getParent).foreach(Files.createDirectories(_))
      Files.writeString(path, render(result, suiteName), UTF_8)
      Right(())
    catch
      case error: IOException =>
        Left(ProjectError(s"Could not write the test report to $path: ${error.getMessage}", Some(error)))

  /** Written in Onion: `OnionProjectFiles.junitXml`. */
  private[project] def render(result: TestRunResult, suiteName: String): String =
    ProjectInOnion.files.junitXml(result, suiteName)
