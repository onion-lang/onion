package onion.compiler.tools;

import org.junit.Test;

/**
 * A `try`/`catch` expression on the right-hand side of a compound assignment
 * (`+=`) targeting a `var` that is boxed because a closure captures it.
 * Compound assignment desugars `target op= value` to `target = target op
 * value` (`SimpleExpressionTypingSupport.typeBinaryAssignmentSimple`), so the
 * `try` ends up nested inside a `BinaryTerm` rather than directly as the
 * assigned value -- the boxed-local sibling of
 * `TryInCompoundFieldArrayAssignmentSpec`, which locked in the same shape for
 * field/array targets but left the boxed-local path (`emitSetLocal` in
 * `AsmCodeGeneration.scala`) uncovered. This closes that coverage gap rather
 * than a live bug: `TermContainsTry.contains` recurses generically through a
 * term's children, so it already detects the nested `try` and spills the box
 * reference correctly in both cases below.
 */
public class TryInCompoundBoxedLocalAssignmentSpec extends ShellTest {
    // try/catch expression as the RHS of a compound assignment to a closure-captured (boxed) local variable

    // does not corrupt the box reference when compound-assigned from inside the capturing closure
    @Test public void test1DoesNotCorruptTheBoxReferenceWhenCompoundAssignedFromInsideTheCapturingClosure() {
        var result = run("""

            class Test {
            public:
              static def risky(x: Int): Int {
                if x > 0 { return x }
                throw new Exception("boom")
              }

              static def main(args: String[]): String {
                var x: Int = 10
                val f: () -> Int = () -> {
                  x += try { Test::risky(5) } catch e: Exception { 0 }
                  return x
                }
                val a: Int = f.call()
                x += try { Test::risky(-1) } catch e: Exception { 1 }
                return a + "|" + x
              }
            }
            """, "TryInCompoundBoxedLocalAssignmentInner.on");
        assertSuccess("15|16", result);
    }

    // does not corrupt the box reference when compound-assigned from the declaring scope
    @Test public void test2DoesNotCorruptTheBoxReferenceWhenCompoundAssignedFromTheDeclaringScope() {
        var result = run("""

            class Test {
            public:
              static def risky(x: Int): Int {
                if x > 0 { return x }
                throw new Exception("boom")
              }

              static def main(args: String[]): String {
                var x: Int = 10
                val f: () -> Int = () -> x
                x += try { Test::risky(5) } catch e: Exception { 0 }
                val a: Int = f.call()
                x += try { Test::risky(-1) } catch e: Exception { 1 }
                val b: Int = f.call()
                return a + "|" + b
              }
            }
            """, "TryInCompoundBoxedLocalAssignmentOuter.on");
        assertSuccess("15|16", result);
    }
}
