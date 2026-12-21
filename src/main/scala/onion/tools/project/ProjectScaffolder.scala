package onion.tools.project

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * `onion new`: a project with `onion.toml`, `src/main.on` and `tests/main_test.on`.
 * Written in Onion: `OnionProjectFiles.scaffold` and `scaffoldContents`.
 */
object ProjectScaffolder:
  def create(parent: Path, name: String): Either[ProjectError, ProjectPaths] =
    create(parent, name, path => write(path, ProjectInOnion.files.scaffoldContents(path.getFileName.toString, name)))

  private[project] def create(parent: Path, name: String, writeFile: Path => Unit): Either[ProjectError, ProjectPaths] =
    ProjectInOnion.answer(ProjectInOnion.files.scaffold(parent, name, path => writeFile(path)))

  private def write(path: Path, contents: String): Unit =
    Files.writeString(path, contents, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
