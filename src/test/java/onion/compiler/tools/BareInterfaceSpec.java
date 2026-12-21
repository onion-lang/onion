package onion.compiler.tools;

import org.junit.Test;

/**
 * An interface may omit its body, like a class can (`class Empty` already worked).
 * `interface Marker`, `interface Marker;`, and `interface Marker conforms Simple` all
 * parse now (a bare marker interface used to be a syntax error).
 */
public class BareInterfaceSpec extends ShellTest {

    // parses a bare marker interface
    @Test public void test1ParsesABareMarkerInterface() {
        assertSuccess("ok", run("interface Marker\nclass C conforms Marker { public: def this{} }\ndef main(args: String[]): String { return \"ok\" }", "None"));
    }

    // parses a bare sealed interface with record subtypes
    @Test public void test2ParsesABareSealedInterfaceWithRecordSubtypes() {
        assertSuccess(9, run("sealed interface Shape\nrecord Circle(r: Int) conforms Shape\nrecord Square(s: Int) conforms Shape\ndef area(sh: Shape): Int { return select sh { case Circle(r): r * r\n case Square(s): s * s } }\ndef main(args: String[]): Int { return area(new Circle(3)) }", "None"));
    }

    // parses a bare interface terminated with a semicolon
    @Test public void test3ParsesABareInterfaceTerminatedWithASemicolon() {
        assertSuccess("ok", run("interface Marker;\nclass C conforms Marker { public: def this{} }\ndef main(args: String[]): String { return \"ok\" }", "None"));
    }

    // still parses an interface with a body
    @Test public void test4StillParsesAnInterfaceWithABody() {
        assertSuccess("hi", run("interface Greet { def hi(): String }\nclass C conforms Greet { public: def this{}\n def hi(): String = \"hi\" }\ndef main(args: String[]): String { return new C().hi() }", "None"));
    }
}
