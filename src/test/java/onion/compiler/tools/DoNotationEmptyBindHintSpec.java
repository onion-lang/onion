package onion.compiler.tools;

import org.junit.Test;

/**
 * Tests for issue #279: a `do[Option]` bind from an under-determined empty source
 * such as `Option::none()` used to default its element type to Object, so later
 * arithmetic on the bound variable failed with E0001. The do-block's expected
 * element type `E` (from a `def f(): Option[E]` return or a `val o: Option[E]`
 * annotation) is now threaded into the bind so the bound variable is typed `E`.
 *
 * Assertions are on the main RETURN value (locale-independent).
 */
public class DoNotationEmptyBindHintSpec extends ShellTest {
    // do[Option] none-only bind element-type hint (issue #279)

    // infers the bind element type from the enclosing def return type
    @Test public void test1InfersTheBindElementTypeFromTheEnclosingDefReturnType() {
        var result = run("""

            class Test {
            public:
              static def f(): Option[Int] = do[Option] {
                x <- Option::none()
                yield x + 1
              }
              static def main(args: String[]): Int {
                return f().getOrElse(-100)
              }
            }
            """, "DoNoneDefReturn.on");
        assertSuccess(-100, result);
    }

    // infers the bind element type from a val type annotation
    @Test public void test2InfersTheBindElementTypeFromAValTypeAnnotation() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val o: Option[Int] = do[Option] {
                  x <- Option::none()
                  yield x + 1
                }
                return o.getOrElse(-100)
              }
            }
            """, "DoNoneValTyped.on");
        assertSuccess(-100, result);
    }

    // still infers a some-first bind without any hint
    @Test public void test3StillInfersASomeFirstBindWithoutAnyHint() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val o: Option[Int] = do[Option] {
                  x <- Option::some(5)
                  yield x + 1
                }
                return o.getOrElse(-100)
              }
            }
            """, "DoSomeFirst.on");
        assertSuccess(6, result);
    }

    // threads the hint through a none-only multi-bind block
    @Test public void test4ThreadsTheHintThroughANoneOnlyMultiBindBlock() {
        var result = run("""

            class Test {
            public:
              static def f(): Option[Int] = do[Option] {
                x <- Option::none()
                y <- Option::none()
                yield x + y
              }
              static def main(args: String[]): Int {
                return f().getOrElse(-100)
              }
            }
            """, "DoNoneMultiBind.on");
        assertSuccess(-100, result);
    }

    // keeps the `as Option[Int]` workaround working
    @Test public void test5KeepsTheAsOptionIntWorkaroundWorking() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): Int {
                val o: Option[Int] = do[Option] {
                  x <- (Option::none() as Option[Int])
                  yield x + 1
                }
                return o.getOrElse(-100)
              }
            }
            """, "DoNoneCastWorkaround.on");
        assertSuccess(-100, result);
    }
    // other monads keep working (issue #279 regression guard)

    // do[Future] still infers from the def return type
    @Test public void test6DoFutureStillInfersFromTheDefReturnType() {
        var result = run("""

            class Test {
            public:
              static def g(): Future[Int] = do[Future] {
                x <- Future::successful(10)
                y <- Future::successful(20)
                yield x + y
              }
              static def main(args: String[]): Int {
                return g().getOrElse(-100)
              }
            }
            """, "DoFutureDefReturn.on");
        assertSuccess(30, result);
    }
}
