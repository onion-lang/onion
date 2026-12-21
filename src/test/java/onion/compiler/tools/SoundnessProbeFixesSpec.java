package onion.compiler.tools;

import org.junit.Test;

/**
 * Soundness/diagnostic fixes surfaced by a gap-probe: a qualified assignment to a
 * nonexistent field must be reported (it used to be a silent no-op), and a record
 * that leaves an interface's abstract method unimplemented must be rejected at
 * compile time (it used to throw AbstractMethodError at runtime).
 */
public class SoundnessProbeFixesSpec extends ShellTest {
    // qualified assignment to a nonexistent field

    // is a compile error, not a silent no-op
    @Test public void test1IsACompileErrorNotASilentNoOp() {
        assertFailure(-1, run("record Box(v: Int)\ndef main(args: String[]): void { val b = new Box(3)\n b.w = 5\n IO::println(\"x\") }", "None"));
    }
    // record implementing an interface

    // is rejected when an abstract method is unimplemented
    @Test public void test2IsRejectedWhenAnAbstractMethodIsUnimplemented() {
        assertFailure(-1, run("interface Describable { def describe(): String }\nrecord Point(x: Int, y: Int) conforms Describable\ndef main(args: String[]): void { }", "None"));
    }

    // compiles when an accessor satisfies the interface method
    @Test public void test3CompilesWhenAnAccessorSatisfiesTheInterfaceMethod() {
        assertSuccess("Alice", run("interface Named { def name(): String }\nrecord Person(name: String) conforms Named\ndef main(args: String[]): String { val n: Named = new Person(\"Alice\")\n return n.name() }", "None"));
    }
}
