package onion.compiler.tools;

import org.junit.Test;

/**
 * A type parameter whose bound refers to the class being declared, with itself as a
 * type argument (`class C[T extends C[T]]`, the CRTP / recursive self-bound pattern),
 * is accepted. It used to fail with E0030 because the class's arity was not yet
 * registered while its own bound was resolved. The bound is still enforced.
 */
public class SelfReferentialBoundSpec extends ShellTest {

    // declares a class with a self-referential F-bound
    @Test public void test1DeclaresAClassWithASelfReferentialFBound() {
        assertSuccess("ok", run("class C[T extends C[T]] { public: def this{} }\ndef main(args: String[]): String { return \"ok\" }", "None"));
    }

    // declares a record with a self-referential F-bound
    @Test public void test2DeclaresARecordWithASelfReferentialFBound() {
        assertSuccess("ok", run("record Box[T extends Box[T]](v: Int)\ndef main(args: String[]): String { return \"ok\" }", "None"));
    }

    // still enforces the self-referential bound at instantiation
    @Test public void test3StillEnforcesTheSelfReferentialBoundAtInstantiation() {
        assertFailure(-1, run("class C[T extends C[T]] { public: def this{} }\ndef main(args: String[]): void { val c = new C[String]() }", "None"));
    }

    // still accepts an external F-bound
    @Test public void test4StillAcceptsAnExternalFBound() {
        assertSuccess("ok", run("class Box[T extends Comparable[T]] { public: def this{} }\ndef main(args: String[]): String { return \"ok\" }", "None"));
    }
}
