package onion.compiler.tools;

import org.junit.Test;

public class ConstructorSelfDelegationSpec extends ShellTest {
    // same-class constructor delegation via ': this(args)'

    // delegates to a sibling constructor of the same class
    @Test public void test1DelegatesToASiblingConstructorOfTheSameClass() {
        var result = run("""

             class Box {
               val w: Int
               val h: Int
             public:
               def this(w: Int, h: Int) { this.w = w; this.h = h }
               def this(s: Int) : this(s, s) { }
               def area(): Int { return w * h }
               static def main(args: String[]): String {
                 return JInteger::toString(new Box(3).area()) + "," + JInteger::toString(new Box(4, 5).area())
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("9,20", result);
    }

    // supports a chain of delegations
    @Test public void test2SupportsAChainOfDelegations() {
        var result = run("""

             class C {
               val a: Int
               val b: Int
               val c: Int
             public:
               def this(a: Int, b: Int, c: Int) { this.a = a; this.b = b; this.c = c }
               def this(a: Int, b: Int) : this(a, b, 0) { }
               def this(a: Int) : this(a, 0) { }
               def sum(): Int { return a + b + c }
               static def main(args: String[]): String {
                 return JInteger::toString(new C(1).sum()) + "," +
                        JInteger::toString(new C(1, 2).sum()) + "," +
                        JInteger::toString(new C(1, 2, 3).sum())
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("1,3,6", result);
    }

    // does not double-run instance field initializers in the delegating constructor
    @Test public void test3DoesNotDoubleRunInstanceFieldInitializersInTheDelegatingConstructor() {
        var result = run("""

             class D {
               var log: String = "init;"
               val n: Int
             public:
               def this(n: Int) { this.n = n; this.log = this.log + "full;" }
               def this() : this(99) { this.log = this.log + "deleg;" }
               def show(): String { return log + "n=" + n }
               static def main(args: String[]): String {
                 return new D().show() + "|" + new D(7).show()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("init;full;deleg;n=99|init;full;n=7", result);
    }

    // coexists with a primary constructor that passes arguments to the superclass
    @Test public void test4CoexistsWithAPrimaryConstructorThatPassesArgumentsToTheSuperclass() {
        // The superclass arguments live on `extends`; the secondary reaches them by
        // delegating to the primary. (`def this(x, y) : (x)` used to spell this.)
        var result = run("""

             class Base {
               val x: Int
             public:
               def this(x: Int) { this.x = x }
               def getX(): Int { return x }
             }
             class Sub(x: Int, val y: Int) extends Base(x) {
             public:
               def this(v: Int) : this(v, v * 2) { }
               def total(): Int { return getX() + y }
               static def main(args: String[]): String {
                 return JInteger::toString(new Sub(3).total()) + "," + JInteger::toString(new Sub(3, 4).total())
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("9,7", result);
    }

    // reports an error when no sibling constructor matches the delegation args
    @Test public void test5ReportsAnErrorWhenNoSiblingConstructorMatchesTheDelegationArgs() {
        var result = run("""

             class E {
               val a: Int
             public:
               def this(a: Int) { this.a = a }
               def this() : this("x") { }
               static def main(args: String[]): String { return "unreachable" }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertFailure(-1, result);
    }

    // passes constant superclass arguments through the extends clause
    @Test public void test6PassesConstantSuperclassArgumentsThroughTheExtendsClause() {
        // A class with no parameter list but arguments on `extends` has a no-arg primary
        // that calls the superclass with them. (`def this() : ("Rex")` used to spell this.)
        var result = run("""

             class Animal {
               val name: String
             public:
               def this(name: String) { this.name = name }
               def getName(): String { return name }
             }
             class Dog extends Animal("Rex") {
             public:
               static def main(args: String[]): String { return new Dog().getName() }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("Rex", result);
    }
}
