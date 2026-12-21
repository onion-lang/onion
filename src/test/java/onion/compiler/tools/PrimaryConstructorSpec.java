package onion.compiler.tools;

import org.junit.Test;

/**
 * Primary constructors: class Point(val x: Int, val y: Int) declares
 * public fields with an auto-generated assigning constructor. var makes
 * the field mutable, plain params are constructor-only, defaults/named
 * arguments work, and ": Super(args)" delegates to the superclass.
 */
public class PrimaryConstructorSpec extends ShellTest {
    // Primary constructors

    // declares val params as public final fields
    @Test public void test1DeclaresValParamsAsPublicFinalFields() {
        var result = run("""

            class Point(val x: Int, val y: Int) {
            public:
              def dist(): Int { return this.x * this.x + this.y * this.y }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Point(3, 4)
                return "" + p.x + "," + p.y + " d=" + p.dist()
              }
            }
            """, "PrimaryVal.on");
        assertSuccess("3,4 d=25", result);
    }

    // var params are mutable; defaults and named arguments apply
    @Test public void test2VarParamsAreMutableDefaultsAndNamedArgumentsApply() {
        var result = run("""

            class Conf(val host: String = "localhost", var port: Int = 8080) {
            public:
              def show(): String = this.host + ":" + this.port
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val a = new Conf()
                val b = new Conf(port = 9090)
                b.port = 7070
                return a.show() + "/" + b.show()
              }
            }
            """, "PrimaryDefaults.on");
        assertSuccess("localhost:8080/localhost:7070", result);
    }

    // plain params pass to the superclass; body-less classes work
    @Test public void test3PlainParamsPassToTheSuperclassBodyLessClassesWork() {
        var result = run("""

            class Animal(val name: String) {
            public:
              def who(): String { return this.name }
            }
            class Dog(name: String, val breed: String) extends Animal(name)
            class Test {
            public:
              static def main(args: String[]): String {
                val d = new Dog("pochi", "shiba")
                return d.who() + " is a " + d.breed
              }
            }
            """, "PrimarySuper.on");
        assertSuccess("pochi is a shiba", result);
    }

    // val fields reject reassignment
    @Test public void test4ValFieldsRejectReassignment() {
        var result = run("""

            class Point(val x: Int)
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Point(1)
                p.x = 2
                return "no"
              }
            }
            """, "PrimaryValImmutable.on");
        assertFailure(-1, result);
    }

    // classic def this constructors keep working
    @Test public void test5ClassicDefThisConstructorsKeepWorking() {
        var result = run("""

            class Legacy {
              val v: Int
            public:
              def this(v: Int) { this.v = v }
              def get(): Int { return this.v }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return "" + new Legacy(9).get()
              }
            }
            """, "ClassicCtor.on");
        assertSuccess("9", result);
    }
}
