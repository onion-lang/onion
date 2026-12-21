package onion.compiler.tools;

import org.junit.Test;

/**
 * Issue #271: a class extending a generic parent with a concrete type argument
 * must specialize the parent's type parameter when an inherited method is called
 * unqualified (via self). `class StrBox extends Box[String]` calling inherited
 * `Box.get(): T` must see `String`, not the raw `T`.
 */
public class GenericInheritanceSelfCallSpec extends ShellTest {
    // self-call of inherited generic method specializes parent type parameter

    // String type argument: get() seen as String
    @Test public void test1StringTypeArgumentGetSeenAsString() {
        var result = run("""

             class Box[T] {
               val value: T
             public:
               def this(v: T) { value = v }
               def get(): T { return value }
             }
             class StrBox(v: String) extends Box[String](v) {
             public:
               def upper(): String {
                 val g: String = get()
                 return g.toUpperCase()
               }
             }
             class Main {
             public:
               static def main(args: String[]): String {
                 return new StrBox("hello").upper()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "Main");
        assertSuccess("HELLO", result);
    }

    // Integer type argument: get() usable as Int
    @Test public void test2IntegerTypeArgumentGetUsableAsInt() {
        var result = run("""

             class Box[T] {
               val value: T
             public:
               def this(v: T) { value = v }
               def get(): T { return value }
             }
             class IntBox(v: Integer) extends Box[Integer](v) {
             public:
               def plusOne(): Int {
                 val g: Int = get()
                 return g + 1
               }
             }
             class Main {
             public:
               static def main(args: String[]): String {
                 return JInteger::toString(new IntBox(41).plusOne())
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "Main");
        assertSuccess("42", result);
    }

    // multi-level generic inheritance composes the substitution
    @Test public void test3MultiLevelGenericInheritanceComposesTheSubstitution() {
        var result = run("""

             class Box[T] {
               val value: T
             public:
               def this(v: T) { value = v }
               def get(): T { return value }
             }
             class Mid[U](v: U) extends Box[U](v) {
             public:
               def mid(): U { return get() }
             }
             class StrBox2(v: String) extends Mid[String](v) {
             public:
               def upper(): String {
                 val g: String = get()
                 return g.toUpperCase()
               }
             }
             class Main {
             public:
               static def main(args: String[]): String {
                 return new StrBox2("world").upper()
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "Main");
        assertSuccess("WORLD", result);
    }
}
