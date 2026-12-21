package onion.compiler.tools;

import org.junit.Test;

/** A record component default written as `do[M] { ... }` is desugared like any other default (#3224). */
public class DoInRecordComponentDefaultSpec extends ShellTest {
    // a record component default

    // may be a do[Option] block, so a call that omits it compiles and holds the value
    @Test public void test1MayBeADoOptionBlockSoACallThatOmitsItCompilesAndHoldsTheValue() {
        var result = run("""

            import { onion.Option }
            record R(n: Int, o: Option[Int] = do[Option] { x <- Option::some(3); yield x })
            class Main {
            public:
              static def main(args: String[]): String {
                val r: R = new R(1)
                return "#{r.n()} #{r.o().get()}"
              }
            }
            """, "None");
        assertSuccess("1 3", result);
    }
}
