package onion.compiler.typing

import onion.compiler.*

/**
 * The history-write pass, as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionHistoryWrites.on`). [[HistoryWritePass]]
 * delegates here; the Onion code reads and writes the pass directly.
 */
trait HistoryWrites {
  /** [[HistoryWritePass]]'s analysis: report, or (with `report` false) collect what is left to the solver and the run. */
  def analyze(pass: HistoryWritePass, units: Array[AST.CompilationUnit], report: Boolean): Unit
}

object HistoryWrites {
  private lazy val chosen: HistoryWrites =
    try Class.forName("onion.compiler.typing.OnionHistoryWrites").getConstructor().newInstance().asInstanceOf[HistoryWrites]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the history-write pass written in Onion is not on the classpath", e) }

  /** The history-write pass, written in Onion (`OnionHistoryWrites.on`). */
  def inOnion: HistoryWrites = chosen
}
