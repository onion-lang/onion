package onion.compiler

import scala.jdk.CollectionConverters._

/**
 * Scans untyped AST to find variables that are captured by closures.
 * This is used during typing to determine which mutable variables need to be boxed.
 *
 * The scans themselves are written in Onion ([[AstScans]]).
 */
object CapturedVariableScanner {

  /**
   * Scans a method/function block and returns the set of variable names
   * that are captured by closures within that block.
   *
   * @param block The method/function body
   * @param parameterNames Names of method parameters (should not be boxed)
   * @return Set of variable names that are captured by closures
   */
  def scan(block: AST.BlockExpression, parameterNames: Set[String] = Set.empty): Set[String] =
    scanElements(block.elements, parameterNames)

  /**
   * The parameters that live in a box: a nested closure captures them and the body assigns
   * them. One rule for a method's parameters and a lambda's (#2335, #2426).
   */
  def sharedParameters(names: Iterable[String], body: AST.Node, assigned: Set[String]): Set[String] =
    body match {
      case block: AST.BlockExpression => scan(block) & names.toSet & assigned
      case _ => Set.empty
    }

  /**
   * Scans a sequence of block elements (e.g. the top-level statements of a
   * compilation unit, which are not wrapped in a single BlockExpression) and
   * returns the set of variable names captured by closures within them.
   */
  def scanElements(elements: Seq[AST.BlockElement], parameterNames: Set[String] = Set.empty): Set[String] =
    AstScans.inOnion.captured(elements.asJava, parameterNames.asJava).asScala.toSet

  /**
   * The names a closure inside `node` assigns (at any nesting depth), minus each
   * closure's own parameters. A flow narrowing of such a var is unsound: calling the
   * closure can reassign it after the check (#3500).
   */
  def assignedInClosures(node: AST.Node, assignedNames: AST.Node => Set[String]): Set[String] =
    if (node == null) Set.empty
    else closuresIn(node).iterator.flatMap(c => assignedNames(c.body) -- c.args.map(_.name)).toSet

  private def closuresIn(node: AST.Node): List[AST.ClosureExpression] =
    AstScans.inOnion.closures(node).asScala.toList
}
