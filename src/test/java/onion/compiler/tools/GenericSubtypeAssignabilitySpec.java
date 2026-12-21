package onion.compiler.tools;

import org.junit.Test;

/**
 * A generic subtype with a type-variable argument is assignable to its generic
 * supertype (issue #269): `ArrayList[T]` to `List[T]`, `BoxC[T]` to `Container[T]`.
 * The assignability check used for a type-variable-parameterized expected type
 * (structurallyAssignable) previously required the same raw class, missing the
 * class hierarchy; it now consults the actual's applied supertype view. Invariant
 * generics (List[String] is not List[Integer]) are still enforced.
 */
public class GenericSubtypeAssignabilitySpec extends ShellTest {

    // returns an ArrayList[T] as List[T] from a generic method
    @Test public void test1ReturnsAnArrayListTAsListTFromAGenericMethod() {
        assertSuccess(2, run("def make[T](x: T): List[T] { val r = new java.util.ArrayList[T]()\n r.add(x)\n return r }\ndef main(args: String[]): Int = make(\"hi\").get(0).length()", "None"));
    }

    // returns an ArrayList[T] as Collection[T]
    @Test public void test2ReturnsAnArrayListTAsCollectionT() {
        assertSuccess(1, run("def wrap[T](x: T): java.util.Collection[T] { val r = new java.util.ArrayList[T]()\n r.add(x)\n return r }\ndef main(args: String[]): Int = wrap(\"hi\").size()", "None"));
    }

    // assigns a user generic subtype to its generic interface with a type variable
    @Test public void test3AssignsAUserGenericSubtypeToItsGenericInterfaceWithATypeVariable() {
        assertSuccess(2, run("interface Container[T] { def item(): T }\nclass BoxC[T] conforms Container[T] { val v: T\npublic: def this(x: T) { this.v = x }\n def item(): T = v }\ndef wrap[T](x: T): Container[T] = new BoxC[T](x)\ndef main(args: String[]): Int = wrap(\"hi\").item().length()", "None"));
    }

    // still enforces invariant generics (List[String] is not List[Integer])
    @Test public void test4StillEnforcesInvariantGenericsListStringIsNotListInteger() {
        assertFailure(-1, run("def take(xs: List[Integer]): Int = xs.size()\ndef main(args: String[]): void { val ss: List[String] = [\"a\"]\n take(ss) }", "None"));
    }
}
