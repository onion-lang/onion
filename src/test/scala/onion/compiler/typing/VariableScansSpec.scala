package onion.compiler.typing

import onion.compiler.{AST, AssignedVariableScanner, CapturedVariableScanner, Location}
import org.scalatest.funsuite.AnyFunSuite

import java.util.{IdentityHashMap, List as JList, Set as JSet}

class VariableScansSpec extends AnyFunSuite {
  private val loc = Location(2, 1)
  private def id(name: String) = AST.Id(loc, name)
  private def write(name: String) = AST.Assignment(loc, id(name), id("value"))
  private def block(items: AST.BlockElement*) =
    AST.BlockExpression(loc, JList.of[AST.BlockElement](items*), null)

  private val body = block(write("outer"), write("parameter"))
  private val closure = AST.ClosureExpression(loc, null, "call",
    JList.of(AST.Argument(loc, "parameter", null, null, false)), null, body)

  test("exclude each closure's own parameters from the outer assignment set") {
    val parent = block(closure)
    assert(CapturedVariableScanner.assignedInClosures(parent) == JSet.of("outer"))
    var queries = 0
    val result = CapturedVariableScanner.assignedInClosures(parent, node => {
      assert(node eq body)
      queries += 1
      AssignedVariableScanner.scan(node)
    })
    assert(queries == 1)
    assert(result == JSet.of("outer"))
    assert(CapturedVariableScanner.sharedParameters(JList.of("outer", "parameter"), parent, JSet.of("outer", "parameter")) == JSet.of("outer"))
  }

  test("visit both the patterns and bodies in a list of case pairs") {
    val patterns = JList.of[AST.Pattern](AST.ExpressionPattern(write("pattern")))
    val branch = block(write("branch"))
    val select = AST.SelectExpression(loc, id("subject"), JList.of(AST.pair(patterns, branch)), null)
    val memo = new IdentityHashMap[AST.Node, JSet[String]]()
    assert(AssignedVariableScanner.scan(select, memo) == JSet.of("pattern", "branch"))
    assert(memo.get(branch) == JSet.of("branch"))
    val names = new MentionedNames
    assert(names.of(select) == JSet.of("pattern", "branch", "subject", "value"))
    assert(MentionedNames.identifiersIn(select).size() == 4)
  }

  test("distinguish an absent parser annotation from a recorded empty assignment set") {
    val elements = JList.of[AST.BlockElement](write("x"))
    val unannotated = AST.BlockExpression(loc, elements, null)
    val recorded = AST.BlockExpression(loc, elements, java.util.Set.of[String]())
    assert(AssignedVariableScanner.scan(unannotated) == JSet.of("x"))
    assert(AssignedVariableScanner.scan(recorded).isEmpty)
  }
}
