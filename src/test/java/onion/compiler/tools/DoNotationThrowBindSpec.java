package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #284: in `do[Future]`, a bind whose RHS is a throw-only lambda
 * (its body infers to bottom, widened to Object) used to leave the bound variable
 * typed Object, breaking `+` / `yield` on it. When the do block's result type is
 * declared (`val r: Future[E] = do[Future] { ... }`), the element type `E` is now
 * threaded into the throw-only bind so the bound variable is typed `E`.
 *
 * Assertions are on the main RETURN value (locale-independent).
 */
public class DoNotationThrowBindSpec extends ShellTest {
    // do[Future] with a throw-only bind (issue #284)

    // types the bound var from the declared element type so `+` type-checks
    @Test public void test1TypesTheBoundVarFromTheDeclaredElementTypeSoTypeChecks() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Future[Int] = do[Future] {
                  b <- Future::async(() -> { throw new RuntimeException("mid fail") })
                  yield b + 1
                }
                return r.getOrElse(-100)
              }
            }
            """, "DoThrowBindPlus.on");
        assertSuccess(-100, result);
    }

    // types `yield b` alone against the declared element type
    @Test public void test2TypesYieldBAloneAgainstTheDeclaredElementType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Future[Int] = do[Future] {
                  b <- Future::async(() -> { throw new RuntimeException("x") })
                  yield b
                }
                return r.getOrElse(-100)
              }
            }
            """, "DoThrowBindRet.on");
        assertSuccess(-100, result);
    }

    // keeps a value bind usable alongside a later throw-only bind
    @Test public void test3KeepsAValueBindUsableAlongsideALaterThrowOnlyBind() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Future[Int] = do[Future] {
                  a <- Future::async(() -> 10)
                  b <- Future::async(() -> { throw new RuntimeException("x") })
                  yield a + b
                }
                return r.getOrElse(-100)
              }
            }
            """, "DoThrowBindMulti.on");
        assertSuccess(-100, result);
    }

    // does not disturb a fully value-terminated do block
    @Test public void test4DoesNotDisturbAFullyValueTerminatedDoBlock() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Future[Int] = do[Future] {
                  a <- Future::async(() -> 10)
                  b <- Future::async(() -> 20)
                  yield a + b
                }
                return r.getOrElse(-100)
              }
            }
            """, "DoThrowBindSuccess.on");
        assertSuccess(30, result);
    }
    // standalone throw-only async still works (issue #284 regression guard)

    // infers the element type from the declared Future[Int]
    @Test public void test5InfersTheElementTypeFromTheDeclaredFutureInt() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val r: Future[Int] = Future::async(() -> { throw new RuntimeException("x") })
                return r.getOrElse(-100)
              }
            }
            """, "StandaloneThrowAsync.on");
        assertSuccess(-100, result);
    }
}
