package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #261: an explicit `as` cast of a primitive to a boxing
 * supertype (Object / Number / Comparable / Serializable / exact wrapper)
 * must autobox rather than being rejected with E0000. The equivalent
 * implicit assignment already boxes; the `as` path now matches it.
 */
public class BoxingCastSpec extends ShellTest {
    // boxing casts

    // casts Int to Object via `as`
    @Test public void test1CastsIntToObjectViaAs() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 5
                val o: Object = (x as Object)
                return o.toString()
              }
            }
            """, "BoxingCastObject.on");
        assertSuccess("5", result);
    }

    // casts Int to Number via `as` and unboxes back
    @Test public void test2CastsIntToNumberViaAsAndUnboxesBack() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 7
                val n: Number = (x as Number)
                return n.intValue().toString()
              }
            }
            """, "BoxingCastNumber.on");
        assertSuccess("7", result);
    }

    // casts Double to Number via `as`
    @Test public void test3CastsDoubleToNumberViaAs() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val d: Double = 3.5
                val n: Number = (d as Number)
                return n.doubleValue().toString()
              }
            }
            """, "BoxingCastDouble.on");
        assertSuccess("3.5", result);
    }

    // casts Boolean to Object via `as`
    @Test public void test4CastsBooleanToObjectViaAs() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val b: Boolean = true
                val o: Object = (b as Object)
                return o.toString()
              }
            }
            """, "BoxingCastBoolean.on");
        assertSuccess("true", result);
    }

    // still casts Int to its exact wrapper via `as`
    @Test public void test5StillCastsIntToItsExactWrapperViaAs() {
        var result = run("""

            import { java.lang.Integer as JInteger }
            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 5
                val o: JInteger = (x as JInteger)
                return o.toString()
              }
            }
            """, "BoxingCastWrapper.on");
        assertSuccess("5", result);
    }

    // casts Int to Serializable via `as`
    @Test public void test6CastsIntToSerializableViaAs() {
        var result = run("""

            import { java.io.Serializable }
            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 42
                val s: Serializable = (x as Serializable)
                return "ok"
              }
            }
            """, "BoxingCastSerializable.on");
        assertSuccess("ok", result);
    }

    // rejects a cast to an unrelated reference type (Int as String)
    @Test public void test7RejectsACastToAnUnrelatedReferenceTypeIntAsString() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val x: Int = 5
                val s: String = (x as String)
                return s
              }
            }
            """, "BoxingCastReject.on");
        assertFailure(-1, result);
    }

    // rejects Char as Number (Character is not a Number)
    @Test public void test8RejectsCharAsNumberCharacterIsNotANumber() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val ch: Char = 'a'
                val n: Number = (ch as Number)
                return "bad"
              }
            }
            """, "BoxingCastCharNumber.on");
        assertFailure(-1, result);
    }
}
