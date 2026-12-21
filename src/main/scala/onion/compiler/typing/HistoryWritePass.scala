package onion.compiler.typing

import onion.compiler.{AST, ASTWalk, SemanticError, Typing}
import onion.compiler.contracts.HistoryProver

/**
 * Pass 7 of typing (RFC #2557, design 4.1): a write that can break a `history`.
 *
 * Take `history n >= old(n)`. A method that lowers `n` breaks it for every `n`. A method that
 * sets `n` to a constant breaks it only if `n` can be above that constant, and the syntax says so
 * when some method of the class or a supertype raises `n`. A class whose only write is `n = 0`
 * is fine, since `n` never rises above its start. Anything the syntax does not settle is left to
 * the prover (a later stage) and is not reported.
 *
 * This is how `ResettableCounter.reset` is caught: it sets `n` to 0, and `Counter.inc` raises `n`.
 * Constructors are not checked: a history relates the states around a call, and a constructor
 * has no earlier state.
 */
final class HistoryWritePass(typing: Typing, builtType: String => Option[onion.compiler.TypedAST.ClassType] = _ => None,
                             typedOf: AST.Node => Option[onion.compiler.TypedAST.Node] = _ => None) {
  import HistoryWritePass.{Repro, Unchecked}
  // `counterexamples` runs the same analysis without reporting and collects what the solver found.
  private var collected: scala.collection.mutable.ArrayBuffer[Repro] = null
  /** Histories the solver proved for a method, as `Class.method: field >= old(field)`. */
  val proved: scala.collection.mutable.ArrayBuffer[String] = scala.collection.mutable.ArrayBuffer.empty
  /** Writes that neither the syntax nor the solver settled (W0024): never left silent (#2574). */
  val unchecked: scala.collection.mutable.ArrayBuffer[Unchecked] = scala.collection.mutable.ArrayBuffer.empty
  /** The solver's counterexamples, for the phase that tries to reproduce them by running the code. */
  def counterexamples(units: Seq[AST.CompilationUnit]): Seq[Repro] = {
    collected = scala.collection.mutable.ArrayBuffer.empty
    try analyze(units, report = false) finally ()
    collected.toSeq
  }

  def run(units: Seq[AST.CompilationUnit]): Unit = analyze(units, report = true)


  /** Under `--contracts runtime` the compiler keeps a guard only for what it could not prove. */
  private def dropsProvedGuards: Boolean =
    typing != null && typing.contractMode == onion.compiler.ContractMode.Runtime

  /**
   * Take the guard of a proved `history` out of the guarded method. Only a clause that is exactly one
   * simple relation can be proved, and so only that kind is ever found in the table.
   */
  private def dropGuard(className: String, methodName: String, clause: String): Unit =
    typing.table_.classes.get(className).foreach { definition =>
      definition.historyGuards.remove((methodName, clause)).foreach { guard =>
        definition.methods.collect { case m: onion.compiler.TypedAST.MethodDefinition if m.name == methodName => m }
          .foreach { m =>
            val kept = m.block.statements.filterNot(_ eq guard)
            if (kept.length != m.block.statements.length) m.setBlock(new onion.compiler.TypedAST.StatementBlock(m.block.location, kept*))
          }
      }
    }

  private def analyze(units: Seq[AST.CompilationUnit], report: Boolean): Unit =
    HistoryWrites.inOnion.analyze(new HistoryWriteHost(this, typing, typedOf), units.toArray, report)

  // What the Onion version (through [[HistoryWriteHost]]) reads and writes of this pass.
  private[typing] def collecting: Boolean = collected != null
  private[typing] def collect(r: Repro): Unit = if (collected != null) collected += r
  private[typing] def dropsProvedGuardsNow: Boolean = dropsProvedGuards
  private[typing] def dropGuardNow(className: String, methodName: String, clause: String): Unit = dropGuard(className, methodName, clause)
  private[typing] def builtCalleesOf(m: AST.MethodDeclaration): Map[(String, String), HistoryProver.Callee] = builtCallees(m)
  /**
   * The contracts of methods of types built in an earlier compilation, for the parameters of `m`
   * (RFC #2557, across modules). They are read from the `@onion.Contract` in each class file; a
   * type with none, or one this compilation defines itself, contributes nothing.
   */
  private def builtCallees(m: AST.MethodDeclaration): Map[(String, String), HistoryProver.Callee] =
    (for {
      a <- m.args
      typeName <- Option(a.typeRef).map(_.desc).collect { case AST.ReferenceType(n, _) => n }.toList.distinct
      classType <- builtType(typeName).toList
      method <- classType.methods
      ref <- Some(method).collect { case r: onion.compiler.environment.AsmRefs.AsmMethodRef => r }
      c = ref.contract if !c.isEmpty
      callee <- Some(HistoryProver.Callee(c.params, c.requires, c.ensures))
    } yield (typeName, method.name) -> callee).toMap
}

object HistoryWritePass {
  /** A counterexample the solver found: the method, the history, and the values before the call. */
  final case class Repro(sourceFile: String, cls: AST.ClassDeclaration, method: AST.MethodDeclaration,
                         field: String, op: String, before: Map[String, Int], declaredIn: String = null) {
    /** The class whose body holds the method: the class itself, or the superclass an inherited method comes from (#2787). */
    def owner: String = if (declaredIn != null) declaredIn else cls.name
    def history: String = s"$field $op old($field)"
    def shown: String = before.toSeq.sortBy(_._1).map { case (k, v) => s"$k = $v" }.mkString(", ")
  }

  /**
   * A write to `field` in `method` that no check settled. `history` is the simple relation the
   * solver could not decide, or none for a history of another form (then `line` names it).
   * `fieldType` is set when the field is not an `Int`, which the solver does not model. `reason` is
   * a write the body-only checks cannot follow (`lambda`), reported `at` the write rather than at
   * the method (#2599), or a proof that holds only by assuming a class invariant (`invariant`, #2602).
   * `via` is, for an inherited method (`inherited`), the method a caller reaches it through (#2781).
   */
  final case class Unchecked(sourceFile: String, cls: AST.ClassDeclaration, method: AST.MethodDeclaration,
                             field: String, history: Option[String], line: Int, fieldType: Option[String],
                             reason: Option[(String, String)] = None, at: onion.compiler.Location = null,
                             via: String = null)
}
