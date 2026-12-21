package onion.compiler.tools;

import org.junit.Test;

/**
 * Regression for #2109: `Colls::zip` built each pair with `java.util.List.of`,
 * which throws NullPointerException on a null element, unlike every other List
 * pipeline helper (map/filter/fold/groupBy), which are plain ArrayList-backed
 * and tolerate null elements fine.
 */
public class CollsZipNullSpec extends ShellTest {
    private onion.tools.ShellOutcome runStr(String body) {
        return run("class Test {\npublic:\n  static def main(args: String[]): String {\n" + body + "\n  }\n}\n", "CollsZipNull.on");
    }
    // Colls::zip with a null element

    // pairs a null from either side instead of crashing
    @Test public void test1PairsANullFromEitherSideInsteadOfCrashing() {
        assertSuccess("ok", runStr("val a: List[String?] = [\"x\", null, \"z\"]\n" + "val b: List[Int] = [1, 2, 3]\n" + "val zipped = Colls::zip(a, b)\n" + "val pair2 = zipped[1] as List\n" + "return if zipped.size() == 3 && pair2[0] == null && (pair2[1] as Int) == 2 { \"ok\" } else { \"fail\" }"));
    }

    // pairs a null on the second list too
    @Test public void test2PairsANullOnTheSecondListToo() {
        assertSuccess("ok", runStr("val a: List[Int] = [1, 2, 3]\n" + "val b: List[String?] = [\"x\", null, \"z\"]\n" + "val zipped = Colls::zip(a, b)\n" + "val pair2 = zipped[1] as List\n" + "return if (pair2[0] as Int) == 2 && pair2[1] == null { \"ok\" } else { \"fail\" }"));
    }
}
