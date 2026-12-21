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
  val body: TypingBody
) {

  def processClassDeclaration(node: AST.ClassDeclaration): Unit = {
    DeclarationBodies.inOnion.processClassDeclaration(this, node)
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
