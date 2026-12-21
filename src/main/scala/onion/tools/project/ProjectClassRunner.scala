package onion.tools.project

import java.nio.file.Path

import scala.jdk.CollectionConverters.*

sealed trait ProgramResult

object ProgramResult:
  final case class Success(value: Any) extends ProgramResult
  final case class Failure(
    message: String,
    cause: Option[Throwable]
  ) extends ProgramResult

/**
 * Runs a built program's `main(String[])` in its own class loader. Written in Onion:
 * `OnionProjectRunning.runClass` (src/main/onion-late/onion/tools/project).
 */
object ProjectClassRunner:
  def run(
    classPath: Vector[Path],
    className: String,
    args: Array[String]
  ): ProgramResult =
    run(
      classPath,
      className,
      args,
      ProjectClassRunner.getClass.getClassLoader
    )

  private[project] def run(
    classPath: Vector[Path],
    className: String,
    args: Array[String],
    parent: ClassLoader
  ): ProgramResult =
    ProjectInOnion.running.runClass(classPath.asJava, className, args, parent)

  private[project] def withLifecycleFailure(
    current: Option[ProgramResult],
    action: String,
    error: Throwable
  ): Option[ProgramResult] =
    Some(ProjectInOnion.running.lifecycleFailure(current.orNull, action, error))
