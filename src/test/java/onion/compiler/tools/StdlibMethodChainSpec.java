package onion.compiler.tools;

import org.junit.Test;

/**
 * A Map's methods (the prelude's Map extension) and the Strings helpers are builtin
 * extension methods on their receiver type (Map / String), so they can be written as
 * method chains — `m.filter { ... }.mapValues { ... }`, `s.capitalize()` —
 * instead of only as static `Strings::` calls. A user-declared
 * `extension` of the same name still shadows the builtin (see TextAnalyzer.on).
 */
public class StdlibMethodChainSpec extends ShellTest {
    private onion.tools.ShellOutcome runInt(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): Int {\n" + body + "\n  }\n}\n", "StdlibChainInt.on");
    }
    private onion.tools.ShellOutcome runStr(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): String {\n" + body + "\n  }\n}\n", "StdlibChainStr.on");
    }
    // Map method chaining (the prelude's Map extension)

    // chains filter and mapValues on a map
    @Test public void test1ChainsFilterAndMapValuesOnAMap() {
        assertSuccess(22, runInt("val m: Map[String, Int] = [\"a\": 1, \"b\": 2, \"c\": 3]\n" + "val r = m.filter((k: String, v: Int) -> v > 1).mapValues((v: Int) -> v * 10)\n" + "return r.size() + (r.get(\"b\") as Int)"));
    }

    // calls keys and invert as methods
    @Test public void test2CallsKeysAndInvertAsMethods() {
        assertSuccess(12, runInt("val m: Map[String, Int] = [\"a\": 1, \"b\": 2]\n" + "val ks = m.keys().size()\n" + "val inv = if m.invert().containsKey(1) { 10 } else { 0 }\n" + "return ks + inv"));
    }

    // groupBy and countBy chain off a list
    @Test public void test3GroupByAndCountByChainOffAList() {
        assertSuccess(4, runInt("val words = [\"apple\", \"avocado\", \"banana\"]\n" + "return words.groupBy((w: String) -> w.substring(0, 1)).size() + " + "(words.countBy((w: String) -> w.substring(0, 1)).get(\"a\") as Int)"));
    }
    // Set method chaining (the prelude's Set extension)

    // chains filter and map on a set (returning a Set)
    @Test public void test4ChainsFilterAndMapOnASetReturningASet() {
        assertSuccess(3, runInt("val s = [1, 2, 3, 4].toSet\n" + "return s.filter { x -> (x as Int) > 1 }.map { x -> (x as Int) * 2 }.size()"));
    }

    // set algebra reads as methods
    @Test public void test5SetAlgebraReadsAsMethods() {
        assertSuccess(10, runInt("val a = [1, 2, 3, 4].toSet\n" + "val b = [3, 4, 5].toSet\n" + "return a.union(b).size() + a.intersection(b).size() + a.symmetricDifference(b).size()"));
    }

    // set relations chain as booleans
    @Test public void test6SetRelationsChainAsBooleans() {
        assertSuccess(11, runInt("val a = [1, 2, 3, 4].toSet\n" + "val sub = if [1, 2].toSet.isSubsetOf(a) { 1 } else { 0 }\n" + "val dis = if a.isDisjoint([9].toSet) { 10 } else { 0 }\n" + "return sub + dis"));
    }

    // a typed-lambda set.map resolves to the Set overload
    @Test public void test7ATypedLambdaSetMapResolvesToTheSetOverload() {
        assertSuccess(3, runInt("val s = [1, 2, 3].toSet\n" + "return s.map((x: Int) -> x * 2).size()"));
    }
    // String method chaining (Strings extension)

    // chains trim and truncate, with a Java method in between
    @Test public void test8ChainsTrimAndTruncateWithAJavaMethodInBetween() {
        assertSuccess("Hello...", runStr("return \"  Hello World  \".trim().truncate(8, \"...\")"));
    }

    // capitalize and capitalizeWords work as methods
    @Test public void test9CapitalizeAndCapitalizeWordsWorkAsMethods() {
        assertSuccess("Hello|A B", runStr("return \"hello\".capitalize() + \"|\" + \"a b\".capitalizeWords()"));
    }

    // null-safe parser chains with elvis
    @Test public void test10NullSafeParserChainsWithElvis() {
        assertSuccess(49, runInt("return (\"42\".toIntOrNull() ?: -1) + (\"nope\".toIntOr(7))"));
    }
}
