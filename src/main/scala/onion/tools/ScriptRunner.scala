/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.tools

import onion.compiler.CompiledClass

/**
 * `onion script.on`. It is written in Onion (`src/main/onion-late/onion/tools/OnionScriptRunner.on`);
 * these are the entry points the launchers, the daemon and the specs call, reached through
 * [[FrontEnds]] (docs/design/self-hosting-cli.md).
 *
 * @author Kota Mizushima
 */
object ScriptRunner {
  /** A compiled script, ready to run: what the compile daemon hands back to the caller. */
  final case class Prepared(scriptName: String, classPath: Seq[String], classes: Seq[CompiledClass], scriptArgs: Array[String])

  val VERSION = OnionVersion.value

  def main(args: Array[String]): Unit = {
    ConsoleEncoding.install()
    val exitCode = runMain(args)
    if (exitCode != 0) System.exit(exitCode)
  }

  /** `main` without the exit: runs a complete `onion` command line and returns its exit code. */
  def runMain(args: Array[String]): Int = FrontEnds.instance.scriptMain(args)
}

class ScriptRunner {
  /** Compiles and runs a command line (without `--verbose`, which `verbose` stands for). */
  def run(commandLine: Array[String], verbose: Boolean = false): Int =
    FrontEnds.instance.scriptRun(commandLine, verbose)

  /**
   * The compile half of `run`: what to run, or the exit code when there is nothing to run,
   * so the compile daemon can do this half in its own process and hand the classes back.
   */
  def prepare(commandLine: Array[String], verbose: Boolean = false): Either[Int, ScriptRunner.Prepared] =
    FrontEnds.instance.scriptPrepare(commandLine, verbose).toEither

  /** The run half of `run`: executes compiled classes in this process. */
  def execute(prepared: ScriptRunner.Prepared): Int =
    FrontEnds.instance.scriptExecute(prepared)
}
