package onion.compiler

import onion.compiler.typing.ParameterForms
import scala.jdk.CollectionConverters.*
import org.scalatest.funsuite.AnyFunSuite

class ErasedParameterPatternSpec extends AnyFunSuite {
  private def pattern(forms: Array[Set[String]]): ParameterForms =
    val positions = new java.util.ArrayList[java.util.HashSet[String]]()
    forms.foreach(alternatives => positions.add(new java.util.HashSet(alternatives.asJava)))
    new ParameterForms(positions)

  private val intForms = Set("I", "Ljava/lang/Integer;")

  test("raw implementation descriptors must match every contract position") {
    val contract = pattern(Array(intForms, Set("Ljava/lang/String;")))
    assert(contract.accepts(Array("I", "Ljava/lang/String;")))
    assert(contract.accepts(Array("Ljava/lang/Integer;", "Ljava/lang/String;")))
    assert(!contract.accepts(Array("J", "Ljava/lang/String;")))
    assert(!contract.accepts(Array("I", "Ljava/lang/Object;")))
    assert(!contract.accepts(Array("I")))
  }

  test("override patterns must intersect at every position without combining positions") {
    val left = pattern(Array(intForms, Set("J")))
    assert(left.overlaps(pattern(Array(Set("I"), Set("J", "Ljava/lang/Long;")))))
    assert(!left.overlaps(pattern(Array(Set("J"), intForms))))
    assert(!left.overlaps(pattern(Array(intForms))))
  }

  test("raw acceptance does not expand the implementation's boxing alternatives") {
    val rawOnly = pattern(Array(Set("Ljava/lang/Integer;")))
    assert(!rawOnly.accepts(Array("I")))
    assert(rawOnly.overlaps(pattern(Array(intForms))))
  }

  test("empty parameter lists match only empty parameter lists") {
    val empty = pattern(Array.empty[Set[String]])
    assert(empty.accepts(Array.empty[String]))
    assert(empty.overlaps(empty))
    assert(!empty.accepts(Array("I")))
    assert(!empty.overlaps(pattern(Array(intForms))))
  }

  test("wide patterns match without enumerating their Cartesian product") {
    val wide = pattern(Array.fill(64)(intForms))
    val actual = Array.tabulate(64)(i => if (i % 2 == 0) "I" else "Ljava/lang/Integer;")
    assert(wide.accepts(actual))
    assert(wide.overlaps(pattern(Array.fill(64)(Set("I")))))
    actual(63) = "J"
    assert(!wide.accepts(actual))
    val mismatch = Array.fill(64)(Set("I"))
    mismatch(63) = Set("J")
    assert(!wide.overlaps(pattern(mismatch)))
  }
}
