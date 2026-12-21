package onion.tools.project

import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

private[project] trait PathMover:
  def move(source: Path, target: Path): Unit

private[project] object PathMover:
  val system: PathMover = new PathMover:
    override def move(source: Path, target: Path): Unit =
      try Files.move(source, target, ATOMIC_MOVE)
      catch
        case _: AtomicMoveNotSupportedException =>
          Files.move(source, target)

/**
 * Moves a staged build (`target/.onion/staging-*`) into `target/classes` and the build state,
 * backing up the old output and rolling back to it when a move fails. Every path is checked to
 * be a real, canonical one where it must be before anything moves.
 * Written in Onion: `OnionBuildRecords.promote` (src/main/onion-late/onion/tools/project).
 */
private[project] object BuildOutputTransaction:
  def promote(
    paths: ProjectPaths,
    stagingRoot: Path,
    mover: PathMover
  ): Either[ProjectError, Unit] =
    ProjectInOnion.answer(ProjectInOnion.records.promote(paths, stagingRoot, mover))
