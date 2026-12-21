package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Classes
import onion.compiler.typing.session.TypingUnitContext

/**
 * The duplication pass as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionDuplicationPass.on`).
 * [[Typing]] runs it; the Onion class is required.
 */
trait DuplicationPass {
  def run(typing: Typing, unitContext: TypingUnitContext): Unit
}

object DuplicationPass {
  private lazy val chosen: DuplicationPass =
    try Class.forName("onion.compiler.typing.OnionDuplicationPass").getConstructor().newInstance().asInstanceOf[DuplicationPass]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: OnionDuplicationPass, written in Onion, is not on the classpath", e) }

  /** The version written in Onion (`OnionDuplicationPass.on`); the compiler has no other. */
  def inOnion: DuplicationPass = chosen
}
