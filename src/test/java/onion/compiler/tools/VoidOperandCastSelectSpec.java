package onion.compiler.tools;

import org.junit.Test;

/** A void call as the operand of `as` or the subject of `select` is E0027, not an internal error (#2891). */
public class VoidOperandCastSelectSpec extends ShellTest {
    // a void call used as a value

    // `u() as Object` reports E0027
    @Test public void test1UAsObjectReportsE0027() {
        org.junit.Assert.assertEquals(java.util.List.of("E0027"), errorCodes("def u(): void { }\nval x: Object = u() as Object\nprintln(x)\n", "test.on", 10));
    }

    // `select u() { ... }` reports E0027
    @Test public void test2SelectUReportsE0027() {
        org.junit.Assert.assertEquals(java.util.List.of("E0027"), errorCodes("def u(): void { }\nselect u() { case x is String: println(\"s\")\nelse: println(\"e\") }\n", "test.on", 10));
    }
}
