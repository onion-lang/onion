package onion.compiler

/**
 * The walks over the typed tree that typing, the optimizations and code generation rely
 * on, as the compiler calls the ones written in Onion
 * (`src/main/onion-late/onion/compiler/OnionTermScans.on`, a late source loaded by name).
 * [[TermWalk]] delegates here. Code generation calls these scans through `MethodScans.on`.
 */
trait TermScans {
  /** The direct children of a term or statement: every term and statement it holds. */
  def children(node: AnyRef): Array[AnyRef]
  /** Whether `predicate` holds for `node` or any term or statement beneath it. */
  def exists(node: AnyRef, intoClosures: Boolean, intoResources: Boolean, predicate: java.util.function.Predicate[AnyRef]): Boolean
  /** Whether evaluating `node` may run a `try` of this method (a closure's is its own); answers are kept in `memo`. */
  def containsTry(node: AnyRef, memo: java.util.IdentityHashMap[AnyRef, java.lang.Boolean]): Boolean
  /** The outer locals a closure body uses, in the order it first uses them. */
  def captures(body: TypedAST.ActionStatement, frame: LocalFrame): java.util.List[ClosureLocalBinding]
  /** The class of the outer `this` a closure body (or a closure nested in it) refers to, or null. */
  def outerThis(body: TypedAST.ActionStatement): TypedAST.ClassType
}

object TermScans {
  /** The scans written in Onion. */
  val inOnion: TermScans =
    try Class.forName("onion.compiler.OnionTermScans").getConstructor().newInstance().asInstanceOf[TermScans]
    catch { case e: ClassNotFoundException => throw new IllegalStateException("internal error: the compiler's Onion classes are missing (OnionTermScans)", e) }
}
