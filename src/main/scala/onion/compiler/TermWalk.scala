package onion.compiler

import onion.compiler.TypedAST.*

/**
 * A structural walk over typed terms and statements.
 *
 * TypedAST nodes are plain classes rather than case classes, so there is no
 * `productIterator` to lean on; the children are found through each node's public
 * zero-argument accessors that return a `Term`, an `ActionStatement`, an array, or a
 * Java list. That is the same trick `CapturedVariableCollector` and the ASM backend's
 * try-detector use, gathered in one place so a new predicate over the tree does not
 * bring a third copy of the reflection with it.
 *
 * Closure bodies are not entered: a closure compiles to its own method, so anything a
 * caller wants to know about *this* method's evaluation -- what is on its operand
 * stack, whether `this` is touched before it is initialized -- stops at the closure
 * boundary. Callers that do want to look inside pass `intoClosures = true`.
 *
 * A `try`'s resource initializers are not entered either, for the callers that predate
 * them (the backend's capture and try scans). A caller that must see every term typing
 * produced, such as the report of bound errors kept with a term (#2538), passes
 * `intoResources = true`.
 */
object TermWalk:

  /** Whether `predicate` holds for `term` or any term or statement beneath it. */
  def exists(term: Term, intoClosures: Boolean = false, intoResources: Boolean = false)(predicate: AnyRef => Boolean): Boolean =
    walk(term, intoClosures, intoResources, predicate)

  /** Whether `predicate` holds for `statement` or any term or statement beneath it. */
  def existsIn(statement: ActionStatement, intoClosures: Boolean = false)(predicate: AnyRef => Boolean): Boolean =
    walk(statement, intoClosures, false, predicate)

  private def walk(node: AnyRef, intoClosures: Boolean, intoResources: Boolean, predicate: AnyRef => Boolean): Boolean =
    TermScans.inOnion.exists(node, intoClosures, intoResources, n => predicate(n))

  /**
   * The direct children of a node: every term and statement it holds. Written out per node
   * class -- the reflective walk below did the same through each class's accessors, at the
   * cost of a `Method.invoke` per accessor per node -- and the reflection stays only as the
   * fallback for a node class not listed here.
   */
  private[compiler] def children(node: AnyRef): Seq[AnyRef] =
    scala.collection.immutable.ArraySeq.unsafeWrapArray(TermScans.inOnion.children(node))

  /** The children of a node class the Onion walk does not list: found through its accessors. */
  def otherChildren(node: AnyRef): Array[AnyRef] = node match
    case p: Product => p.productIterator.collect { case r: AnyRef => r }.toArray
    case _ => reflectiveChildren(node).toArray

  // The accessor set of a node class never changes, and getMethods() plus the filter is
  // the expensive part of a reflective walk -- it ran for every node on every walk, and
  // codegen walks the right-hand side of every assignment. One lookup per class instead.
  private val accessors = new java.util.concurrent.ConcurrentHashMap[Class[?], Array[java.lang.reflect.Method]]()

  private def accessorsOf(cls: Class[?]): Array[java.lang.reflect.Method] =
    accessors.computeIfAbsent(cls, c =>
      c.getMethods.iterator
        .filter(m => m.getParameterCount == 0 && !m.getName.contains("$") &&
          (classOf[Term].isAssignableFrom(m.getReturnType) ||
           classOf[ActionStatement].isAssignableFrom(m.getReturnType) ||
           m.getReturnType.isArray ||
           classOf[java.util.List[?]].isAssignableFrom(m.getReturnType)))
        .toArray)

  private def reflectiveChildren(node: AnyRef): Seq[AnyRef] =
    // One buffer, filled by index: the iterator/flatMap/toSeq chain it replaces allocated
    // several collections per node on every walk.
    val methods = accessorsOf(node.getClass)
    val out = new scala.collection.mutable.ArrayBuffer[AnyRef](methods.length)
    var i = 0
    while i < methods.length do
      try
        methods(i).invoke(node) match
          case null =>
          case arr: Array[?] =>
            var j = 0
            while j < arr.length do
              arr(j) match
                case r: AnyRef => out += r
                case _ =>
              j += 1
          case list: java.util.List[?] =>
            val it = list.iterator()
            while it.hasNext do
              it.next() match
                case r: AnyRef => out += r
                case null => ()
          case other: AnyRef => out += other
      catch case _: Throwable => ()
      i += 1
    out.toSeq
