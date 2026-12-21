package onion.tools.daemon

import onion.compiler.CompiledClass
import onion.tools.ScriptRunner

/**
 * What the compile daemon (written in Onion: `src/main/onion/onion/tools/daemon/`) runs for
 * a request: `onionc` and the compile half of `onion`. The daemon loads this class by name
 * and captures `System.out`/`System.err` around each call; Scala's `Console` is pointed at
 * the captured streams too, since it does not follow `System.setOut`.
 */
final class CompilerWork extends DaemonWork {
  def compile(args: Array[String]): Int =
    CompilerWork.withConsole(onion.tools.CompilerFrontend.runCommandLine(args))

  def compileScript(args: Array[String]): ScriptOutcome = CompilerWork.withConsole {
    val verbose = args.contains("--verbose")
    new ScriptRunner().prepare(args.filterNot(_ == "--verbose"), verbose) match {
      case Left(code) => ScriptOutcome(code, null)
      case Right(prepared) => ScriptOutcome(0, CompilerWork.bundle(prepared))
    }
  }
}

object CompilerWork {
  /** The classes a script compile produced, as they cross the daemon's socket. */
  def bundle(prepared: ScriptRunner.Prepared): ClassBundle =
    ClassBundle(
      prepared.scriptName,
      prepared.classPath.toArray,
      prepared.classes.map(c => BundledClass(c.className, c.outputPath, c.content)).toArray
    )

  /** What `onion` runs from a bundle the daemon sent back. */
  def prepared(bundle: ClassBundle, scriptArgs: Array[String]): ScriptRunner.Prepared =
    ScriptRunner.Prepared(
      bundle.scriptName,
      bundle.classPath.toSeq,
      bundle.classes.toSeq.map(c => CompiledClass(c.className, c.outputPath, c.content)),
      scriptArgs
    )

  private def withConsole[A](body: => A): A =
    Console.withOut(System.out) { Console.withErr(System.err) { body } }
}
