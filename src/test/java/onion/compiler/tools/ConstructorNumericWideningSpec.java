package onion.compiler.tools;

import org.junit.Test;

/**
 * A constructor argument that needs ordinary numeric widening (an `Int`
 * literal passed where a `Double`/`Float`/`Long` parameter is declared, e.g.
 * `new Game(99)` against `record Game(price: Double)`) used to crash
 * `BytecodeGeneration` with an internal `I0000` error. `findConstructorWithBoxing`
 * only wrapped the argument in a widening `AsInstanceOf` conversion for the
 * Byte/Short/Char constant-narrowing case; a genuine widening match (accepted
 * as assignable by `TypeRelations.isAssignableWithBoxing`) left the argument
 * term unconverted, so codegen pushed a 1-slot `int` where the constructor's
 * descriptor declared a 2-slot `double`/`long`, corrupting the JVM stack map
 * frames (`NegativeArraySizeException` in ASM's `Frame.merge`). Found by
 * `MutationFuzzSpec` mutating a decimal literal (`59.99` -> `99`) in
 * `run/GameStore.on`.
 */
public class ConstructorNumericWideningSpec extends ShellTest {
    // numeric widening at a constructor call site

    // widens an Int literal to a Double record component
    @Test public void test1WidensAnIntLiteralToADoubleRecordComponent() {
        assertSuccess(9900, run("""

            record Game(price: Double)
            def main(args: String[]): Int { return (new Game(99).price() * 100.0) as Int }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // widens an Int literal to a Float record component
    @Test public void test2WidensAnIntLiteralToAFloatRecordComponent() {
        assertSuccess(9900, run("""

            record Game(price: Float)
            def main(args: String[]): Int { return (new Game(99).price() * 100.0f) as Int }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // widens an Int literal to a Long record component
    @Test public void test3WidensAnIntLiteralToALongRecordComponent() {
        assertSuccess(99, run("""

            record Game(stock: Long)
            def main(args: String[]): Int { return new Game(99).stock() as Int }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // widens an Int literal to a Double parameter of a plain class constructor
    @Test public void test4WidensAnIntLiteralToADoubleParameterOfAPlainClassConstructor() {
        assertSuccess(9900, run("""

            class C {
              public: val v: Double
              def this(v: Double) { this.v = v }
            }
            def main(args: String[]): Int { return (new C(99).v * 100.0) as Int }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }

    // still widens alongside an unrelated Byte/Short narrowing argument
    @Test public void test5StillWidensAlongsideAnUnrelatedByteShortNarrowingArgument() {
        assertSuccess(9903, run("""

            record Mixed(price: Double, tag: Byte)
            def main(args: String[]): Int { return (new Mixed(99, 3).price() * 100.0) as Int + new Mixed(99, 3).tag() }
            \s\s\s\s\s\s\s\s\
            """, "None"));
    }
}
