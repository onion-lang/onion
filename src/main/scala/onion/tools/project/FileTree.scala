package onion.tools.project

import java.nio.file.Path

/**
 * Deleting a tree, and making a temporary directory, inside a trusted boundary: a path outside
 * it, a boundary that is not a real canonical directory, or a symbolic-link ancestor is refused
 * with an `IOException`. Written in Onion: `OnionProjectFiles.deleteTree`.
 */
private[project] object FileTree:
  def delete(path: Path, trustedBoundary: Path): Unit = ProjectInOnion.files.deleteTree(path, trustedBoundary)

/** Written in Onion: `OnionProjectFiles.temporaryDirectory`. */
private[project] object ProjectTemporaryDirectory:
  def create(
    parent: Path,
    prefix: String,
    trustedBoundary: Path
  ): Path =
    create(parent, prefix, trustedBoundary, _.toRealPath())

  private[project] def create(
    parent: Path,
    prefix: String,
    trustedBoundary: Path,
    canonicalize: Path => Path
  ): Path =
    ProjectInOnion.files.temporaryDirectory(parent, prefix, trustedBoundary, path => canonicalize(path))
