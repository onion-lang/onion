package onion.tools

import scala.jdk.CollectionConverters.*

import onion.compiler.CompiledClass

/**
 * The specs' view of [[OnionShell]] (written in Onion): the same calls, with the outcome as a
 * [[Shell.Result]] the specs can match on (`Shell.Success(42)`, `Shell.Failure(-1)`).
 */
class Shell(val classLoader: ClassLoader, val classpath: Seq[String]) {
  private val shell = new OnionShell(classLoader, classpath.asJava)

  def run(script: String, fileName: String, args: Array[String]): Shell.Result =
    Shell.result(shell.run(script, fileName, args, Console.err))

  /** Compile-only check: true if the script compiles with no errors (does NOT run it). */
  def compiles(script: String, fileName: String): Boolean = shell.compiles(script, fileName)

  def run(classes: Seq[CompiledClass], args: Array[String]): Shell.Result =
    Shell.result(shell.runClasses(classes.asJava, args))
}

object Shell {
  def apply(classpath: Seq[String]): Shell =
    new Shell(classOf[onion.compiler.OnionClassLoader].getClassLoader, classpath)

  sealed abstract class Result
  case class Success(value: Any) extends Result
  case class Failure(code: Int) extends Result

  private def result(outcome: ShellOutcome): Result =
    if (outcome.succeeded) Success(outcome.value) else Failure(outcome.code)
}
