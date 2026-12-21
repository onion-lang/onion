package onion.compiler.typing

import onion.compiler.{AST, AssignedVariableScanner, CapturedVariableScanner, Location}
import org.scalatest.funsuite.AnyFunSuite

import java.util.{IdentityHashMap, List as JList}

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
    assert(CapturedVariableScanner.assignedInClosures(parent) == Set("outer"))
    var queries = 0
    val result = CapturedVariableScanner.assignedInClosures(parent, node => {
      assert(node eq body)
      queries += 1
      AssignedVariableScanner.scan(node)
    })
    assert(queries == 1)
    assert(result == Set("outer"))
    assert(CapturedVariableScanner.sharedParameters(List("outer", "parameter"), parent, Set("outer", "parameter")) == Set("outer"))
  }

  test("visit both the patterns and bodies in a list of case pairs") {
    val patterns = JList.of[AST.Pattern](AST.ExpressionPattern(write("pattern")))
    val branch = block(write("branch"))
    val select = AST.SelectExpression(loc, id("subject"), JList.of(AST.pair(patterns, branch)), null)
    val memo = new IdentityHashMap[AST.Node, Set[String]]()
    assert(AssignedVariableScanner.scan(select, memo) == Set("pattern", "branch"))
    assert(memo.get(branch) == Set("branch"))
    val names = new MentionedNames
    assert(names.of(select) == Set("pattern", "branch", "subject", "value"))
    assert(MentionedNames.identifiersIn(select).size() == 4)
  }

  test("distinguish an absent parser annotation from a recorded empty assignment set") {
    val elements = JList.of[AST.BlockElement](write("x"))
    val unannotated = AST.BlockExpression(loc, elements, null)
    val recorded = AST.BlockExpression(loc, elements, java.util.Set.of[String]())
    assert(AssignedVariableScanner.scan(unannotated) == Set("x"))
    assert(AssignedVariableScanner.scan(recorded).isEmpty)
  }
}
