package onion.compiler.typing.session

import onion.compiler.AST
import onion.compiler.TypedAST

import scala.jdk.CollectionConverters.*

/**
 * Which typed node each AST node became. The table is kept by Onion code
 * (`OnionBindingTable` in `OnionSessionParts.on`), keyed by identity: AST nodes are case
 * classes, and a structural key hashes the whole subtree under a node at every bind.
 */
final class AstBindingIndex {
  private val inOnion: BindingTable = AstBindingIndex.create()

  def bind(ast: AST.Node, typed: TypedAST.Node): Unit = inOnion.bind(ast, typed)

  def typedOf(ast: AST.Node): Option[TypedAST.Node] = Option(inOnion.typedOrNull(ast))

  def astOf(typed: TypedAST.Node): Option[AST.Node] = Option(inOnion.astOrNull(typed))

  /**
   * A read-only, identity-keyed view for debug artifacts and the REPL, which look up node
   * instances they hold. It is only consulted after the compilation that filled it has
   * finished, so it copies nothing.
   */
  def allTypedBindings: Map[AST.Node, TypedAST.Node] =
    new AstBindingIndex.IdentityMapView(inOnion.table)
}

object AstBindingIndex {
  private lazy val implementation: java.lang.reflect.Constructor[?] =
    SessionLoader.load("onion.compiler.typing.session.OnionBindingTable").getConstructor()

  private def create(): BindingTable = implementation.newInstance().asInstanceOf[BindingTable]

  /** An immutable-Map facade over an identity-keyed java map. Lookups are by identity. */
  final class IdentityMapView[K <: AnyRef, V](underlying: java.util.IdentityHashMap[K, V]) extends scala.collection.immutable.AbstractMap[K, V] {
    override def get(key: K): Option[V] = Option(underlying.get(key))
    override def iterator: Iterator[(K, V)] = underlying.entrySet().asScala.iterator.map(e => (e.getKey, e.getValue))
    override def size: Int = underlying.size
    override def contains(key: K): Boolean = underlying.containsKey(key)
    override def updated[V1 >: V](key: K, value: V1): scala.collection.immutable.Map[K, V1] = {
      val copy = new java.util.IdentityHashMap[K, V1](underlying.asInstanceOf[java.util.Map[K, V1]])
      copy.put(key, value); new IdentityMapView(copy)
    }
    override def removed(key: K): scala.collection.immutable.Map[K, V] = {
      val copy = new java.util.IdentityHashMap[K, V](underlying); copy.remove(key); new IdentityMapView(copy)
    }
  }
}
