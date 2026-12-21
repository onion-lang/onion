package onion.compiler.typing

import scala.jdk.CollectionConverters.*
import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.contracts.{ContractLogic, EffectiveContract, ExpressionText, HistoryProver, ProofResult}

/**
 * The contract passes of typing, as the compiler calls the versions written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionContractPasses.on`): history shapes, the
 * order defaults are typed in, the `ensures` and override proofs, and the framing rules.
 * Each Scala pass delegates here and keeps its own body as the stand-in.
 */
trait ContractPasses {
  /** [[HistoryPreorder.classify]]: null when not classified, "" for a preorder, else the offending relation. */
  def classifyHistory(e: AST.Expression): String
  /** [[HistoryPreorder.simpleRelations]], as field, op, field, op, ... */
  def simpleRelations(e: AST.Expression): Array[String]
  /** [[DefaultScheduling.run]]'s decisions, from each job's name, mentions and top-level reads. */
  def schedule(names: Array[String], mentions: Array[Array[String]], topLevelReads: Array[Array[String]]): DefaultSchedule
  /** [[EnsuresVerifyPass.run]]. */
  def verifyEnsures(host: ContractPassHost, units: Array[AST.CompilationUnit]): Unit
  /** [[OverrideContractPass.run]]. */
  def checkOverrides(host: ContractPassHost, units: Array[AST.CompilationUnit]): Unit
  /** [[ContractFramingPass.run]]. */
  def checkFraming(host: ContractPassHost, classes: Array[ClassDefinition]): Unit
}

/**
 * What [[DefaultScheduling.run]] does, decided ahead: the held-back jobs (by index) with what
 * each must move, then the order the other jobs run in.
 */
final class DefaultSchedule(val held: Array[Int], val roots: Array[Array[String]], val via: Array[Array[String]], val order: Array[Int])

object ContractPasses {
  private val chosen: ContractPasses =
    if (System.getProperty("onion.contractpasses", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionContractPasses").getConstructor().newInstance().asInstanceOf[ContractPasses]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.contractpasses=scala` and inside [[StandIns.run]]. */
  def inOnion: ContractPasses = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * What the contract passes written in Onion ask of the compiler: where to report, the proofs,
 * and the Scala collections whose iteration order the stand-ins follow.
 */
final class ContractPassHost(
  typing: Typing,
  warn: (String, Location, String) => Unit = (_, _, _) => (),
  provedText: String => Unit = _ => (),
  provedAt: (String, String, Location) => Unit = (_, _, _) => ()
) {
  def report(file: String, location: Location, message: String): Unit = warn(file, location, message)
  def proved(text: String): Unit = provedText(text)
  def onProved(className: String, methodName: String, location: Location): Unit = provedAt(className, methodName, location)
  def reportError(error: SemanticError, location: Location, items: Array[AnyRef]): Unit = typing.report(error, location, items*)
  def message(key: String, items: Array[AnyRef]): String = toolbox.Message(key, items.map(x => x: Any))

  /** The units' classes, keyed by name, in the order the stand-ins walk their `Map`; `unitOf` gives each one's unit. */
  def classes(units: Array[AST.CompilationUnit]): Array[AST.ClassDeclaration] = classMap(units).valuesIterator.map(_._1).toArray
  def unitsOfClasses(units: Array[AST.CompilationUnit]): Array[AST.CompilationUnit] = classMap(units).valuesIterator.map(_._2).toArray
  private def classMap(units: Array[AST.CompilationUnit]): Map[String, (AST.ClassDeclaration, AST.CompilationUnit)] =
    units.toSeq.flatMap(u => u.toplevels.collect { case c: AST.ClassDeclaration => c.name -> ((c, u)) }).toMap

  def supertypeName(t: AST.TypeNode): String = ContractSupertypes.name(t).orNull
  def text(e: AST.Expression): String = ExpressionText.of(e)
  def withoutRequires(m: AST.MethodDeclaration): AST.MethodDeclaration = m.copy(requires = Nil)
  def members(section: AST.AccessSection): java.util.List[AST.MemberDeclaration] = section.members.asJava

  /** The effective precondition and postcondition of an override, each null for none. */
  def effective(sup: AST.MethodDeclaration, sub: AST.MethodDeclaration): Array[AST.Expression] = {
    val eff = EffectiveContract.of(EffectiveContract.Clauses(sup.requires, sup.ensures), EffectiveContract.Clauses(sub.requires, sub.ensures))
    Array(eff.pre.orNull, eff.post.orNull)
  }

  /**
   * [[HistoryProver.proveEnsures]]. `callees` are taken in order, a later one of a name winning;
   * `aliases` is name, name, ...
   */
  def proveEnsures(method: AST.MethodDeclaration, ensures: java.util.List[AST.Expression], assume: java.util.List[AST.Expression],
                   intFields: java.util.List[String], callees: java.util.List[AST.MethodDeclaration], aliases: Array[String]): ProofResult = {
    val aliasMap = aliases.grouped(2).map(p => p(0) -> p(1)).toMap
    HistoryProver.proveEnsures(method, ensures.asScala.toList, assume.asScala.toList, intFields.asScala.toSet,
      callees.asScala.map(m => m.name -> m).toMap, aliases = aliasMap) match {
      case HistoryProver.Proved => new ProofResult(ProofResult.Proved, null)
      case HistoryProver.Counterexample(before) =>
        new ProofResult(ProofResult.Counterexample, before.map { case (k, v) => k -> Integer.valueOf(v) }.asJava)
      case HistoryProver.Unsupported => new ProofResult(ProofResult.Unsupported, null)
    }
  }

  // The typed tree
  def methods(cd: ClassDefinition): Array[Method] = cd.methods.toArray
  def terms(xs: Seq[Term]): Array[Term] = xs.toArray
  def sources(xs: List[AST.Expression]): Array[AST.Expression] = xs.toArray
  /** The field reads in `clause`, in the order [[TermWalk.exists]] meets them. */
  def fieldReads(clause: Term, intoClosures: Boolean): Array[RefField] = {
    val found = Array.newBuilder[RefField]
    TermWalk.exists(clause, intoClosures) { case r: RefField => found += r; false; case _ => false }
    found.result()
  }
  /** The field writes in `body`, in the order [[TermWalk.existsIn]] meets them. */
  def fieldWrites(body: ActionStatement): Array[SetField] = {
    val found = Array.newBuilder[SetField]
    TermWalk.existsIn(body, intoClosures = true) { case w: SetField => found += w; false; case _ => false }
    found.result()
  }

  def CONTRACT_JAVA_SUPERCLASS: SemanticError = SemanticError.CONTRACT_JAVA_SUPERCLASS
  def CONTRACT_FIELD_NOT_VALUE: SemanticError = SemanticError.CONTRACT_FIELD_NOT_VALUE
}
