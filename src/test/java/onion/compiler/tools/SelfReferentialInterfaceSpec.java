package onion.compiler.tools;

import org.junit.Test;

/**
 * A class may implement a generic interface with itself as the type argument
 * (`class Ver conforms Comparable[Ver]`), the standard natural-ordering pattern. It used
 * to fail with E0000 because the type-argument bound check walked the class's not-yet
 * established supertype chain and wrongly rejected it against the Object bound.
 */
public class SelfReferentialInterfaceSpec extends ShellTest {

    // implements Comparable with itself as the type argument
    @Test public void test1ImplementsComparableWithItselfAsTheTypeArgument() {
        assertSuccess(-2, run("class Ver conforms Comparable[Ver] { public: val n: Int\n def this(n: Int) { this.n = n }\n def compareTo(o: Ver): Int = n - o.n }\ndef main(args: String[]): Int { return new Ver(3).compareTo(new Ver(5)) }", "None"));
    }

    // sorts a self-Comparable class through Collections.sort
    @Test public void test2SortsASelfComparableClassThroughCollectionsSort() {
        assertSuccess("[v1, v2, v3]", run("class Ver conforms java.lang.Comparable[Ver] { public: val n: Int\n def this(n: Int) { this.n = n }\n def compareTo(o: Ver): Int = n - o.n\n def toString(): String = \"v\" + n }\ndef main(args: String[]): String { val xs = new java.util.ArrayList[Ver]()\n xs.add(new Ver(3))\n xs.add(new Ver(1))\n xs.add(new Ver(2))\n java.util.Collections::sort(xs)\n return \"\" + xs }", "None"));
    }

    // implements a user-defined self-referential generic interface
    @Test public void test3ImplementsAUserDefinedSelfReferentialGenericInterface() {
        assertSuccess("ok", run("interface Holder[T] { def value(): T }\nclass Node conforms Holder[Node] { public: def this{}\n def value(): Node = this }\ndef main(args: String[]): String { return if new Node().value() != null { \"ok\" } else { \"no\" } }", "None"));
    }

    // still requires abstract methods of the implemented interface
    @Test public void test4StillRequiresAbstractMethodsOfTheImplementedInterface() {
        assertFailure(-1, run("class C conforms java.util.List[String] { public: def this{} }\ndef main(args: String[]): void { }", "None"));
    }
}
