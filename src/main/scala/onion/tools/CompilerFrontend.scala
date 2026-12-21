/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.tools

/**
 * `onionc`. It is written in Onion (`src/main/onion-late/onion/tools/OnionCompilerFrontend.on`);
 * these are the entry points the launchers, the daemon and the specs call, reached through
 * [[FrontEnds]] (docs/design/self-hosting-cli.md).
 *
 * @author Kota Mizushima
 */
object CompilerFrontend {
  val VERSION = OnionVersion.value

  def main(args: Array[String]): Unit = {
    ConsoleEncoding.install()
    val exitCode = FrontEnds.instance.compilerMain(args)
    if (exitCode != 0) System.exit(exitCode)
  }

  /** `main` without the exit: runs a complete `onionc` command line and returns its exit code. */
  def runCommandLine(args: Array[String]): Int = FrontEnds.instance.compilerCommandLine(args)
}

class CompilerFrontend {
  /** Compiles a command line (without `--verbose`, which `verbose` stands for). */
  def run(commandLine: Array[String], verbose: Boolean = false): Int =
    FrontEnds.instance.compilerRun(commandLine, verbose)

  /**
   * Resolves the `//> using` dependencies of the files on a command line before the daemon
   * compiles it: true when there are none or they resolved; false after printing the error.
   */
  private[tools] def prefetchDependencies(commandLine: Array[String]): Boolean =
    FrontEnds.instance.compilerPrefetch(commandLine)
}
