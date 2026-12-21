package onion.compiler.tools;

import org.junit.Test;

/**
 * A closure that never completes normally (`() -> { throw ... }`) infers a
 * bottom return, so a generic call over it is not pinned to `Object`
 * (issue #314): `Future::async(() -> { throw ... })` is a `Future[Nothing]`,
 * and `await()` on it is assignable anywhere.
 *
 * Bottom is not a usable JVM return type, so the *synthesized closure method*
 * still returns `Object`. These tests therefore assert on executed behavior,
 * not just compilation: the earlier attempts at this fix each compiled and then
 * failed the class verifier.
 */
public class ThrowOnlyClosureInferenceSpec extends ShellTest {

    // assigns the awaited result of a throw-only async to a primitive
    @Test public void test1AssignsTheAwaitedResultOfAThrowOnlyAsyncToAPrimitive() {
        // Future[Object] would reject this at compile time (E0000).
        var r = run("""
            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val f = Future::async(() -> { throw new RuntimeException("boom") })
                var caught: Int = 0
                try { val b: Int = f.await() } catch e: Exception { caught = 7 }
                return caught
              }
            }
            """, "None");
        assertSuccess(7, r);
    }

    // still compiles and runs a bare throw-only closure invoked for effect
    @Test public void test2StillCompilesAndRunsABareThrowOnlyClosureInvokedForEffect() {
        // The value is discarded, so the emitted code must pop what the erased call
        // actually leaves on the stack.
        var r = run("""
            class Test {
            public:
              static def main(args: String[]): Int {
                val f = () -> { throw new RuntimeException("boom") }
                var caught: Int = 0
                try { f.call() } catch e: Exception { caught = 1 }
                return caught
              }
            }
            """, "None");
        assertSuccess(1, r);
    }

    // assigns a throw-only closure result to a reference target
    @Test public void test3AssignsAThrowOnlyClosureResultToAReferenceTarget() {
        var r = run("""
            class Test {
            public:
              static def main(args: String[]): Int {
                val f = () -> { throw new RuntimeException("boom") }
                var caught: Int = 0
                try { val s: String = f.call() } catch e: Exception { caught = 2 }
                return caught
              }
            }
            """, "None");
        assertSuccess(2, r);
    }

    // still honors an explicit target type over the inferred bottom
    @Test public void test4StillHonorsAnExplicitTargetTypeOverTheInferredBottom() {
        var r = run("""
            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val f: Future[Int] = Future::async(() -> { throw new RuntimeException("boom") })
                var caught: Int = 0
                try { val b: Int = f.await() } catch e: Exception { caught = 3 }
                return caught
              }
            }
            """, "None");
        assertSuccess(3, r);
    }

    // leaves a value-returning closure inferring its real type
    @Test public void test5LeavesAValueReturningClosureInferringItsRealType() {
        var r = run("""
            import { onion.Future; }
            class Test {
            public:
              static def main(args: String[]): Int {
                val f = Future::async(() -> { return 40 })
                return f.await() + 2
              }
            }
            """, "None");
        assertSuccess(42, r);
    }

    // leaves a null-returning closure widening to Object
    @Test public void test6LeavesANullReturningClosureWideningToObject() {
        // Only the never-returns case keeps bottom; a null-producing body still
        // widens, since Object is its honest static type.
        var r = run("""
            class Test {
            public:
              static def main(args: String[]): String {
                val f = () -> { return null }
                val v = f.call()
                return "" + v
              }
            }
            """, "None");
        assertSuccess("null", r);
    }
}
