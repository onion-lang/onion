package onion.compiler.tools;

import org.junit.Test;

/**
 * A lambda passed to an overloaded Java SAM target (ExecutorService.submit,
 * which accepts both Runnable and Callable) is disambiguated by the lambda's
 * body: a value-returning lambda binds Callable, a void one binds Runnable.
 * This used to fail with E0006 (ambiguous — matches both), a real-world
 * Java-interop pain point; it is now resolved by the bidirectional-inference /
 * closure-return analysis (#232 / #233 / #256). This spec guards against a
 * regression of that behavior.
 */
public class ExecutorSubmitSamSpec extends ShellTest {

    // binds submit(() -> value) to Callable and returns the computed value
    @Test public void test1BindsSubmitValueToCallableAndReturnsTheComputedValue() {
        assertSuccess(42, run("import { java.util.concurrent.* }\ndef main(args: String[]): Int { val ex = Executors::newSingleThreadExecutor()\n val f = ex.submit(() -> 6 * 7)\n val r = f.get()\n ex.shutdown()\n return r }", "None"));
    }

    // binds submit(() -> { void }) to Runnable
    @Test public void test2BindsSubmitVoidToRunnable() {
        assertSuccess("ok", run("import { java.util.concurrent.* }\ndef main(args: String[]): String { val ex = Executors::newSingleThreadExecutor()\n val f = ex.submit(() -> { val x = 1 })\n f.get()\n ex.shutdown()\n return \"ok\" }", "None"));
    }

    // supports CompletableFuture::supplyAsync with a value lambda
    @Test public void test3SupportsCompletableFutureSupplyAsyncWithAValueLambda() {
        assertSuccess(7, run("import { java.util.concurrent.* }\ndef main(args: String[]): Int { return CompletableFuture::supplyAsync(() -> 7).get() }", "None"));
    }
}
