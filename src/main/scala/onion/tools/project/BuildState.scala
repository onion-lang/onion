package onion.tools.project

import java.io.IOException
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path

final case class EntryPoint(
  className: String,
  source: String,
  line: Int,
  column: Int
)

final case class BuildState(
  schemaVersion: Int,
  fingerprint: String,
  classes: Vector[String],
  entryPoints: Vector[EntryPoint]
)

/**
 * `target/.onion/build-state.json`: the fingerprint of the last build, its classes and its entry
 * points. A state that is not exactly what [[encode]] writes is refused, not half-read.
 * Written in Onion: `OnionBuildRecords` (src/main/onion-late/onion/tools/project).
 */
object BuildState:
  def encode(state: BuildState): String = ProjectInOnion.records.encodeState(state)

  def decode(text: String): Either[ProjectError, BuildState] = ProjectInOnion.answer(ProjectInOnion.records.decodeState(text))

  def load(path: Path): Either[ProjectError, BuildState] =
    try decode(Files.readString(path, UTF_8))
    catch
      case error: IOException =>
        Left(ProjectError(s"Could not read build state $path: ${error.getMessage}", Some(error)))

  def write(path: Path, state: BuildState): Either[ProjectError, Unit] =
    try
      Files.writeString(path, encode(state), UTF_8)
      Right(())
    catch
      case error: IOException =>
        Left(ProjectError(s"Could not write build state $path: ${error.getMessage}", Some(error)))

  def validatesOutputs(state: BuildState, classesRoot: Path): Boolean =
    ProjectInOnion.records.validatesOutputs(state, classesRoot)
