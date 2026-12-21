package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

import scala.collection.mutable
import scala.collection.mutable.Buffer
import scala.jdk.CollectionConverters.*

/** The bodies of declarations. Written in Onion (`OnionDeclarationBodies.on`, through [[DeclarationBodies]]). */
private[compiler] final class DeclarationBodySupport(
  typing: Typing,
  unitContext: TypingUnitContext,
  bodyContext: TypingBodyContext,
  classInitializerSupport: ClassInitializerSupport,
  methodBodySupport: MethodBodySupport,
  processMethodDeclaration: AST.MethodDeclaration => Unit,
  processConstructorDeclaration: AST.ConstructorDeclaration => Unit
) {
  private def host = new DeclarationBodyHost(typing, unitContext, bodyContext, classInitializerSupport, methodBodySupport,
    processMethodDeclaration, processConstructorDeclaration)

  def processClassDeclaration(node: AST.ClassDeclaration): Unit = {
    DeclarationBodies.inOnion.processClassDeclaration(host, node)
  }

  def unitDefaultJobs(unit: AST.CompilationUnit): Seq[DefaultScheduling.Job] = {
    DeclarationBodies.inOnion.unitDefaultJobs(host, unit).asScala.toSeq
  }

  def recordConstructor(node: AST.RecordDeclaration): Option[ConstructorDefinition] = {
    Option(DeclarationBodies.inOnion.recordConstructor(host, node))
  }

  def predefineRecordDefaults(node: AST.RecordDeclaration): Unit = {
    DeclarationBodies.inOnion.predefineRecordDefaults(host, node)
  }

  def processExtensionDeclaration(node: AST.ExtensionDeclaration): Unit = {
    DeclarationBodies.inOnion.processExtensionDeclaration(host, node)
  }

}
