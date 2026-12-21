package onion.compiler.tools;

import org.junit.Test;

public class TryWithResourcesSpec extends ShellTest {
    // try-with-resources statement

    // should close AutoCloseable resource automatically
    @Test public void test1ShouldCloseAutoCloseableResourceAutomatically() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class SimpleResource conforms AutoCloseable {
              var result: StringBuilder;
            public:
              def this(r: StringBuilder) {
                this.result = r;
              }
              def close(): Unit {
                this.result.append("closed");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val result = new StringBuilder();
                try (val res = new SimpleResource(result)) {
                  result.append("working,");
                }
                return result.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("working,closed", result);
    }

    // should close single resource
    @Test public void test2ShouldCloseSingleResource() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class MyCloseable conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closed");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                log.append("start,");
                try (val a = new MyCloseable(log)) {
                  log.append("try,");
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("start,try,closed", result);
    }

    // should close resource before catch block executes
    @Test public void test3ShouldCloseResourceBeforeCatchBlockExecutes() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class MyCloseable conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("close,");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try (val res = new MyCloseable(log)) {
                  log.append("try,");
                  throw new RuntimeException("error");
                } catch e: RuntimeException {
                  log.append("catch");
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("try,close,catch", result);
    }

    // should execute finally after resource close
    @Test public void test4ShouldExecuteFinallyAfterResourceClose() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class MyCloseable conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("close,");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try (val res = new MyCloseable(log)) {
                  log.append("try,");
                } finally {
                  log.append("finally");
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("try,close,finally", result);
    }

    // should close resource even when exception is thrown
    @Test public void test5ShouldCloseResourceEvenWhenExceptionIsThrown() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class MyCloseable conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closed");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  try (val res = new MyCloseable(log)) {
                    throw new RuntimeException("error");
                  }
                } catch e: RuntimeException {
                  // Outer catch
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("closed", result);
    }

    // should allow calling methods on resource variable
    @Test public void test6ShouldAllowCallingMethodsOnResourceVariable() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class MyResource conforms AutoCloseable {
              var name: String;
            public:
              def this(n: String) {
                this.name = n;
              }
              def getName(): String {
                return this.name;
              }
              def close(): Unit {
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                try (val res = new MyResource("hello")) {
                  return res.getName();
                }
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("hello", result);
    }

    // should close multiple resources in reverse order
    @Test public void test7ShouldCloseMultipleResourcesInReverseOrder() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class Resource1 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("1,");
              }
            }
            class Resource2 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("2,");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try (val r1 = new Resource1(log); val r2 = new Resource2(log)) {
                  log.append("try,");
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // Resources should be closed in reverse order: r2 first, then r1
        assertSuccess("try,2,1,", result);
    }

    // should still close an earlier-declared resource when a later resource's close() throws (normal completion)
    @Test public void test8ShouldStillCloseAnEarlierDeclaredResourceWhenALaterResourceSCloseThrowsNormalCompleti() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class Resource1 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("1,");
              }
            }
            class Resource2 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("2closing,");
                throw new RuntimeException("boom2");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  try (val r1 = new Resource1(log); val r2 = new Resource2(log)) {
                    log.append("try,");
                  }
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // r2 closes first (and throws), but r1 must still be closed afterward instead of being leaked.
        assertSuccess("try,2closing,1,caught:boom2", result);
    }

    // should still close an earlier-declared resource, and keep the body's exception as primary, when both the body and a later resource's close() throw
    @Test public void test9ShouldStillCloseAnEarlierDeclaredResourceAndKeepTheBodySExceptionAsPrimaryWhenBothThe() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class Resource1 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("1,");
              }
            }
            class Resource2 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("2closing,");
                throw new RuntimeException("closeFail2");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  try (val r1 = new Resource1(log); val r2 = new Resource2(log)) {
                    log.append("try,");
                    throw new RuntimeException("bodyfail");
                  }
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // The body's exception ("bodyfail") stays the one that propagates; r1 must still be
        // closed even though r2's close() failed first, and even though a body exception was
        // already in flight.
        assertSuccess("try,2closing,1,caught:bodyfail", result);
    }

    // should still close an earlier-declared resource when a later resource's close() throws and the try itself has a catch clause
    @Test public void test10ShouldStillCloseAnEarlierDeclaredResourceWhenALaterResourceSCloseThrowsAndTheTryItsel() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class Resource1 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("1,");
              }
            }
            class Resource2 conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("2closing,");
                throw new RuntimeException("closeFail2");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try (val r1 = new Resource1(log); val r2 = new Resource2(log)) {
                  log.append("try,");
                  throw new RuntimeException("bodyfail");
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("try,2closing,1,caught:bodyfail", result);
    }

    // should route a close() exception to the try's own catch clause when the body completes normally
    @Test public void test11ShouldRouteACloseExceptionToTheTrySOwnCatchClauseWhenTheBodyCompletesNormally() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class FailingResource conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closing,");
                throw new RuntimeException("closeFail");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try (val r = new FailingResource(log)) {
                  log.append("try,");
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // Per JLS 14.20.3, a close() failure on normal completion is subject to the
        // try statement's own catch clauses, exactly like a body exception would be --
        // it must not silently bypass them and propagate uncaught.
        assertSuccess("try,closing,caught:closeFail", result);
    }

    // should still run the try's own finally block when a close() exception occurs on normal completion
    @Test public void test12ShouldStillRunTheTrySOwnFinallyBlockWhenACloseExceptionOccursOnNormalCompletion() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class FailingResource conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closing,");
                throw new RuntimeException("closeFail");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  try (val r = new FailingResource(log)) {
                    log.append("try,");
                  } finally {
                    log.append("finally,");
                  }
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // The finally block must run even though nothing but the resource close
        // itself failed -- it must not be skipped just because there was no catch
        // clause on the try-with-resources statement to route the exception through.
        assertSuccess("try,closing,finally,caught:closeFail", result);
    }

    // should close a resource only once when a `return` inside the try body races a failing close() (no catch/finally)
    @Test public void test13ShouldCloseAResourceOnlyOnceWhenAReturnInsideTheTryBodyRacesAFailingCloseNoCatchFinal() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class FailingResource conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closing,");
                throw new RuntimeException("closeFail");
              }
            }
            class Test {
            public:
              static def helper(log: StringBuilder): String {
                try (val r = new FailingResource(log)) {
                  log.append("try,");
                  return "unreachable";
                }
              }
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  helper(log);
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // A `return` inside the try body must run the same resource-close path as
        // normal completion -- close() must be attempted exactly once, not once on
        // the return's own early-exit path and again when the resulting exception
        // reaches the try's exception handler.
        assertSuccess("try,closing,caught:closeFail", result);
    }

    // should close a resource only once when a `return` inside the try body races a failing close() (with finally, no catch)
    @Test public void test14ShouldCloseAResourceOnlyOnceWhenAReturnInsideTheTryBodyRacesAFailingCloseWithFinallyN() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class FailingResource conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closing,");
                throw new RuntimeException("closeFail");
              }
            }
            class Test {
            public:
              static def helper(log: StringBuilder): String {
                try (val r = new FailingResource(log)) {
                  log.append("try,");
                  return "unreachable";
                } finally {
                  log.append("finally,");
                }
              }
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  helper(log);
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("try,closing,finally,caught:closeFail", result);
    }

    // should close a resource only once when a `return` inside the try body races a failing close() (with catch and finally)
    @Test public void test15ShouldCloseAResourceOnlyOnceWhenAReturnInsideTheTryBodyRacesAFailingCloseWithCatchAnd() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class FailingResource conforms AutoCloseable {
              var log: StringBuilder;
            public:
              def this(l: StringBuilder) {
                this.log = l;
              }
              def close(): Unit {
                this.log.append("closing,");
                throw new RuntimeException("closeFail");
              }
            }
            class Test {
            public:
              static def helper(log: StringBuilder): String {
                try (val r = new FailingResource(log)) {
                  log.append("try,");
                  return "unreachable";
                } catch e: IllegalStateException {
                  log.append("wrong-catch,");
                  return "wrong";
                } finally {
                  log.append("finally,");
                }
              }
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  helper(log);
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // The close() failure (a RuntimeException) doesn't match the declared catch
        // type (IllegalStateException), so it falls through to the catch-all rethrow
        // path -- which must also only attempt the close once.
        assertSuccess("try,closing,finally,caught:closeFail", result);
    }

    // should still close an earlier resource when a later resource's own initializer throws (no catch/finally)
    @Test public void test16ShouldStillCloseAnEarlierResourceWhenALaterResourceSOwnInitializerThrowsNoCatchFinall() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class LoggingResource conforms AutoCloseable {
              var log: StringBuilder;
              var name: String;
            public:
              def this(l: StringBuilder, n: String) {
                this.log = l;
                this.name = n;
              }
              def close(): Unit {
                this.log.append("closed:" + this.name + ",");
              }
            }
            class FailingInit {
            public:
              static def make(log: StringBuilder): LoggingResource {
                log.append("initFail,");
                throw new RuntimeException("initFail");
              }
            }
            class Test {
            public:
              static def helper(log: StringBuilder): String {
                try (val r1 = new LoggingResource(log, "r1"); val r2 = FailingInit::make(log)) {
                  log.append("unreachable,");
                  return "unreachable";
                }
              }
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  helper(log);
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // r2's own initializer throws before r2 is ever assigned, but r1 was already
        // successfully initialized -- per JLS 14.20.3.1, resource initialization is
        // part of the guarded region, so an already-open r1 must still be closed
        // (in reverse declaration order) even though the exception never reaches a
        // user-written catch/finally on this try statement.
        assertSuccess("initFail,closed:r1,caught:initFail", result);
    }

    // should route a resource initializer's exception through the try's own catch/finally
    @Test public void test17ShouldRouteAResourceInitializerSExceptionThroughTheTrySOwnCatchFinally() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class LoggingResource conforms AutoCloseable {
              var log: StringBuilder;
              var name: String;
            public:
              def this(l: StringBuilder, n: String) {
                this.log = l;
                this.name = n;
              }
              def close(): Unit {
                this.log.append("closed:" + this.name + ",");
              }
            }
            class FailingInit {
            public:
              static def make(log: StringBuilder): LoggingResource {
                log.append("initFail,");
                throw new RuntimeException("initFail");
              }
            }
            class Test {
            public:
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try (val r1 = new LoggingResource(log, "r1"); val r2 = FailingInit::make(log)) {
                  log.append("unreachable,");
                } catch e: RuntimeException {
                  log.append("caught:" + e.message() + ",");
                } finally {
                  log.append("finally");
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        // Unlike the previous case, this try statement has its own catch/finally --
        // the initializer's exception must reach them exactly as a body exception
        // would, not bypass them and propagate straight out of the method.
        assertSuccess("initFail,closed:r1,caught:initFail,finally", result);
    }

    // should run the try's own finally when a resource initializer throws (no catch)
    @Test public void test18ShouldRunTheTrySOwnFinallyWhenAResourceInitializerThrowsNoCatch() {
        var result = run("""

            import { java.lang.AutoCloseable; }
            class LoggingResource conforms AutoCloseable {
              var log: StringBuilder;
              var name: String;
            public:
              def this(l: StringBuilder, n: String) {
                this.log = l;
                this.name = n;
              }
              def close(): Unit {
                this.log.append("closed:" + this.name + ",");
              }
            }
            class FailingInit {
            public:
              static def make(log: StringBuilder): LoggingResource {
                log.append("initFail,");
                throw new RuntimeException("initFail");
              }
            }
            class Test {
            public:
              static def helper(log: StringBuilder): String {
                try (val r1 = new LoggingResource(log, "r1"); val r2 = FailingInit::make(log)) {
                  log.append("unreachable,");
                  return "unreachable";
                } finally {
                  log.append("finally,");
                }
              }
              static def main(args: String[]): String {
                val log = new StringBuilder();
                try {
                  helper(log);
                } catch e: RuntimeException {
                  log.append("caught:" + e.message());
                }
                return log.toString();
              }
            }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("initFail,closed:r1,finally,caught:initFail", result);
    }

    // should let the catch body use the exception at its declared type
    @Test public void test19ShouldLetTheCatchBodyUseTheExceptionAtItsDeclaredType() {
        // The close before the catch body stored its own failure into the caught
        // exception's slot, so the slot was a Throwable to the verifier: VerifyError.
        var result = run("""

            import { java.io.ByteArrayInputStream; java.io.IOException; }
            class Test {
            public:
              static def why(e: IOException): String = "io:" + e.getMessage()
              static def first(data: Byte[]): String {
                try (val in = new ByteArrayInputStream(data)) {
                  return "read:" + in.read()
                } catch e: IOException {
                  return why(e)
                }
              }
              static def failing(): String {
                var text = "none"
                try (val in = new ByteArrayInputStream(new Byte[1])) {
                  throw new IOException("boom")
                } catch e: IOException {
                  text = why(e)
                }
                return text
              }
              static def main(args: String[]): String = first(new Byte[1]) + "," + failing()
            }
            """, "TryWithResourcesCatchType.on");
        assertSuccess("read:0,io:boom", result);
    }
}
