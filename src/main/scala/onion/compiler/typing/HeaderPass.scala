package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Message
import onion.compiler.typing.session.{NameResolutionContext, TypingUnitContext}

import scala.jdk.CollectionConverters.*

/**
 * The header pass as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionHeaderPass.on`). [[Typing]] calls it;
 * the Onion class is required.
 */
trait HeaderPass {
  def run(typing: Typing, unitContext: TypingUnitContext): Unit
  def checkImports(typing: Typing, unitContext: TypingUnitContext): Unit
  def collectStaticImports(typing: Typing, unitContext: TypingUnitContext): StaticImportList
}

object HeaderPass {
  private lazy val chosen: HeaderPass =
    try Class.forName("onion.compiler.typing.OnionHeaderPass").getConstructor().newInstance().asInstanceOf[HeaderPass]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: OnionHeaderPass, written in Onion, is not on the classpath", e) }

  /** The version written in Onion (`OnionHeaderPass.on`); the compiler has no other. */
  def inOnion: HeaderPass = chosen
}
