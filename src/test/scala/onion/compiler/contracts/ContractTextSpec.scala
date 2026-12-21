package onion.compiler.contracts

import java.util.Optional
import onion.compiler.AST
import org.scalatest.funspec.AnyFunSpec

/** A clause stored in a `.class` file reads back as the same clause, or is not stored (RFC #2557). */
class ContractTextSpec extends AnyFunSpec {
  private def parse(text: String): AST.Expression = ContractText.read(text).get

  describe("a clause the writer stores") {
    for (clause <- Seq("x > 0", "x >= 0 && x < 100", "result == x * 2", "n >= old(n)", "!(a == b)", "n + 1 <= 10", "this.n > k"))
      it(s"reads back as the same text: $clause") {
        val e = parse(clause)
        val stored = ContractText.write(e)
        assert(stored.isPresent, clause)
        assert(ContractText.read(stored.get).map(ExpressionText.of) == Optional.of(ExpressionText.of(e)))
      }
  }

  describe("a clause that mentions this") {
    it("is shown as written, not with `...` in place of this") {
      assert(ExpressionText.of(parse("this.n > k")) == "this.n > k")
    }
  }

  describe("a clause with a method call, a static call or null (#3613)") {
    for (clause <- Seq("xs.size() > 0", "(s != null) && !s.isEmpty()", "Math::abs(x) < 10", "a.b(1, y) == null"))
      it(s"is shown as written and stored: $clause") {
        val e = parse(clause)
        assert(ExpressionText.of(e) == clause)
        assert(ContractText.write(e) == Optional.of(clause))
      }
  }

  describe("a clause the writer does not store") {
    it("omits a form it cannot print, rather than storing a different clause") {
      // a lambda is not a form contracts are written in
      val e = parse("(x: Int) -> x + 1")
      assert(ContractText.write(e).isEmpty)
    }
  }

  describe("reading") {
    it("returns none for text that is not an expression") {
      assert(ContractText.read("def {").isEmpty)
    }
  }
}
