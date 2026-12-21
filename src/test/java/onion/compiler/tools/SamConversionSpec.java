package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for SAM conversion (issue #127): closures implement a Java
 * functional interface's single abstract method when the target has no
 * FunctionN-style `call`, plus the vararg type-argument inference fix
 * that makes Colls::mutableListOf(1,2,3) a List[Integer].
 */
public class SamConversionSpec extends ShellTest {
    // SAM conversion

    // implements Runnable from a zero-arg lambda
    @Test public void test1ImplementsRunnableFromAZeroArgLambda() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuffer()
                val r: Runnable = () -> { sb.append("ran"); }
                r.run()
                return sb.toString()
              }
            }
            """, "SamRunnable.on");
        assertSuccess("ran", result);
    }

    // implements Comparator and sorts through Collections.sort
    @Test public void test2ImplementsComparatorAndSortsThroughCollectionsSort() {
        var result = run("""

            import { java.util.Comparator }
            class Test {
            public:
              static def main(args: String[]): String {
                val cmp: Comparator[Integer] = (a, b) -> (b as Int) - (a as Int)
                val xs = Colls::mutableListOf(1, 3, 2)
                Collections::sort(xs, cmp)
                return xs.toString()
              }
            }
            """, "SamComparator.on");
        assertSuccess("[3, 2, 1]", result);
    }

    // passes a SAM value to a Java constructor (Thread)
    @Test public void test3PassesASAMValueToAJavaConstructorThread() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuffer()
                val r: Runnable = () -> { sb.append("threaded"); }
                val t = new Thread(r)
                t.start()
                t.join()
                return sb.toString()
              }
            }
            """, "SamThread.on");
        assertSuccess("threaded", result);
    }

    // ignores abstract Object-method redeclarations when finding the SAM
    @Test public void test4IgnoresAbstractObjectMethodRedeclarationsWhenFindingTheSAM() {
        // Comparator also declares equals(Object); compare must still be chosen
        var result = run("""

            import { java.util.Comparator }
            class Test {
            public:
              static def main(args: String[]): Int {
                val cmp: Comparator[String] = (a, b) -> a.length() - b.length()
                return cmp.compare("ab", "a")
              }
            }
            """, "SamObjectMethods.on");
        assertSuccess(1, result);
    }
    // Vararg type-argument inference

    // infers List[Integer] from mutableListOf(1, 2, 3)
    @Test public void test5InfersListIntegerFromMutableListOf123() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val xs = Colls::mutableListOf(10, 20, 30)
                val v: Int = xs.get(1)
                return v + xs.size()
              }
            }
            """, "VarargInference.on");
        assertSuccess(23, result);
    }
    // Argument-position lambdas

    // types an untyped lambda against a static call's parameter (Comparator)
    @Test public void test6TypesAnUntypedLambdaAgainstAStaticCallSParameterComparator() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = Colls::mutableListOf(1, 3, 2)
                Collections::sort(xs, (a, b) -> (b as Int) - (a as Int))
                return xs.toString()
              }
            }
            """, "ArgPositionLambda.on");
        assertSuccess("[3, 2, 1]", result);
    }

    // casts a type-variable-typed value to a primitive inside the lambda
    @Test public void test7CastsATypeVariableTypedValueToAPrimitiveInsideTheLambda() {
        var result = run("""

            import { java.util.Comparator }
            class Test {
            public:
              static def main(args: String[]): Int {
                val cmp: Comparator[Integer] = (a, b) -> (a as Int) - (b as Int)
                return cmp.compare(10, 4)
              }
            }
            """, "TypeVarPrimitiveCast.on");
        assertSuccess(6, result);
    }
    // Primitive type arguments for generic SAMs

    // implements Comparator[Int] with primitive-typed lambda parameters
    @Test public void test8ImplementsComparatorIntWithPrimitiveTypedLambdaParameters() {
        var result = run("""

            import { java.util.Comparator }
            class Test {
            public:
              static def main(args: String[]): Int {
                val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
                return cmp.compare(5, 3)
              }
            }
            """, "SamComparatorPrimitive.on");
        assertSuccess(2, result);
    }

    // sorts a List[Int] using a primitive-typed Comparator value
    @Test public void test9SortsAListIntUsingAPrimitiveTypedComparatorValue() {
        var result = run("""

            import { java.util.Comparator }
            class Test {
            public:
              static def main(args: String[]): String {
                val xs = Colls::mutableListOf(1, 3, 2)
                val cmp: Comparator[Int] = (a: Int, b: Int) -> a - b
                Collections::sort(xs, cmp)
                return xs.toString()
              }
            }
            """, "SortListIntPrimitive.on");
        assertSuccess("[1, 2, 3]", result);
    }

    // types an explicit-typed lambda at argument position against Comparator
    @Test public void test10TypesAnExplicitTypedLambdaAtArgumentPositionAgainstComparator() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = Colls::mutableListOf(3, 1, 2)
                Collections::sort(xs, (a: Int, b: Int) -> a - b)
                return xs.toString()
              }
            }
            """, "ArgPositionPrimitiveLambda.on");
        assertSuccess("[1, 2, 3]", result);
    }

    // types an explicit-typed lambda for an instance method SAM parameter
    @Test public void test11TypesAnExplicitTypedLambdaForAnInstanceMethodSAMParameter() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val xs = Colls::mutableListOf(3, 1, 2)
                xs.sort((a: Int, b: Int) -> a - b)
                return xs.toString()
              }
            }
            """, "InstanceMethodPrimitiveLambda.on");
        assertSuccess("[1, 2, 3]", result);
    }

    // implements Supplier[Int] with a primitive return expression
    @Test public void test12ImplementsSupplierIntWithAPrimitiveReturnExpression() {
        var result = run("""

            import { java.util.function.Supplier }
            class Test {
            public:
              static def main(args: String[]): Int {
                val s: Supplier[Int] = () -> 42
                return s.get() as Int
              }
            }
            """, "SupplierIntPrimitive.on");
        assertSuccess(42, result);
    }

    // implements Predicate[Int] with a primitive parameter and boolean result
    @Test public void test13ImplementsPredicateIntWithAPrimitiveParameterAndBooleanResult() {
        var result = run("""

            import { java.util.function.Predicate }
            class Test {
            public:
              static def main(args: String[]): Boolean {
                val p: Predicate[Int] = (x: Int) -> x > 0
                return p.test(5)
              }
            }
            """, "PredicateIntPrimitive.on");
        assertSuccess(true, result);
    }

    // implements Comparator[Double] with primitive Double parameters
    @Test public void test14ImplementsComparatorDoubleWithPrimitiveDoubleParameters() {
        var result = run("""

            import { java.util.Comparator }
            class Test {
            public:
              static def main(args: String[]): Int {
                val cmp: Comparator[Double] = (a: Double, b: Double) -> (a - b) as Int
                return cmp.compare(1.5, 2.5)
              }
            }
            """, "ComparatorDoublePrimitive.on");
        assertSuccess(-1, result);
    }

    // implements Function1[Int, Int] with primitive parameter and return
    @Test public void test15ImplementsFunction1IntIntWithPrimitiveParameterAndReturn() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val f: Function1[Int, Int] = (x: Int) -> x * 2
                return f.call(21) as Int
              }
            }
            """, "Function1IntIntPrimitive.on");
        assertSuccess(42, result);
    }
}
