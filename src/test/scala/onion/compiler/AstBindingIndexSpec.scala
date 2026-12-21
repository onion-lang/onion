package onion.compiler

import onion.compiler.typing.session.AstBindingIndex
import org.scalatest.funsuite.AnyFunSuite

class AstBindingIndexSpec extends AnyFunSuite {
  test("identity bindings survive growth even when all source nodes are structurally equal") {
    val index = new AstBindingIndex
    val nodes = Vector.fill(4096)(AST.Id(Location(1, 1), "same"))
    val values = Vector.tabulate(4096)(i => new TypedAST.IntValue(Location(1, 1), i))
    nodes.zip(values).foreach((ast, typed) => index.bind(ast, typed))
    assert(index.allTypedBindings.size == 4096)
    nodes.zip(values).foreach { (ast, typed) =>
      assert(Option(index.typedOrNull(ast)).exists(_ eq typed))
    }
    assert(Option(index.typedOrNull(AST.Id(Location(1, 1), "same"))).isEmpty)
    for (i <- Seq(0, 127, 1023, 4095)) {
      assert(Option(index.astOrNull(values(i))).exists(_ eq nodes(i)))
    }
  }

  test("copying a binding view preserves identity and leaves the original untouched") {
    val index = new AstBindingIndex
    val first = AST.Id(Location(1, 1), "same")
    val second = AST.Id(Location(1, 1), "same")
    val value = new TypedAST.IntValue(Location(1, 1), 1)
    index.bind(first, value)
    val original = index.allTypedBindings
    intercept[UnsupportedOperationException] { original.put(second, value) }
    val added = new java.util.IdentityHashMap(original)
    added.put(second, value)
    assert(added.size == 2)
    assert(original.size == 1)
    assert(!original.containsKey(second))
    val removed = new java.util.IdentityHashMap(added)
    removed.remove(first)
    assert(removed.size == 1)
    assert(removed.containsKey(second))
    assert(!removed.containsKey(first))
    assert(Option(index.typedOrNull(first)).exists(_ eq value))
  }
}
