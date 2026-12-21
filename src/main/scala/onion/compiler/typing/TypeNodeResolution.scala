package onion.compiler.typing

import java.util.function.Supplier
import java.util.{List => JList, Map => JMap}

import scala.jdk.CollectionConverters.*

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

/**
 * Reading a written type (`List[String]`, `T?`, `(Int) -> Int`) and declaring type parameters,
 * as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionTypeNodes.on`). [[Typing]] calls it;
 * the Onion class is required (its absence is an internal error).
 * A type of null means the node did not resolve (its error reported).
 */
trait TypeNodeResolution {
  def mapFrom(typeNode: AST.TypeNode, mapper: TypeNameResolver, banRaw: Boolean): Type
  def mapFromExtensionReceiver(typeNode: AST.TypeNode, mapper: TypeNameResolver): Type
  /** Each argument's declared type (a vararg's as an array); null when any does not resolve. */
  def typesOf(arguments: JList[AST.Argument]): Array[Type]
  /** The type parameters declared by `nodes`, in order, each a [[TypeParam]]. */
  def createTypeParams(nodes: JList[AST.TypeParameter]): JList[TypeParam]
  def checkInferredTypeArgumentBounds(typeNode: AST.TypeNode, applied: AppliedClassType): Unit
}

object TypeNodeResolution {
  private lazy val chosen: Class[?] =
    try Class.forName("onion.compiler.typing.OnionTypeNodes")
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the type-node reading written in Onion is not on the classpath", e) }
  def create(typing: Typing): TypeNodeResolution =
    chosen.getConstructor(classOf[Typing]).newInstance(typing).asInstanceOf[TypeNodeResolution]
}
