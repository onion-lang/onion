package onion.compiler.tools;

import org.junit.Test;

public class DestructuringPatternSpec extends ShellTest {
    // Destructuring pattern matching

    // destructures record with single field
    @Test public void test1DestructuresRecordWithSingleField() {
        var result = run("""

            record Box(value: String);
            class Test {
            public:
              static def main(args: String[]): String {
                val b = new Box("hello");
                return select b {
                  case Box(v): v
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }

    // destructures record with multiple fields
    @Test public void test2DestructuresRecordWithMultipleFields() {
        var result = run("""

            record Person(name: String, age: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Person("Alice", 30);
                return select p {
                  case Person(n, a): n + ":" + a
                  else: "none"
                };
              }
            }
            """, "None");
        assertSuccess("Alice:30", result);
    }

    // destructures sealed interface subtypes
    @Test public void test3DestructuresSealedInterfaceSubtypes() {
        var result = run("""

            sealed interface Result {}
            record Success(value: String) conforms Result;
            record Error(message: String) conforms Result;
            class Test {
            public:
              static def main(args: String[]): String {
                val r: Result = new Success("ok");
                return select r {
                  case Success(v): "got: " + v
                  case Error(msg): "error: " + msg
                };
              }
            }
            """, "None");
        assertSuccess("got: ok", result);
    }

    // handles Error case in sealed interface
    @Test public void test4HandlesErrorCaseInSealedInterface() {
        var result = run("""

            sealed interface Result {}
            record Success(value: String) conforms Result;
            record Error(message: String) conforms Result;
            class Test {
            public:
              static def main(args: String[]): String {
                val r: Result = new Error("oops");
                return select r {
                  case Success(v): "got: " + v
                  case Error(msg): "error: " + msg
                };
              }
            }
            """, "None");
        assertSuccess("error: oops", result);
    }

    // binds a generic record's field at its instantiated type argument, not the raw type parameter
    @Test public void test5BindsAGenericRecordSFieldAtItsInstantiatedTypeArgumentNotTheRawTypeParameter() {
        // Regression test: `case Wrap(v):` on a `Wrap[Int]` scrutinee used to bind
        // `v` at the record's bare type parameter `T` instead of the `Int` it was
        // actually instantiated with, so using `v` as an `Int` failed to typecheck
        // (E0000: "type Int is expected, but type T is used").
        var result = run("""

            record Wrap[T](v: T);
            class Test {
            public:
              static def main(args: String[]): Int {
                val w = new Wrap[Int](5);
                return select w {
                  case Wrap(v): v + 1
                  else: -1
                };
              }
            }
            """, "None");
        assertSuccess(6, result);
    }

    // binds a nested generic record's field at its instantiated type argument
    @Test public void test6BindsANestedGenericRecordSFieldAtItsInstantiatedTypeArgument() {
        var result = run("""

            record Pair[A, B](first: A, second: B);
            record Outer[T](inner: Pair[T, String]);
            class Test {
            public:
              static def main(args: String[]): Int {
                val o = new Outer[Int](new Pair[Int, String](5, "x"));
                return select o {
                  case Outer(Pair(a, b)): a + b.length
                  else: -1
                };
              }
            }
            """, "None");
        assertSuccess(6, result);
    }

    // reports error for wrong binding count
    @Test public void test7ReportsErrorForWrongBindingCount() {
        var result = run("""

            record Point(x: Int, y: Int);
            class Test {
            public:
              static def main(args: String[]): String {
                val p = new Point(1, 2);
                return select p {
                  case Point(a): "" + a
                  else: "none"
                };
              }
            }
            """, "None");
        org.junit.Assert.assertFalse(result.succeeded());
    }
}
