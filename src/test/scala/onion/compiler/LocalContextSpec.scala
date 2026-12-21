package onion.compiler

import org.scalatest.funsuite.AnyFunSuite
import TypedAST.BasicType.{INT, LONG, SHORT}

class LocalContextSpec extends AnyFunSuite {
  test("a hidden slot remains hidden in a closure, but a shadow with the same slot number is visible") {
    val c = new LocalContext()
    assert(c.add("x", INT, false) == 0)
    c.withHidden(java.util.Set.of("x"), () => {
      assert(c.lookup("x") == null)
      c.openFrame(() => {
        assert(c.depth == 1)
        assert(c.lookup("x") == null)
        assert(c.add("x", LONG, false) == 0)
        assert(c.lookup("x").tp eq LONG)
        assert(c.allNames == java.util.Set.of("x"))
      })
      assert(c.allNames.isEmpty)
    })
    assert(c.lookup("x").tp eq INT)
  }

  test("exceptional exit restores scopes, frame and loop labels while retaining debug slots") {
    val c = new LocalContext()
    val frame = c.getContextFrame
    c.add("outer", INT)
    c.openLoop(() => {
      c.openLabeledLoop("label", () => {
        intercept[IllegalStateException] {
          c.openScope(() => {
            c.add("inner", INT)
            c.openFrame(() => {
              assert(c.lookup("inner").frameIndex == 1)
              c.withoutLoopContext(() => {
                assert(!c.inLoop && !c.hasLabel("label"))
                throw new IllegalStateException()
              })
            })
          })
        }
        assert(c.inLoop && c.hasLabel("label"))
      })
    })
    assert(!c.inLoop && c.labels.isEmpty)
    assert(c.getContextFrame eq frame)
    assert(c.lookup("inner") == null)
    assert(c.add("outer", SHORT) == -1)
    assert(c.add("after", LONG) == 2)
    assert(frame.namesArray.toList == List("outer", "inner", "after"))
  }

  test("argument reads, non-null facts and flow narrowings respect the binding and the region") {
    val c = new LocalContext()
    c.markAsBoxed("x")
    c.add("x", INT, true)
    c.addUnboxed("x#arg", INT, false)
    assert(c.lookup("x").isBoxed)
    c.withArgumentSlots(() => { assert(!c.lookup("x").isBoxed) })
    assert(c.allNames == java.util.Set.of("x"))
    c.markKnownNonNull("x")
    assert(!c.isKnownNonNull("x"))
    c.addNarrowing("x", LONG)
    assert(c.getEffectiveType("x") eq INT)
    c.addFlowNarrowing("x", SHORT)
    val snapshot = c.saveNarrowings()
    c.withoutFlowNarrowings(() => { assert(c.getEffectiveType("x") eq INT) })
    assert(c.getEffectiveType("x") eq SHORT)
    c.clearFlowNarrowing("x")
    c.addClosureAssignedNames(java.util.Set.of("x"))
    c.addFlowNarrowing("x", LONG)
    assert(c.getEffectiveType("x") eq INT)
    c.restoreNarrowings(snapshot)
    assert(c.getEffectiveType("x") eq SHORT)
    c.openScope(() => {
      c.add("x", LONG, false)
      c.markKnownNonNull("x")
      c.markElementsNonNull("x")
      c.openFrame(() => { assert(c.isKnownNonNull("x") && c.hasElementsNonNull("x")) })
    })
    assert(!c.isKnownNonNull("x") && !c.hasElementsNonNull("x"))
  }

  test("an inner return collector restores the enclosing collector's depth") {
    val c = new LocalContext()
    val outer = c.startReturnTypeCollection()
    c.collectReturnType(INT)
    c.pushReturnTypeCollectionDepth()
    c.startReturnTypeCollection()
    c.collectReturnType(LONG)
    assert(c.collectedReturnTypes == java.util.List.of(LONG))
    c.stopReturnTypeCollection()
    c.collectReturnType(LONG)
    c.popReturnTypeCollectionDepth()
    c.collectReturnType(SHORT)
    assert(outer == java.util.List.of(INT, SHORT))
    c.stopReturnTypeCollection()
    assert(!c.hasReturnTypeCollector)
  }
}
