package onion.tools

import java.nio.file.Path

import onion.compiler.CompiledClass
import scala.jdk.CollectionConverters.*

final case class CompiledClassWriteError(
  message: String,
  cause: Option[Throwable] = None
)

/**
 * The Scala face of [[CompiledClassFiles]] (written in Onion): takes the compiler's
 * `CompiledClass` values and answers with `Either`. The planning, the no-symlink writes and
 * the cleanup after a failure are all in `CompiledClassFiles.on`.
 */
object CompiledClassWriter:
  def relativePath(className: String): Either[CompiledClassWriteError, Path] =
    val result = CompiledClassFiles.relativePath(className)
    if result.error != null then Left(convert(result.error)) else Right(result.path)

  def writeAll(
    binaries: Seq[CompiledClass]
  ): Either[CompiledClassWriteError, Vector[Path]] =
    val entries = binaries.map(b => new ClassFileEntry(b.className, b.outputPath, b.content))
    val result = CompiledClassFiles.writeAll(entries.asJava)
    if result.error != null then Left(convert(result.error))
    else Right(result.paths.asScala.toVector)

  private def convert(error: ClassFileWriteError): CompiledClassWriteError =
    CompiledClassWriteError(error.message, Option(error.cause))
