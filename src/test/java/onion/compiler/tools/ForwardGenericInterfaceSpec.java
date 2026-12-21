package onion.compiler.tools;

import org.junit.Test;

/**
 * `forward` delegation over a parameterized generic interface (including
 * java.util collection interfaces) now compiles and runs. The underlying fix is
 * in bridge-method generation: a method declared at several levels of a generic
 * hierarchy (e.g. addLast on both List and SequencedCollection) must yield a
 * single bridge, not a duplicate (previously a ClassFormatError) — which also
 * affected hand-written classes implementing such hierarchies.
 */
public class ForwardGenericInterfaceSpec extends ShellTest {
    // bridge dedup for multi-level generic hierarchies

    // compiles a hand-written class implementing a method declared at two interface levels
    @Test public void test1CompilesAHandWrittenClassImplementingAMethodDeclaredAtTwoInterfaceLevels() {
        var r = run("""

            interface A[T] {
              def f(x: T): String
            }
            interface B[T] conforms A[T] {
              def f(x: T): String
            }
            class Real conforms B[String] {
            public:
              def this {}
              def f(x: String): String { return "f:" + x }
              static def main(args: String[]): String { return new Real().f("hi") }
            }
            """, "None");
        assertSuccess("f:hi", r);
    }
    // forward over a generic interface

    // keeps explicit methods and forwarding separate across ordinary classes
    @Test public void test2KeepsExplicitMethodsAndForwardingSeparateAcrossOrdinaryClasses() {
        var result = run("""

            interface Value { def get(): String }
            class Before {
              val n: Int
            public:
              def this { n = 1 }
              def get(): Int = n
            }
            class Real conforms Value {
            public:
              def this {}
              def get(): String = "delegate"
            }
            class Forwarded conforms Value {
              forward val value: Value
            public:
              def this(v: Value) { value = v }
            }
            class Explicit conforms Value {
              forward val value: Value
            public:
              def this(v: Value) { value = v }
              def get(): String = "explicit"
            }
            class After {
            public:
              def this {}
              def get(): String = "after"
            }
            def main(args: String[]): String {
              return new Before().get() + ":" + new Forwarded(new Real()).get() +
                ":" + new Explicit(new Real()).get() + ":" + new After().get()
            }
            """, "None");
        assertSuccess("1:delegate:explicit:after", result);
    }

    // single-level user-defined interface
    @Test public void test3SingleLevelUserDefinedInterface() {
        var r = run("""

            interface Box[T] {
              def get(): T
            }
            class RealBox conforms Box[String] {
            public:
              def this {}
              def get(): String { return "hello" }
            }
            class Fwd conforms Box[String] {
              forward val b: Box[String]
            public:
              def this(x: Box[String]) { b = x }
            }
            def main(args: String[]): String { return new Fwd(new RealBox()).get() }
            """, "None");
        assertSuccess("hello", r);
    }

    // primitive type argument (Container[Int])
    @Test public void test4PrimitiveTypeArgumentContainerInt() {
        var r = run("""

            interface Container[T] {
              def get(): T
              def put(x: T): void
            }
            class IntBox conforms Container[Int] {
              var v: Int
            public:
              def this { v = 0 }
              def get(): Int { return v }
              def put(x: Int): void { v = x }
            }
            class Fwd conforms Container[Int] {
              forward val c: Container[Int]
            public:
              def this(x: Container[Int]) { c = x }
            }
            def main(args: String[]): Int {
              val f = new Fwd(new IntBox())
              f.put(99)
              return f.get()
            }
            """, "None");
        assertSuccess(99, r);
    }

    // java.util.List[String] (the issue example), usable as List[String]
    @Test public void test5JavaUtilListStringTheIssueExampleUsableAsListString() {
        var r = run("""

            class MyList conforms List[String] {
              forward val backing: List[String]
            public:
              def this(xs: List[String]) { backing = xs }
            }
            def main(args: String[]): Int {
              val m: List[String] = new MyList(["a", "b"])
              m.add("c")
              var n: Int = 0
              foreach s: String in m { n = n + s.length() }
              return m.size() + n
            }
            """, "None");
        assertSuccess(6, r);
        // size 3 + (1+1+1) chars
    }

    // java.util.Map[String, Int]
    @Test public void test6JavaUtilMapStringInt() {
        var r = run("""

            class MyMap conforms Map[String, Int] {
              forward val backing: Map[String, Int]
            public:
              def this(m: Map[String, Int]) { backing = m }
            }
            def main(args: String[]): Int {
              val mm: Map[String, Int] = new MyMap(["a": 1, "b": 2])
              return mm.size()
            }
            """, "None");
        assertSuccess(2, r);
    }

    // still works for a non-generic interface
    @Test public void test7StillWorksForANonGenericInterface() {
        var r = run("""

            interface Greeter {
              def greet(): String
            }
            class Polite conforms Greeter {
            public:
              def this {}
              def greet(): String { return "Hi" }
            }
            class D conforms Greeter {
              forward val g: Greeter
            public:
              def this(x: Greeter) { g = x }
            }
            def main(args: String[]): String { return new D(new Polite()).greet() }
            """, "None");
        assertSuccess("Hi", r);
    }
}
