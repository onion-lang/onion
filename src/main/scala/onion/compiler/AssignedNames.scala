package onion.compiler

/**
 * The local names a subtree assigns, as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/OnionAssignedNames.on`, a late source loaded by
 * name). [[AssignedVariableScanner]] delegates here and keeps its Scala bodies as the
 * stand-in for a compiler built without it; each method is documented there.
 */
trait AssignedNames {
  def scan(node: AST.Node, memo: java.util.IdentityHashMap[AST.Node, Set[String]]): Set[String]
  /** The nodes are those `AssignedVariableScanner.assignedInLambdas` is given, as an array. */
  def assignedInLambdas(nodes: Array[AnyRef]): Set[String]
}

object AssignedNames {
  private val chosen: AssignedNames =
    if (System.getProperty("onion.assignednames", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.OnionAssignedNames").getConstructor().newInstance().asInstanceOf[AssignedNames]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.assignednames=scala` and inside [[StandIns.run]]. */
  def inOnion: AssignedNames = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * What [[OnionAssignedNames]] asks of Scala: the sets themselves, built with the same Scala
 * operations as the stand-in so that both give the same set, and the parts of a value.
 */
object AssignedNamesGlue {
  def none: Set[String] = Set.empty
  def single(name: String): Set[String] = Set.empty[String] + name
  /** `a ++ b`, keeping whichever side is empty out of it, as the stand-in does. */
  def union(a: Set[String], b: Set[String]): Set[String] =
    if (b.isEmpty) a else if (a.isEmpty) b else a ++ b
  def concat(a: Set[String], b: Set[String]): Set[String] = a ++ b

  /** A value with no node inside: a name, a number, a flag or a position. */
  def isLeaf(any: AnyRef): Boolean = any match {
    case _: String | _: java.lang.Number | _: java.lang.Boolean | _: Location => true
    case _ => false
  }

  /** A node's fields, in order. */
  def fields(n: AST.Node): Array[AnyRef] = productFields(n.asInstanceOf[Product]) // every node is a case class

  /** An `Iterable`'s or an array's elements, any other `Product`'s fields; null for anything else. */
  def elements(any: AnyRef): Array[AnyRef] = any match {
    case s: Iterable[?] => s.iterator.map(_.asInstanceOf[AnyRef]).toArray
    case a: Array[?] => a.iterator.map(_.asInstanceOf[AnyRef]).toArray
    case p: Product => productFields(p)
    case _ => null
  }

  private def productFields(p: Product): Array[AnyRef] = {
    val arity = p.productArity
    val out = new Array[AnyRef](arity)
    var i = 0
    while (i < arity) {
      out(i) = p.productElement(i).asInstanceOf[AnyRef]
      i += 1
    }
    out
  }
}
