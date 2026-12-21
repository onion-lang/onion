package onion.compiler.typing.session

import onion.compiler.AST
import onion.compiler.TypedAST
import onion.compiler.TypedAST.{ClassDefinition, ExtensionMethodDefinition}

import scala.jdk.CollectionConverters.*

/**
 * The extension blocks and methods of one compilation. The one written in Onion is
 * `src/main/onion-late/onion/compiler/typing/session/OnionSessionParts.on`, a late
 * source loaded by name.
 */
trait ExtensionTable {
  def registerDeclaration(declaration: AST.ExtensionDeclaration, container: ClassDefinition): Unit
  /** Claims a resolved receiver type for a container; false if another block already holds it (#2294). */
  def claimReceiver(resolvedReceiver: String, container: ClassDefinition): Boolean
  def registerMethod(receiverFqcn: String, method: ExtensionMethodDefinition): Unit
  /** User-declared extensions first, then the process-wide builtin layer. */
  def methodsOf(receiverFqcn: String): java.util.List[ExtensionMethodDefinition]
}

object ExtensionTable {
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    SessionLoader.load("onion.compiler.typing.session.OnionExtensionRegistry").getConstructor()

  def create(): ExtensionTable = implementation.newInstance().asInstanceOf[ExtensionTable]

  extension (registry: ExtensionTable)
    def methodsFor(receiverFqcn: String): Seq[ExtensionMethodDefinition] = registry.methodsOf(receiverFqcn).asScala.toSeq
}

/** Which typed node each AST node became: the table [[AstBindingIndex]] keeps, written in Onion. */
trait BindingTable {
  def bind(ast: AST.Node, typed: TypedAST.Node): Unit
  /** The typed node of `ast`, or null. */
  def typedOrNull(ast: AST.Node): TypedAST.Node
  /** The AST node bound to `typed`, or null. */
  def astOrNull(typed: TypedAST.Node): AST.Node
  /** The live table, keyed by identity. */
  def table: java.util.IdentityHashMap[AST.Node, TypedAST.Node]
}

/** What the session parts written in Onion ask of the Scala side. */
object SessionGlue {
  /** The builtin extension methods (the prelude, Colls, ...) of a receiver type. */
  def builtinExtensions(receiverFqcn: String): java.util.List[ExtensionMethodDefinition] =
    onion.compiler.Typing.builtinExtensions.getOrElse(receiverFqcn, Nil).asJava
}

private object SessionLoader {
  def load(className: String): Class[?] =
    try Class.forName(className)
    catch { case e: ClassNotFoundException => throw new IllegalStateException(s"internal error: ${e.getMessage} is not on the classpath", e) }
}
