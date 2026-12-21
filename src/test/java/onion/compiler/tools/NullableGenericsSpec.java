package onion.compiler.tools;

import org.junit.Test;

/**
 * Nullable-aware generics: a bare [T] ranges over nullable types
 * (Box[String?] is legal), while an explicit bound [T extends B] keeps T
 * non-null and rejects nullable type arguments.
 */
public class NullableGenericsSpec extends ShellTest {
    // Nullable type arguments

    // accepts T? as a type argument of a bare type parameter
    @Test public void test1AcceptsTAsATypeArgumentOfABareTypeParameter() {
        var result = run("""

            class Box[T] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def get(): T { return this.item }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val some: String? = "hello"
                val box = new Box[String?](some)
                val out: String? = box.get()
                val none: String? = null
                val empty = new Box[String?](none)
                return "" + out + "," + empty.get()
              }
            }
            """, "NullableArg.on");
        assertSuccess("hello,null", result);
    }

    // stores null through a mutable T slot instantiated with String?
    @Test public void test2StoresNullThroughAMutableTSlotInstantiatedWithString() {
        var result = run("""

            class Cell[T] {
              var item: T
            public:
              def this(item: T) { this.item = item }
              def set(value: T): void { this.item = value }
              def get(): T { return this.item }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val start: String? = "start"
                val cell = new Cell[String?](start)
                val none: String? = null
                cell.set(none)
                return "" + cell.get()
              }
            }
            """, "NullableCellSet.on");
        assertSuccess("null", result);
    }

    // collapses T? when T is already nullable
    @Test public void test3CollapsesTWhenTIsAlreadyNullable() {
        var result = run("""

            class Holder[T] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def peek(): T? { return this.item }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val some: String? = "deep"
                val holder = new Holder[String?](some)
                val out: String? = holder.peek()
                return "" + out
              }
            }
            """, "NullableCollapse.on");
        assertSuccess("deep", result);
    }

    // infers T as String? when arguments mix String and String?
    @Test public void test4InfersTAsStringWhenArgumentsMixStringAndString() {
        var result = run("""

            class Util {
            public:
              static def first[T](a: T, b: T): T { return a }
              static def main(args: String[]): String {
                val maybe: String? = "m"
                val r = Util::first(maybe, "solid")
                val r2 = Util::first("solid", maybe)
                return "" + r + "," + r2
              }
            }
            """, "NullableInference.on");
        assertSuccess("m,solid", result);
    }
    // Non-null bounds

    // rejects String? for [T extends Comparable]
    @Test public void test5RejectsStringForTExtendsComparable() {
        var result = run("""

            class Box[T extends Comparable] {
              val item: T
            public:
              def this(item: T) { this.item = item }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val maybe: String? = "x"
                val box = new Box[String?](maybe)
                return "no"
              }
            }
            """, "NonNullBound.on");
        assertFailure(-1, result);
    }

    // rejects String? for [T extends Object] despite the Object top-type rule
    @Test public void test6RejectsStringForTExtendsObjectDespiteTheObjectTopTypeRule() {
        var result = run("""

            class Box[T extends Object] {
              val item: T
            public:
              def this(item: T) { this.item = item }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val maybe: String? = "x"
                val box = new Box[String?](maybe)
                return "no"
              }
            }
            """, "ObjectBound.on");
        assertFailure(-1, result);
    }

    // still accepts non-null type arguments for bounded parameters
    @Test public void test7StillAcceptsNonNullTypeArgumentsForBoundedParameters() {
        var result = run("""

            class Box[T extends Comparable] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def get(): T { return this.item }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val box = new Box[String]("bounded")
                return box.get()
              }
            }
            """, "BoundedOk.on");
        assertSuccess("bounded", result);
    }
    // Dereference restriction inside generic bodies (E0057)

    // rejects unchecked dereference of a bare-T field
    @Test public void test8RejectsUncheckedDereferenceOfABareTField() {
        var result = run("""

            class Box[T] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def show(): String { return this.item.toString() }
            }
            class Test {
            public:
              static def main(args: String[]): String { return "no" }
            }
            """, "UncheckedDeref.on");
        assertFailure(-1, result);
    }

    // rejects unchecked dereference of a bare-T method parameter
    @Test public void test9RejectsUncheckedDereferenceOfABareTMethodParameter() {
        var result = run("""

            class Util {
            public:
              static def show[T](t: T): String { return t.toString() }
              static def main(args: String[]): String { return "no" }
            }
            """, "UncheckedParamDeref.on");
        assertFailure(-1, result);
    }

    // allows dereference after a null check, via ?. and via ?:
    @Test public void test10AllowsDereferenceAfterANullCheckViaAndVia() {
        var result = run("""

            class Box[T] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def checked(): String {
                val it = this.item
                if it != null { return it.toString() } else { return "<null>" }
              }
              def safe(): String? { return this.item?.toString() }
              def fallback(): String { return (this.item ?: "fb").toString() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val none: String? = null
                val empty = new Box[String?](none)
                val full = new Box[String?]("v")
                return empty.checked() + "," + empty.safe() + "," + empty.fallback() + "," +
                       full.checked() + "," + full.safe() + "," + full.fallback()
              }
            }
            """, "CheckedDeref.on");
        assertSuccess("<null>,null,fb,v,v,v", result);
    }

    // allows dereference of T with a non-null bound
    @Test public void test11AllowsDereferenceOfTWithANonNullBound() {
        var result = run("""

            class Box[T extends Comparable] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def show(): String { return this.item.toString() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new Box[String]("bounded").show()
              }
            }
            """, "BoundedDeref.on");
        assertSuccess("bounded", result);
    }
    // Generic constructor boxing

    // boxes primitive literals against substituted constructor signatures
    @Test public void test12BoxesPrimitiveLiteralsAgainstSubstitutedConstructorSignatures() {
        var result = run("""

            class Pair[A, B] {
              val a: A
              val b: B
            public:
              def this(a: A, b: B) { this.a = a; this.b = b }
              def render(): String { return "" + this.a?.toString() + "/" + this.b?.toString() }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                return new Pair[String, Integer]("x", 42).render()
              }
            }
            """, "GenericCtorBoxing.on");
        assertSuccess("x/42", result);
    }
    // Explicit nullable bounds

    // [T extends Object?] accepts both String and String? and stays deref-restricted
    @Test public void test13TExtendsObjectAcceptsBothStringAndStringAndStaysDerefRestricted() {
        var result = run("""

            class Box[T extends Object?] {
              val item: T
            public:
              def this(item: T) { this.item = item }
              def peek(): String { return "" + (this.item ?: "none") }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val none: String? = null
                return new Box[String?](none).peek() + "," + new Box[String]("solid").peek()
              }
            }
            """, "NullableBound.on");
        assertSuccess("none,solid", result);
    }
    // Elvis result type

    // yields the non-null type when the fallback cannot be null
    @Test public void test14YieldsTheNonNullTypeWhenTheFallbackCannotBeNull() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val s: String? = null
                return "" + (s ?: "elvis").length()
              }
            }
            """, "ElvisNonNull.on");
        assertSuccess("5", result);
    }
    // Nullable types in function values

    // accepts String? as a lambda parameter type
    @Test public void test15AcceptsStringAsALambdaParameterType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val f: Function1[String?, String] = (x: String?) -> "v=" + x
                val none: String? = null
                return f.call("a") + "," + f.call(none)
              }
            }
            """, "NullableLambda.on");
        assertSuccess("v=a,v=null", result);
    }
}
