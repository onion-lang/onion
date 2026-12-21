package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

import scala.collection.mutable
import scala.collection.mutable.Buffer
import scala.jdk.CollectionConverters.*

/** The bodies of declarations. Written in Onion (`OnionDeclarationBodies.on`, through [[DeclarationBodies]]). */
private[compiler] final class DeclarationBodySupport(
  val typing: Typing,
  val unitContext: TypingUnitContext,
  val bodyContext: TypingBodyContext,
  val classInitializerSupport: ClassInitializerSupport,
  val methodBodySupport: MethodBodySupport,
  val processMethodDeclaration: AST.MethodDeclaration => Unit,
  val processConstructorDeclaration: AST.ConstructorDeclaration => Unit
) {

  def processClassDeclaration(node: AST.ClassDeclaration): Unit = {
    DeclarationBodies.inOnion.processClassDeclaration(this, node)
  }

  def unitDefaultJobs(unit: AST.CompilationUnit): Seq[DefaultScheduling.Job] = {
    DeclarationBodies.inOnion.unitDefaultJobs(this, unit).asScala.toSeq
  }

  def recordConstructor(node: AST.RecordDeclaration): Option[ConstructorDefinition] = {
    Option(DeclarationBodies.inOnion.recordConstructor(this, node))
  }

  def predefineRecordDefaults(node: AST.RecordDeclaration): Unit = {
    DeclarationBodies.inOnion.predefineRecordDefaults(this, node)
  }

  def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit = {
    DeclarationBodies.inOnion.processExtensionDeclaration(this, node)
  }

}

object DeclarationBodySupport {
  /** A default's typing job (see [[DefaultScheduling]]); its Scala functions are built here, for the Onion code. */
  def job(name: String, mentions: java.util.Set[String], topLevelReads: java.util.Set[String], hold: DefaultHold, body: Runnable): DefaultScheduling.Job =
    DefaultScheduling.Job(name, mentions.asScala.toSet, topLevelReads.asScala.toSet, (roots, via) => hold.hold(roots, via), () => body.run())
}
