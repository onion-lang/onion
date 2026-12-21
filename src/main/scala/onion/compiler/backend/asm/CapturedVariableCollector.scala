package onion.compiler.backend.asm

import onion.compiler.ClosureLocalBinding
import onion.compiler.TypedAST.*


private[compiler] object CapturedVariableCollector {
  /** Returns the outer class type if the statement tree (including nested
   *  closures) contains an OuterThis reference. */
  def findOuterThis(stmt: ActionStatement): Option[ClassType] =
    Option(onion.compiler.TermScans.inOnion.outerThis(stmt))

  // A nested closure's captures are collected once for every enclosing closure (which relays
  // them) and once more when the nested closure itself is emitted; the walk is the same each
  // time, so the answer is memoized per body for the duration of one class's code generation.
  private val memo = new ThreadLocal[java.util.IdentityHashMap[ActionStatement, Seq[ClosureLocalBinding]]] {
    override def initialValue() = new java.util.IdentityHashMap
  }

  /** Forgets the answers of the previous code generation. */
  def reset(): Unit = if (!memo.get.isEmpty) memo.set(new java.util.IdentityHashMap)

  def collect(stmt: ActionStatement, frame: onion.compiler.LocalFrame = null): Seq[ClosureLocalBinding] = {
    val m = memo.get
    val cached = m.get(stmt)
    if (cached != null) return cached
    val fresh = collectUncached(stmt, frame)
    m.put(stmt, fresh)
    fresh
  }

  private def collectUncached(stmt: ActionStatement, frame: onion.compiler.LocalFrame): Seq[ClosureLocalBinding] = {
    import scala.jdk.CollectionConverters._
    onion.compiler.TermScans.inOnion.captures(stmt, frame).asScala.toSeq
  }
}
