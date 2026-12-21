package onion.compiler.typing

import java.util.{List => JList, Map => JMap}
import java.util.function.Supplier
import scala.jdk.CollectionConverters.*

import onion.compiler.SemanticError

/**
 * What code written in Onion cannot spell when it calls the Scala parts of the compiler:
 * a Scala `case object`, a varargs or by-name argument, a Scala collection built from a Java
 * one. Generic on purpose: each method serves every Onion part that talks to Scala directly,
 * and the object goes when the Scala it bridges to does (docs/design/self-hosting-endgame.md).
 */
object ScalaInterop {
  def resourcePairs(bindings: Array[onion.compiler.ClosureLocalBinding], values: Array[onion.compiler.TypedAST.Term])
      : Array[(onion.compiler.ClosureLocalBinding, onion.compiler.TypedAST.Term)] =
    bindings.zip(values)

  def semanticError(name: String): SemanticError = SemanticError.valueOf(name)

  /** `items` as the `Seq` a Scala varargs parameter takes. */
  def varargs(items: Array[AnyRef]): Seq[AnyRef] = items.toSeq

  /** `items` as the `Seq` a Scala varargs parameter of element type `A` takes. */
  def seq[A](items: Array[A]): Seq[A] = scala.collection.immutable.ArraySeq.unsafeWrapArray(items)
  def list[A](items: JList[A]): List[A] = items.asScala.toList
  def set[A](items: java.util.Set[A]): Set[A] = items.asScala.toSet
  def map[K, V](entries: JMap[K, V]): Map[K, V] = entries.asScala.toMap
  def emptyMap[K, V]: Map[K, V] = Map.empty
  def emptySet[A]: Set[A] = Set.empty
  def orNull[A >: Null](value: Option[A]): A = value.orNull

  /** `scope ++ params`: Onion cannot call a symbolic method. */
  def scopeWith(scope: TypeParamScope, params: JList[TypeParam]): TypeParamScope = scope ++ params.asScala.toSeq
  /** Links the placeholder that stood in for a type parameter to the parameter it became (#2308): a Scala setter. */
  def link(placeholder: onion.compiler.TypedAST.TypeVariableType, resolved: onion.compiler.TypedAST.TypeVariableType): Unit =
    placeholder.setResolvedParameter(resolved)

  /** A wildcard's lower bound: `Some(lower)` when written, even when it did not resolve (null). */
  def lowerBound(written: Boolean, lower: onion.compiler.TypedAST.Type): Option[onion.compiler.TypedAST.Type] =
    if (written) Some(lower) else None

  /** A by-name argument evaluated from `block`. */
  def byName[A](block: Supplier[A]): () => A = () => block.get()
  def thunk(block: Runnable): () => Unit = () => block.run()
}
