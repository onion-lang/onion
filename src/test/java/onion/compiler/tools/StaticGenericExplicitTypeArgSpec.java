package onion.compiler.tools;

import org.junit.Test;

/**
 * A static generic method called with an explicit primitive type argument boxes
 * the primitive argument, e.g. `Util::identity[Int](99)`.
 */
public class StaticGenericExplicitTypeArgSpec extends ShellTest {
    private static final String util = "class Util {\npublic:\n  static def identity[T](x: T): T { return x }\n}\n";
    // static generic method with an explicit primitive type argument

    // boxes an Int argument
    @Test public void test1BoxesAnIntArgument() {
        assertSuccess(99, run(util + "def main(args: String[]): Int { return Util::identity[Int](99) }", "None"));
    }

    // boxes a Long argument
    @Test public void test2BoxesALongArgument() {
        assertSuccess(5L, run(util + "def main(args: String[]): Long { return Util::identity[Long](5L) }", "None"));
    }

    // still accepts a reference type argument and inference
    @Test public void test3StillAcceptsAReferenceTypeArgumentAndInference() {
        assertSuccess("ok", run(util + "def main(args: String[]): String { return Util::identity[String](\"ok\") }", "None"));
        assertSuccess(7, run(util + "def main(args: String[]): Int { return Util::identity(7) }", "None"));
    }
}
