package onion.tools.project

import java.nio.file.Path

import onion.compiler.AST
import scala.jdk.CollectionConverters.*

/**
 * Which sources of a project can be run: a top-level `main`, `src/main.on` with a top-level
 * statement, or a source whose top level declares `tool`s and nothing else runs.
 * Written in Onion: `OnionEntryPoints` (src/main/onion-late/onion/tools/project).
 */
object EntryPointDiscovery:
  def discover(
    root: Path,
    units: Seq[AST.CompilationUnit]
  ): Either[ProjectError, Vector[EntryPoint]] =
    ProjectInOnion.answer(ProjectInOnion.entryPoints.discover(root, units.asJava).asScala.toVector)

  def testEntry(
    root: Path,
    unit: AST.CompilationUnit
  ): Either[ProjectError, EntryPoint] =
    ProjectInOnion.answer(ProjectInOnion.entryPoints.testEntry(root, unit))
