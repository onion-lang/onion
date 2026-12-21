package onion.compiler.typing

import scala.jdk.CollectionConverters.*
import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.contracts.{ContractLogic, EffectiveContract, ExpressionText, HistoryProver, ProofResult}

/**
 * The contract passes of typing, as the compiler calls the versions written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionContractPasses.on`): history shapes, the
 * order defaults are typed in, the `ensures` and override proofs, and the framing rules.
 */
trait ContractPasses {
  /** [[HistoryPreorder.classify]]: null when not classified, "" for a preorder, else the offending relation. */
  def classifyHistory(e: AST.Expression): String
  /** [[HistoryPreorder.simpleRelations]], as field, op, field, op, ... */
  def simpleRelations(e: AST.Expression): Array[String]

}

object ContractPasses {
  private lazy val chosen: ContractPasses =
    try Class.forName("onion.compiler.typing.OnionContractPasses").getConstructor().newInstance().asInstanceOf[ContractPasses]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the contract passes written in Onion are not on the classpath", e) }

  /** The contract passes, written in Onion (`OnionContractPasses.on`). */
  def inOnion: ContractPasses = chosen
}

/**
 * What the contract passes written in Onion ask of the compiler: where to report, the proofs,
 * and the Scala collections whose iteration order the stand-ins follow.
 */
final class ContractPassHost(typing: Typing, ensures: Boolean) {
  def report(file: String, location: Location, message: String): Unit =
    typing.warningReporter_.setSourceFile(file)
    val category = if ensures then WarningCategory.EnsuresNotProved else WarningCategory.OverrideBreaksContract
    typing.warningReporter_.report(category, location, message)
  def proved(text: String): Unit =
    if typing.session.config.verbose then System.err.println(s"[ensures] proved: $text")
  def onProved(className: String, methodName: String, location: Location): Unit =
    typing.dropProvedEnsuresGuard(className, methodName, location)
  def reportError(error: SemanticError, location: Location, items: Array[AnyRef]): Unit = typing.report(error, location, items*)
  def message(key: String, items: Array[AnyRef]): String = toolbox.MessageBundle.apply(key, items)

  /** The units' classes, keyed by name, in the order the stand-ins walk their `Map`; `unitOf` gives each one's unit. */
  def classes(units: Array[AST.CompilationUnit]): Array[AST.ClassDeclaration] = classMap(units).valuesIterator.map(_._1).toArray
  def unitsOfClasses(units: Array[AST.CompilationUnit]): Array[AST.CompilationUnit] = classMap(units).valuesIterator.map(_._2).toArray
  private def classMap(units: Array[AST.CompilationUnit]): Map[String, (AST.ClassDeclaration, AST.CompilationUnit)] =
    units.toSeq.flatMap(u => u.toplevelsList.asScala.toList.collect { case c: AST.ClassDeclaration => c.name -> ((c, u)) }).toMap

  def supertypeName(t: AST.TypeNode): String = ContractSupertypes.name(t).orNull
  def text(e: AST.Expression): String = ExpressionText.of(e)
  def withoutRequires(m: AST.MethodDeclaration): AST.MethodDeclaration = AST.withoutRequires(m)
  def members(section: AST.AccessSection): java.util.List[AST.MemberDeclaration] = section.membersList

  /** The effective precondition and postcondition of an override, each null for none. */
  def effective(sup: AST.MethodDeclaration, sub: AST.MethodDeclaration): Array[AST.Expression] = {
    val eff = EffectiveContract.of(EffectiveContract.Clauses(sup.requiresList.asScala.toList, sup.ensuresList.asScala.toList), EffectiveContract.Clauses(sub.requiresList.asScala.toList, sub.ensuresList.asScala.toList))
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
