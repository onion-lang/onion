package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for static fields: the section-modifier leak (a 'static' on one
 * member leaked onto all following members, turning constructors static
 * and crashing codegen), static field assignment via ::, and compile-time
 * access checks on static field reads/writes.
 */
public class StaticFieldSpec extends ShellTest {
    // Static fields

    // reads and writes a public static field via ::
    @Test public void test1ReadsAndWritesAPublicStaticFieldVia() {
        var result = run("""

            class Config {
            public:
              static var name: String = "onion"
              def this {}
            }
            class Test {
            public:
              static def main(args: String[]): String {
                Config::name = Config::name + "!"
                return Config::name
              }
            }
            """, "StaticFieldReadWrite.on");
        assertSuccess("onion!", result);
    }

    // does not leak 'static' from a field onto following members
    @Test public void test2DoesNotLeakStaticFromAFieldOntoFollowingMembers() {
        var result = run("""

            class Counter {
              static var count: Int
            public:
              static def bump(): void { Counter::count = Counter::count + 1 }
              static def get(): Int { return Counter::count }
              def this {}
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                Counter::bump()
                Counter::bump()
                return Counter::get()
              }
            }
            """, "ModifierNoLeak.on");
        assertSuccess(2, result);
    }

    // rejects reading a private static field from outside at compile time
    @Test public void test3RejectsReadingAPrivateStaticFieldFromOutsideAtCompileTime() {
        var result = run("""

            class C {
              static var secret: Int = 1
            public:
              def this {}
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                return C::secret
              }
            }
            """, "PrivateStaticRead.on");
        assertFailure(-1, result);
    }

    // rejects assigning to a val static field
    @Test public void test4RejectsAssigningToAValStaticField() {
        var result = run("""

            class C {
            public:
              static val limit: Int = 10
              def this {}
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                C::limit = 20
                return C::limit
              }
            }
            """, "AssignToStaticVal.on");
        assertFailure(-1, result);
    }

    // calls a zero-arg static method via :: with parentheses omitted
    @Test public void test5CallsAZeroArgStaticMethodViaWithParenthesesOmitted() {
        var result = run("""

            class Box {
            public:
              static def value: Int = 42
              def this {}
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                return Box::value
              }
            }
            """, "StaticZeroArgMethodNoParens.on");
        assertSuccess(42, result);
    }

    // rejects calling a private method from outside at compile time
    @Test public void test6RejectsCallingAPrivateMethodFromOutsideAtCompileTime() {
        var result = run("""

            class C {
              def secret(): Int { return 42 }
            public:
              def reveal(): Int { return this.secret() }
              def this {}
            }
            class Test {
            public:
              static def main(args: String[]): Int {
                return new C().secret()
              }
            }
            """, "PrivateMethodCall.on");
        assertFailure(-1, result);
    }
}
