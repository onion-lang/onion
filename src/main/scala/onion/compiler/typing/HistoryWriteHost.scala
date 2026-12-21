package onion.compiler.typing

import scala.jdk.CollectionConverters.*
import onion.compiler.*
import onion.compiler.contracts.{ExpressionText, HistoryProver, ProofResult}

/**
 * The history-write pass, as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionHistoryWrites.on`). [[HistoryWritePass]]
 * delegates here and keeps its Scala body as the stand-in.
 */
trait HistoryWrites {
  /** [[HistoryWritePass]]'s analysis: report, or (with `report` false) collect what is left to the solver and the run. */
  def analyze(host: HistoryWriteHost, units: Array[AST.CompilationUnit], report: Boolean): Unit
}

object HistoryWrites {
  private val chosen: HistoryWrites =
    if (System.getProperty("onion.historywrites", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionHistoryWrites").getConstructor().newInstance().asInstanceOf[HistoryWrites]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.historywrites=scala` and inside [[StandIns.run]]. */
  def inOnion: HistoryWrites = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * What the history-write pass written in Onion asks of the compiler: where to report and
 * collect, the proofs, the typed tree, and the Scala maps' iteration order.
 */
final class HistoryWriteHost(pass: HistoryWritePass, typing: Typing,
                             typedOf: AST.Node => Option[TypedAST.Node]) {
  import HistoryWritePass.{Repro, Unchecked}

  /** The units' classes, keyed by name, in the order the stand-in walks its `Map`. */
  def classes(units: Array[AST.CompilationUnit]): Array[AST.ClassDeclaration] =
    units.toSeq.flatMap(_.toplevels).collect { case c: AST.ClassDeclaration => c.name -> c }.toMap.valuesIterator.toArray
  def members(section: AST.AccessSection): java.util.List[AST.MemberDeclaration] = section.members.asJava
  def supertypeName(t: AST.TypeNode): String = ContractSupertypes.name(t).orNull
  def text(e: AST.Expression): String = ExpressionText.of(e)

  def reportBroken(file: String, node: AST.Node, items: Array[AnyRef]): Unit =
    typing.reportIn(file, SemanticError.HISTORY_BROKEN_BY_WRITE, node, items*)
  /** A write no check settled; `history`, `fieldType`, `reasonKind`, `at` and `via` may be null. */
  def unchecked(file: String, cls: AST.ClassDeclaration, method: AST.MethodDeclaration, field: String, history: String,
                line: Int, fieldType: String, reasonKind: String, reasonDetail: String, at: Location, via: String): Unit =
    pass.unchecked += Unchecked(file, cls, method, field, Option(history), line, Option(fieldType),
      Option(reasonKind).map(k => (k, reasonDetail)), at, via)
  /** Whether the solver's counterexamples are being collected. */
  def collecting: Boolean = pass.collecting
  def repro(file: String, cls: AST.ClassDeclaration, method: AST.MethodDeclaration, field: String, op: String,
            before: java.util.Map[String, Integer], declaredIn: String): Unit =
    pass.collect(Repro(file, cls, method, field, op, before.asScala.map { case (k, v) => k -> v.intValue }.toMap, declaredIn))
  def proved(text: String): Unit = pass.proved += text
  def dropsProvedGuards: Boolean = pass.dropsProvedGuardsNow
  def dropGuard(className: String, methodName: String, clause: String): Unit = pass.dropGuardNow(className, methodName, clause)

  /**
   * [[HistoryProver.prove]], with the contracts of the parameters' built types. `callees` are
   * taken in order, a later one of a name winning; `intFields` become a set in their order.
   */
  def prove(method: AST.MethodDeclaration, field: String, op: String, intFields: java.util.List[String],
            invariants: java.util.List[AST.Expression], callees: java.util.List[AST.MethodDeclaration]): ProofResult =
    HistoryProver.prove(method, field, op, intFields.asScala.toSet, invariants.asScala.toList,
      callees.asScala.map(m => m.name -> m).toMap, pass.builtCalleesOf(method)) match {
      case HistoryProver.Proved => new ProofResult(ProofResult.Proved, null)
      case HistoryProver.Counterexample(before) =>
        new ProofResult(ProofResult.Counterexample, before.map { case (k, v) => k -> Integer.valueOf(v) }.asJava)
      case HistoryProver.Unsupported => new ProofResult(ProofResult.Unsupported, null)
    }

  /** The typed node for `node`; null when it has none. */
  def typed(node: AST.Node): TypedAST.Node = typedOf(node).orNull
  /** A type's erased JVM descriptor. */
  def descriptor(t: TypedAST.Type): String = generics.Erasure.asmType(t).getDescriptor
  /** The method of the first `super` call in `t`, as [[TermWalk.exists]] meets it; null for none. */
  def superCallIn(t: TypedAST.Term): TypedAST.Method = {
    var found: TypedAST.Method = null
    TermWalk.exists(t) { case c: TypedAST.CallSuper => found = c.method; true; case _ => false }
    found
  }
}
