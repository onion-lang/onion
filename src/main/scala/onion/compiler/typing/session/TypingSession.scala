package onion.compiler.typing.session

import onion.compiler.{AST, CompilerConfig}
import onion.compiler.typing.TypeParamScope

trait UnitContexts:
  def activate(unit: AST.CompilationUnit): TypingUnitContext
  def currentContext: TypingUnitContext
  def contextFor(unit: AST.CompilationUnit): TypingUnitContext

final class TypingSession(
  val config: CompilerConfig,
  val global: TypingGlobalState,
  emptyTypeParams: TypeParamScope
):
  private val contexts = TypingSession.implementation.newInstance(emptyTypeParams).asInstanceOf[UnitContexts]
  export contexts.{activate, currentContext, contextFor}

object TypingSession:
  private lazy val implementation = SessionLoader.load("onion.compiler.typing.session.OnionUnitContexts")
    .getConstructor(classOf[TypeParamScope])
