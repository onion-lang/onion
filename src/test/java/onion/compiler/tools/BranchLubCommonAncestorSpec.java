package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression tests for issue #307: the least-upper-bound of two sibling branch
 * types (sharing a common superclass/interface but neither a supertype of the
 * other) must be their nearest common ancestor, not Object, so members declared
 * on that ancestor stay callable after a branch merge.
 */
public class BranchLubCommonAncestorSpec extends ShellTest {
    // branch LUB of siblings walks the class hierarchy

    // a) two subclasses of a common superclass merge to that superclass
    @Test public void test1ATwoSubclassesOfACommonSuperclassMergeToThatSuperclass() {
        var result = run("""

             class Animal {
             public:
               def this {}
               def sound(): String = "..."
             }
             class Dog extends Animal {
             public:
               def this {}
               override def sound(): String = "woof"
             }
             class Cat extends Animal {
             public:
               def this {}
               override def sound(): String = "meow"
             }
             static def main(args: String[]): String {
               val a = if true { new Dog() } else { new Cat() }
               return a.sound()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("woof", result);
    }

    // b) two classes sharing one interface merge to that interface
    @Test public void test2BTwoClassesSharingOneInterfaceMergeToThatInterface() {
        var result = run("""

             interface Speaker {
               def speak(): String
             }
             class A conforms Speaker {
             public:
               def this {}
               def speak(): String = "A"
             }
             class B conforms Speaker {
             public:
               def this {}
               def speak(): String = "B"
             }
             static def main(args: String[]): String {
               val x = if true { new A() } else { new B() }
               return x.speak()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("A", result);
    }

    // c) when one branch type is a supertype of the other, that supertype is kept
    @Test public void test3CWhenOneBranchTypeIsASupertypeOfTheOtherThatSupertypeIsKept() {
        var result = run("""

             class Animal {
             public:
               def this {}
               def sound(): String = "animal"
             }
             class Dog extends Animal {
             public:
               def this {}
               override def sound(): String = "woof"
             }
             static def main(args: String[]): String {
               val a = if true { new Dog() } else { new Animal() }
               return a.sound()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("woof", result);
    }

    // d) a select with sibling branches also gets the common ancestor
    @Test public void test4DASelectWithSiblingBranchesAlsoGetsTheCommonAncestor() {
        var result = run("""

             class Animal {
             public:
               def this {}
               def sound(): String = "..."
             }
             class Dog extends Animal {
             public:
               def this {}
               override def sound(): String = "woof"
             }
             class Cat extends Animal {
             public:
               def this {}
               override def sound(): String = "meow"
             }
             static def main(args: String[]): String {
               val n = 1
               val a = select n {
                 case 1: new Dog()
                 else: new Cat()
               }
               return a.sound()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("woof", result);
    }

    // e) ambiguous siblings (two unrelated shared interfaces) stay Object
    @Test public void test5EAmbiguousSiblingsTwoUnrelatedSharedInterfacesStayObject() {
        // No unique LUB without intersection types: the merge is Object, so a
        // method only declared on the interfaces is not resolvable (E0005).
        var result = run("""

             interface I1 { def m1(): String }
             interface I2 { def m2(): String }
             class P conforms I1, I2 {
             public:
               def this {}
               def m1(): String = "p1"
               def m2(): String = "p2"
             }
             class Q conforms I1, I2 {
             public:
               def this {}
               def m1(): String = "q1"
               def m2(): String = "q2"
             }
             static def main(args: String[]): String {
               val a = if true { new P() } else { new Q() }
               return a.m1()
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
    }
}
