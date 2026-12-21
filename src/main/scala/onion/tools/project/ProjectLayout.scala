package onion.tools.project

import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path

import scala.jdk.CollectionConverters.*

final case class ProjectSource(path: Path, relative: String)

final case class ProjectLayout(
  productionSources: Vector[ProjectSource],
  testSources: Vector[ProjectSource]
)

object ProjectLayout:
  def discover(paths: ProjectPaths): Either[ProjectError, ProjectLayout] =
    try
      for
        productionSources <- sourceFiles(paths.root.resolve("src"), paths.root, testsOnly = false)
        testSources <- sourceFiles(paths.root.resolve("tests"), paths.root, testsOnly = true)
      yield ProjectLayout(productionSources, testSources)
    catch
      case error: IOException => Left(ProjectError(s"Could not discover project sources: ${error.getMessage}", Some(error)))

  /** Written in Onion: `OnionProjectFiles.sourceFiles` (regular `.on` files, `*_test.on` under `tests/`, by relative path). */
  private def sourceFiles(directory: Path, root: Path, testsOnly: Boolean): Either[ProjectError, Vector[ProjectSource]] =
    if !Files.isDirectory(directory, NOFOLLOW_LINKS) then Right(Vector.empty)
    else
      try Right(ProjectInOnion.files.sourceFiles(directory, root, testsOnly).asScala.toVector)
      catch
        case error: IOException => Left(ProjectError(s"Could not discover sources in $directory: ${error.getMessage}", Some(error)))
