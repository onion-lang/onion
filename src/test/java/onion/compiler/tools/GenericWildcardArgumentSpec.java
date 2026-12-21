package onion.compiler.tools;

import org.junit.Test;

/**
 * A `List[T]` is accepted where the JDK declares `Collection<? extends E>`,
 * even when `E` is the class's own type parameter (#2341).
 */
public class GenericWildcardArgumentSpec extends ShellTest {
    // a call argument against a `? extends T` parameter inside a generic class

    // accepts a List[T] for addAll on a List[T]
    @Test public void test1AcceptsAListTForAddAllOnAListT() {
        var r = run("""
            import { java.util.* }
            class Agg[T] {
              val xs: List[T] = new ArrayList[T]()
            public:
              def addAll(o: List[T]): void { xs.addAll(o) }
              def size(): Int { return xs.size() }
            }
            def main(args: String[]): Int {
              val a = new Agg[String]()
              a.addAll(["x", "y", "z"])
              return a.size()
            }
            """, "None");
        assertSuccess(3, r);
    }

    // still rejects a List of an unrelated concrete type
    @Test public void test2StillRejectsAListOfAnUnrelatedConcreteType() {
        var r = run("""
            import { java.util.* }
            class Agg[T extends Number] {
              val xs: List[T] = new ArrayList[T]()
            public:
              def addAll(o: List[String]): void { xs.addAll(o) }
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects a List[Object] into a List[T] in class Agg[T]
    @Test public void test3RejectsAListObjectIntoAListTInClassAggT() {
        var r = run("""
            import { java.util.* }
            class Agg[T] {
              val xs: List[T] = new ArrayList[T]()
            public:
              def addAll(o: List[Object]): void { xs.addAll(o) }
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects a List[U] into a List[T] in class Agg[T, U]
    @Test public void test4RejectsAListUIntoAListTInClassAggTU() {
        var r = run("""
            import { java.util.* }
            class Agg[T, U] {
              val xs: List[T] = new ArrayList[T]()
            public:
              def addAll(o: List[U]): void { xs.addAll(o) }
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects a List[String] into a List[T] in class Agg[T]
    @Test public void test5RejectsAListStringIntoAListTInClassAggT() {
        var r = run("""
            import { java.util.* }
            class Agg[T] {
              val xs: List[T] = new ArrayList[T]()
            public:
              def addAll(o: List[String]): void { xs.addAll(o) }
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // rejects a List[Integer] into a List[T] in class Agg[T extends Number]
    @Test public void test6RejectsAListIntegerIntoAListTInClassAggTExtendsNumber() {
        var r = run("""
            import { java.util.* }
            class Agg[T extends Number] {
              val xs: List[T] = new ArrayList[T]()
            public:
              def addAll(o: List[Integer]): void { xs.addAll(o) }
            }
            def main(args: String[]): Int { return 0 }
            """, "None");
        assertFailure(-1, r);
    }

    // accepts a type variable whose bound chain reaches T
    @Test public void test7AcceptsATypeVariableWhoseBoundChainReachesT() {
        var r = run("""
            import { java.util.* }
            class Agg[B, T extends B] {
              val xs: List[B] = new ArrayList[B]()
            public:
              def addAll(o: List[B]): void { xs.addAll(o) }
              def size(): Int { return xs.size() }
            }
            def main(args: String[]): Int {
              val a = new Agg[String, String]()
              a.addAll(["x"])
              return a.size()
            }
            """, "None");
        assertSuccess(1, r);
    }
}
