package onion.compiler.backend.asm

import onion.compiler.TypedAST.{ActionStatement, NewClosure, RefLocal, SetLocal, Term}
import org.objectweb.asm.commons.GeneratorAdapter

/**
 * Writes the code of one method's terms and statements, by handing each node to the
 * emitter for its kind. The one written in Onion is
 * `src/main/onion-late/onion/compiler/backend/asm/OnionCodeVisitor.on`, a late source loaded
 * by name. [[CodeVisitors]] makes it.
 */
trait CodeVisitor {
  def visitTerm(term: Term): Unit
  def visitStatement(statement: ActionStatement): Unit
}

/** What the visitor written in Onion asks of the code generation that owns the method. */
trait VisitorHost {
  def emitRefLocal(gen: GeneratorAdapter, ref: RefLocal, localVars: LocalVarContext): Unit
  def emitSetLocal(gen: GeneratorAdapter, set: SetLocal, className: String, localVars: LocalVarContext): Unit
  def emitNewClosure(gen: GeneratorAdapter, closure: NewClosure, className: String, localVars: LocalVarContext): Unit
  /** A statement written with its own locals (a field initializer block's). */
  def emitStatement(gen: GeneratorAdapter, statement: ActionStatement, className: String, localVars: LocalVarContext): Unit
  /** The accessors and super-call targets the call emitter asks for, in the method `gen` writes. */
  def callHost(gen: GeneratorAdapter, localVars: LocalVarContext): CallHost
}

object CodeVisitors {
  private lazy val factory: java.lang.reflect.Method =
    try Class.forName("onion.compiler.backend.asm.OnionCodeVisitor").getMethod("create",
      classOf[GeneratorAdapter], classOf[String], classOf[LocalVarContext], classOf[VisitorHost])
    catch { case e: ClassNotFoundException => throw BackendLoader.missing(e) }

  /**
   * The visitor written in Onion for the method `gen` writes.
   */
  def inOnion(gen: GeneratorAdapter, className: String, localVars: LocalVarContext, host: VisitorHost): CodeVisitor =
    factory.invoke(null, gen, className, localVars, host).asInstanceOf[CodeVisitor]
}
