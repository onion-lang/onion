package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.{TypingBodyContext, TypingUnitContext}

import scala.jdk.CollectionConverters.*

/**
 * The bodies of declarations as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionDeclarationBodies.on`).
 * [[DeclarationBodySupport]] hands itself to it; the Onion class is required.
 */
trait DeclarationBodies {
  def processClassDeclaration(support: DeclarationBodySupport, node: AST.ClassDeclaration): Unit
  def unitDefaultJobs(support: DeclarationBodySupport, unit: AST.CompilationUnit): java.util.List[DefaultScheduling.Job]
  def recordConstructor(support: DeclarationBodySupport, node: AST.RecordDeclaration): ConstructorDefinition
  def predefineRecordDefaults(support: DeclarationBodySupport, node: AST.RecordDeclaration): Unit
  def processExtensionDeclaration(support: DeclarationBodySupport, node: AST.ExtensionDeclaration): Unit
}

object DeclarationBodies {
  private lazy val chosen: DeclarationBodies =
    try Class.forName("onion.compiler.typing.OnionDeclarationBodies").getConstructor().newInstance().asInstanceOf[DeclarationBodies]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: OnionDeclarationBodies, written in Onion, is not on the classpath", e) }

  /** The version written in Onion (`OnionDeclarationBodies.on`); the compiler has no other. */
  def inOnion: DeclarationBodies = chosen
}

/** What a held-back default tells its declaration: the top-level names that hold it, and the functions in between. */
trait DefaultHold {
  def hold(roots: Seq[String], via: Seq[String]): Unit
}
