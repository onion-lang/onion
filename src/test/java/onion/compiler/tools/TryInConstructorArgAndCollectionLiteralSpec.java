package onion.compiler.tools;

import org.junit.Test;

/**
 * A `try`/`catch` expression used as a constructor argument, a safe-call
 * (`?.`) argument, a `List`-literal element, or a `Map`-literal key/value
 * crashed the compiler with an `[I0000]` internal error during bytecode
 * verification -- more siblings of issue #669/#745/#747: the JVM clears the
 * operand stack when it dispatches to an exception handler, so a receiver
 * (the `new`'d instance, the safe-call target) or collection reference
 * already pushed via `dup()` before the `try` was silently discarded on the
 * exceptional path, desyncing the merged stack shape from the normal path.
 *
 * `AsmCodeGenerationVisitor.visitNewObject`/`visitSafeCall` now pass their
 * already-pushed receiver as a `pendingTypes` operand to
 * `emitArgumentsWithAdaptation` (mirroring `visitCall`/`visitCallSuper`), and
 * `visitListLiteral`/`visitMapLiteral` spill the collection reference into a
 * local before evaluating any element/key/value that may run its own `try`,
 * mirroring `visitNewArrayWithValues`.
 */
public class TryInConstructorArgAndCollectionLiteralSpec extends ShellTest {
    // try/catch expression as a constructor argument

    // does not corrupt the freshly-`new`'d receiver
    @Test public void test1DoesNotCorruptTheFreshlyNewDReceiver() {
        var result = run("""

            record Pair(a: Int, b: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Pair = new Pair(try { Integer::parseInt("7") } catch _: Exception { -1 }, 2)
                val caught: Pair = new Pair(try { Integer::parseInt("nope") } catch _: Exception { -1 }, 3)
                return ok.a() + "|" + ok.b() + "|" + caught.a() + "|" + caught.b()
              }
            }
            """, "TryInConstructorArg.on");
        assertSuccess("7|2|-1|3", result);
    }
    // try/catch expression as a super-constructor argument

    // does not corrupt uninitializedThis
    @Test public void test2DoesNotCorruptUninitializedThis() {
        var result = run("""

            class Base {
            public:
              def this(v: Int) { this.v = v }
              val v: Int
            }
            class Sub(x: Int) extends Base(try { Integer::parseInt(x + "") } catch _: Exception { -1 }) { }
            class Test {
            public:
              static def main(args: String[]): String {
                val ok: Sub = new Sub(7)
                return ok.v + ""
              }
            }
            """, "TryInSuperConstructorArg.on");
        assertSuccess("7", result);
    }
    // try/catch expression as a safe-call argument

    // does not corrupt the safe-call target
    @Test public void test3DoesNotCorruptTheSafeCallTarget() {
        var result = run("""

            class Box {
            public:
              def this(v: Int) { this.v = v }
              val v: Int
              def add(x: Int): Int { return v + x }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val b: Box? = new Box(1)
                val n: Box? = null
                val ok: Int? = b?.add(try { Integer::parseInt("6") } catch _: Exception { -1 })
                val caught: Int? = b?.add(try { Integer::parseInt("nope") } catch _: Exception { -1 })
                val nullTarget: Int? = n?.add(try { Integer::parseInt("6") } catch _: Exception { -1 })
                return ok + "|" + caught + "|" + nullTarget
              }
            }
            """, "TryInSafeCallArg.on");
        assertSuccess("7|0|null", result);
    }
    // try/catch expression as a List-literal element

    // does not corrupt the list reference across a caught and an uncaught element
    @Test public void test4DoesNotCorruptTheListReferenceAcrossACaughtAndAnUncaughtElement() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = [1, try { Integer::parseInt("7") } catch _: Exception { -1 }, 3]
                val ys = [try { Integer::parseInt("nope") } catch _: Exception { -1 }, 2]
                return xs[0] + "|" + xs[1] + "|" + xs[2] + "|" + ys[0] + "|" + ys[1]
              }
            }
            """, "TryInListLiteral.on");
        assertSuccess("1|7|3|-1|2", result);
    }
    // try/catch expression as a Map-literal key or value

    // does not corrupt the map reference when the value may throw
    @Test public void test5DoesNotCorruptTheMapReferenceWhenTheValueMayThrow() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = ["a": try { Integer::parseInt("7") } catch _: Exception { -1 }, "b": 2]
                return m["a"] + "|" + m["b"]
              }
            }
            """, "TryInMapLiteralValue.on");
        assertSuccess("7|2", result);
    }

    // does not corrupt the map reference when the key may throw
    @Test public void test6DoesNotCorruptTheMapReferenceWhenTheKeyMayThrow() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val m = [(try { "k" + Integer::parseInt("7") } catch _: Exception { "err" }): 1, "b": 2]
                return m["k7"] + "|" + m["b"]
              }
            }
            """, "TryInMapLiteralKey.on");
        assertSuccess("1|2", result);
    }
}
