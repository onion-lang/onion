package onion.compiler.tools;

import org.junit.Test;

/**
 * A value of a type variable's bound is not a `T`: inside
 * `class J[T extends Comparable[T]]`, a `Comparable[T]` put into a `T` slot is
 * E0000, as in Java. It used to compile and then throw a ClassCastException
 * far from the mistake (#2366). `(c as T)` stays the escape hatch.
 */
public class BoundToTypeVariableSpec extends ShellTest {
    // a value of T's bound, put into a T slot

    // is rejected as an expression-body return (the issue's repro)
    @Test public void test1IsRejectedAsAnExpressionBodyReturnTheIssueSRepro() {
        var src = """
            class J[T extends Comparable[T]] {
            public:
              def back(c: Comparable[T]): T = c
            }
            class Fake conforms Comparable[String] {
            public:
              def compareTo(o: String): Int = 0
            }
            def main(args: String[]): void {
              val s: String = new J[String]().back(new Fake())
              IO::println(s.length())
            }
            """;
        org.junit.Assert.assertEquals(java.util.List.of("E0000"), errorCodes(src, "test.on", 10));
    }

    // is rejected in a return statement, a T? field and a T local
    @Test public void test2IsRejectedInAReturnStatementATFieldAndATLocal() {
        var src = """
            class J[T extends Comparable[T]] {
              var t: T? = null
            public:
              def a(c: Comparable[T]): T { return c }
              def b(c: Comparable[T]): void { t = c }
              def d(c: Comparable[T]): void { val x: T = c }
            }
            """;
        org.junit.Assert.assertEquals(java.util.List.of("E0000", "E0000", "E0000"), errorCodes(src, "test.on", 10));
    }

    // is accepted with an explicit cast, which runs when the value really is a T
    @Test public void test3IsAcceptedWithAnExplicitCastWhichRunsWhenTheValueReallyIsAT() {
        var r = run("""
            class J[T extends Comparable[T]] {
            public:
              def back(c: Comparable[T]): T = (c as T)
            }
            def main(args: String[]): Int {
              val s: String = new J[String]().back("abc")
              return s.length()
            }
            """, "None");
        assertSuccess(3, r);
    }
}
