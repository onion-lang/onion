package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression coverage for issue #312: F-bounded self-inheritance (the CRTP /
 * self-builder pattern) must compile for user-defined generics, while a
 * genuinely bound-violating type argument must still be rejected.
 *
 * The self relation (`Sub IS-A Base[Sub]`) is only established once Sub's
 * supertype chain is set, so the type-argument bound check on the supertype
 * reference is deferred until the chain is in place; see
 * TypingOutlinePass.constructTypeHierarchy / TypingTypeSupport.validateTypeApplication.
 */
public class FBoundedSelfTypeSpec extends ShellTest {
    // F-bounded self types (CRTP)

    // compiles and runs a bounded self-inheriting class: class Sub extends Base[Sub]
    @Test public void test1CompilesAndRunsABoundedSelfInheritingClassClassSubExtendsBaseSub() {
        var result = run("""

             class Base[T extends Base[T]] {
             public:
               def this { }
               def who(): String { return "Base" }
             }
             class Sub extends Base[Sub] {
             public:
               def this { }
             }
             class Main {
             public:
               static def main(args: String[]): String {
                 val s: Sub = new Sub()
                 return s.who()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Base", result);
    }

    // compiles and runs a bounded self-referential interface: interface Cmp[T extends Cmp[T]]
    @Test public void test2CompilesAndRunsABoundedSelfReferentialInterfaceInterfaceCmpTExtendsCmpT() {
        var result = run("""

             interface Cmp[T extends Cmp[T]] {
               def to(o: T): Int
             }
             class Item conforms Cmp[Item] {
             public:
               def this { }
               def to(o: Item): Int = 0
             }
             class Main {
             public:
               static def main(args: String[]): String {
                 val a: Item = new Item()
                 val b: Item = new Item()
                 return JInteger::toString(a.to(b))
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("0", result);
    }

    // rejects a bound-violating type argument: class Bad extends Base[String]
    @Test public void test3RejectsABoundViolatingTypeArgumentClassBadExtendsBaseString() {
        var result = run("""

             class Base[T extends Base[T]] {
             public:
               def this { }
             }
             class Bad extends Base[String] {
             public:
               def this { }
             }
             class Main {
             public:
               static def main(args: String[]): String { return "x" }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
    }
}
