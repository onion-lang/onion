package onion.compiler.backend.asm

import onion.compiler.TypedAST._
import org.objectweb.asm.commons.GeneratorAdapter

/** Where an emitter written in Onion hands a statement back to the code generation that owns the method. */
trait StatementSink {
  def visit(statement: ActionStatement): Unit
}

/**
 * The bytecode of the statements that move control (`if`, loops, `break`, `return`,
 * `synchronized`, `try`), as code generation asks the emitter written in Onion for it
 * (`src/main/onion-late/onion/compiler/backend/asm/OnionControlFlow.on`, a late source
 * loaded by name). One instance serves one method: it holds the `finally` blocks a
 * `return` must still run.
 */
trait ControlFlow {
  def emitStatementBlock(node: StatementBlock): Unit
  def emitBreak(node: Break): Unit
  def emitContinue(node: Continue): Unit
  def emitExpressionActionStatement(node: ExpressionActionStatement): Unit
  def emitIfStatement(node: IfStatement): Unit
  def emitConditionalLoop(node: ConditionalLoop): Unit
  def emitReturn(node: Return): Unit
  def emitSynchronized(node: Synchronized): Unit
  def emitSynchronizedTerm(node: SynchronizedTerm): Unit
  def emitThrow(node: Throw): Unit
  def emitTry(node: Try): Unit
}

object ControlFlow {
  private val implementation: java.lang.reflect.Constructor[?] =
    if (System.getProperty("onion.controlflow", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.backend.asm.OnionControlFlow").getConstructor(
        classOf[GeneratorAdapter], classOf[LoopContext], classOf[LocalVarContext], classOf[TermSink], classOf[StatementSink])
      catch { case _: ClassNotFoundException => null }

  /**
   * An emitter written in Onion for the method `gen` writes; null in the build step that
   * compiles it, with `-Donion.controlflow=scala` and inside `StandIns.run`.
   */
  def create(gen: GeneratorAdapter, loops: LoopContext, localVars: LocalVarContext, terms: TermSink, statements: StatementSink): ControlFlow =
    if (implementation == null || onion.compiler.StandIns.forced) null
    else implementation.newInstance(gen, loops, localVars, terms, statements).asInstanceOf[ControlFlow]
}
