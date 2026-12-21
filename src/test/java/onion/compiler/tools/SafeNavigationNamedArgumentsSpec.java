package onion.compiler.tools;

import org.junit.Test;

public class SafeNavigationNamedArgumentsSpec extends ShellTest {
    // Named arguments through safe navigation (?.)

    // resolves a named-argument method call on a non-null receiver, out of declaration order
    @Test public void test1ResolvesANamedArgumentMethodCallOnANonNullReceiverOutOfDeclarationOrder() {
        var result = run("""

            class Greeter {
            public:
              def this {}
              def greet(name: String, loud: Boolean): String = {
                if loud { name.toUpperCase() + "!" } else { name }
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val g: Greeter? = new Greeter()
                return "" + g?.greet(loud = true, name = "hi")
              }
            }
            """, "None");
        assertSuccess("HI!", result);
    }

    // short-circuits a named-argument method call to null on a null receiver
    @Test public void test2ShortCircuitsANamedArgumentMethodCallToNullOnANullReceiver() {
        var result = run("""

            class Greeter {
            public:
              def this {}
              def greet(name: String, loud: Boolean): String = {
                if loud { name.toUpperCase() + "!" } else { name }
              }
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val g: Greeter? = null
                return "" + g?.greet(loud = true, name = "hi")
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // reports an error for an unknown parameter name in a named-argument safe-nav call
    @Test public void test3ReportsAnErrorForAnUnknownParameterNameInANamedArgumentSafeNavCall() {
        var result = run("""

            class Greeter {
            public:
              def this {}
              def greet(name: String, loud: Boolean): String = name
            }

            class Main {
            public:
              static def main(args: String[]): String {
                val g: Greeter? = new Greeter()
                return "" + g?.greet(shout = true, name = "hi")
              }
            }
            """, "None");
        assertFailure(-1, result);
    }
    // Record copy() sugar through safe navigation (?.)

    // full-clones a record via zero-arg copy() on a non-null receiver
    @Test public void test4FullClonesARecordViaZeroArgCopyOnANonNullReceiver() {
        var result = run("""

            record Point(x: Int, y: Int)

            class Main {
            public:
              static def main(args: String[]): String {
                val p: Point? = new Point(1, 2)
                return "" + p?.copy()
              }
            }
            """, "None");
        assertSuccess("Point(x=1, y=2)", result);
    }

    // short-circuits zero-arg copy() to null on a null receiver
    @Test public void test5ShortCircuitsZeroArgCopyToNullOnANullReceiver() {
        var result = run("""

            record Point(x: Int, y: Int)

            class Main {
            public:
              static def main(args: String[]): String {
                val p: Point? = null
                return "" + p?.copy()
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // partially copies a record via named arguments on a non-null receiver
    @Test public void test6PartiallyCopiesARecordViaNamedArgumentsOnANonNullReceiver() {
        var result = run("""

            record Point(x: Int, y: Int)

            class Main {
            public:
              static def main(args: String[]): String {
                val p: Point? = new Point(1, 2)
                return "" + p?.copy(y = 9)
              }
            }
            """, "None");
        assertSuccess("Point(x=1, y=9)", result);
    }

    // short-circuits a named-argument partial copy to null on a null receiver
    @Test public void test7ShortCircuitsANamedArgumentPartialCopyToNullOnANullReceiver() {
        var result = run("""

            record Point(x: Int, y: Int)

            class Main {
            public:
              static def main(args: String[]): String {
                val p: Point? = null
                return "" + p?.copy(y = 9)
              }
            }
            """, "None");
        assertSuccess("null", result);
    }
}
