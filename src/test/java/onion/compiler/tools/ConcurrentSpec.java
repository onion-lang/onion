package onion.compiler.tools;

import org.junit.Test;

/**
 * `onion.Concurrent`: bounded parallelism and the pieces needed to use it safely.
 *
 * `Future` could already run one thing off the current thread, but there was no way to
 * bound how many run at once, to share a counter between them, to hold a lock, or to hand
 * work from one thread to another.
 *
 * Every case here is deterministic: the assertions are about results and totals, never
 * about which task finished first.
 */
public class ConcurrentSpec extends ShellTest {
    // Concurrent.Pool

    // returns results in the input's order, not in the order they finished
    @Test public void test1ReturnsResultsInTheInputSOrderNotInTheOrderTheyFinished() {
        // The point of the guarantee: the second element sleeps longest, so an
        // implementation collecting completions would put it last.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val pool = Concurrent::pool(4)
                val out = pool.mapAll([30, 10, 20], (delayObj) -> {
                  val delay = (delayObj as Integer).intValue()
                  Timing::sleep(delay)
                  return "t" + delay
                })
                pool.close()
                return out[0] + "," + out[1] + "," + out[2]
              }
            }
            """, "ConcurrentOrder.on");
        assertSuccess("t30,t10,t20", result);
    }

    // runs work off the caller's thread and hands back a Future
    @Test public void test2RunsWorkOffTheCallerSThreadAndHandsBackAFuture() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val pool = Concurrent::pool(2)
                val a = pool.submit(() -> 6)
                val b = pool.submit(() -> 7)
                val total = (a.await() as Integer).intValue() * (b.await() as Integer).intValue()
                pool.close()
                return "" + total
              }
            }
            """, "ConcurrentSubmit.on");
        assertSuccess("42", result);
    }

    // reports a failing task instead of hanging or losing it
    @Test public void test3ReportsAFailingTaskInsteadOfHangingOrLosingIt() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val pool = Concurrent::pool(2)
                try {
                  pool.mapAll([1, 2, 3], (n) -> {
                    if (n as Integer).intValue() == 2 { throw new RuntimeException("bad element") }
                    return n
                  })
                  pool.close()
                  return "no failure surfaced"
                } catch e: Exception {
                  pool.close()
                  if e.getMessage().contains("bad element") { return "reported" }
                  return e.getMessage()
                }
              }
            }
            """, "ConcurrentFailure.on");
        assertSuccess("reported", result);
    }

    // submit after close reports a Concurrent message, not a raw JDK RejectedExecutionException
    @Test public void test4SubmitAfterCloseReportsAConcurrentMessageNotARawJDKRejectedExecutionException() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val pool = Concurrent::pool(1)
                pool.close()
                try {
                  pool.submit(() -> 1)
                  return "no failure surfaced"
                } catch e: Exception {
                  return e.getMessage()
                }
              }
            }
            """, "ConcurrentSubmitAfterClose.on");
        assertSuccess("Concurrent: the pool is closed", result);
    }

    // mapAll after close reports a Concurrent message, not a raw JDK RejectedExecutionException
    @Test public void test5MapAllAfterCloseReportsAConcurrentMessageNotARawJDKRejectedExecutionException() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val pool = Concurrent::pool(1)
                pool.close()
                try {
                  pool.mapAll([1, 2, 3], (n) -> n)
                  return "no failure surfaced"
                } catch e: Exception {
                  return e.getMessage()
                }
              }
            }
            """, "ConcurrentMapAllAfterClose.on");
        assertSuccess("Concurrent: the pool is closed", result);
    }

    // infers a numeric lambda parameter's type from the list, like Colls.map does
    @Test public void test6InfersANumericLambdaParameterSTypeFromTheListLikeCollsMapDoes() {
        // mapAll's own class doc shows `pool.mapAll(urls) { url -> Http::get(url) }` with no
        // param annotation; that compiles today only because `+` tolerates Object. A numeric
        // operator does not, so an untyped lambda param must infer as the list's element type.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val pool = Concurrent::pool(2)
                val out: List[Int] = pool.mapAll([1, 2, 3], (x) -> x * x)
                pool.close()
                return "" + out[0] + "," + out[1] + "," + out[2]
              }
            }
            """, "ConcurrentMapAllInference.on");
        assertSuccess("1,4,9", result);
    }
    // Concurrent.Counter

    // does not lose increments under contention
    @Test public void test7DoesNotLoseIncrementsUnderContention() {
        // A plain `var` here would end below 4000 on any real machine; that is the whole
        // reason the type exists.
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val counter = Concurrent::counter()
                val pool = Concurrent::pool(4)
                pool.mapAll([1, 2, 3, 4], (ignored) -> {
                  var i: Int = 0
                  while i < 1000 {
                    counter.increment()
                    i = i + 1
                  }
                  return 0
                })
                pool.close()
                return "" + counter.get()
              }
            }
            """, "ConcurrentCounter.on");
        assertSuccess("4000", result);
    }
    // Concurrent.Lock

    // releases the lock even when the body throws
    @Test public void test8ReleasesTheLockEvenWhenTheBodyThrows() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val lock = Concurrent::lock()
                try {
                  lock.withLock(() -> { throw new RuntimeException("inside") })
                } catch e: Exception {
                  // Ignored: what matters is whether the lock survived it.
                }
                if lock.tryAcquire() { lock.release(); return "released" }
                return "leaked"
              }
            }
            """, "ConcurrentLock.on");
        assertSuccess("released", result);
    }

    // explains a release() the caller does not hold, instead of a bare JDK exception (#3511)
    @Test public void test9ExplainsAReleaseTheCallerDoesNotHoldInsteadOfABareJDKException3511() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val lock = Concurrent::lock()
                try {
                  lock.release()
                } catch e: IllegalStateException {
                  return e.message()
                }
                return "no exception"
              }
            }
            """, "ConcurrentLockRelease.on");
        assertSuccess("Concurrent: release() without a matching acquire() on this thread", result);
    }
    // Concurrent.Channel

    // hands items from one thread to another
    @Test public void test10HandsItemsFromOneThreadToAnother() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val chan = Concurrent::channel(4)
                val pool = Concurrent::pool(1)
                val producer = pool.submit(() -> {
                  chan.send("one")
                  chan.send("two")
                  return "sent"
                })
                val first = chan.receive()
                val second = chan.receive()
                producer.await()
                pool.close()
                return first + "," + second
              }
            }
            """, "ConcurrentChannel.on");
        assertSuccess("one,two", result);
    }

    // times out rather than blocking forever on an empty channel
    @Test public void test11TimesOutRatherThanBlockingForeverOnAnEmptyChannel() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val chan = Concurrent::channel(1)
                val nothing = chan.receiveTimeout(50)
                if nothing == null { return "timed out" }
                return "got " + nothing
              }
            }
            """, "ConcurrentChannelTimeout.on");
        assertSuccess("timed out", result);
    }

    // receive returns null once a closed channel is drained, so a consumer loop ends
    @Test public void test12ReceiveReturnsNullOnceAClosedChannelIsDrainedSoAConsumerLoopEnds() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val chan = Concurrent::channel(4)
                val producer: Thread = new Thread(() -> {
                  for var i: Int = 0; i < 5; i++ { chan.send(i) }
                  chan.close()
                })
                producer.start()
                var total: Int = 0
                while true {
                  val item = chan.receive()
                  if item == null { break }
                  total = total + (item as Int)
                }
                producer.join()
                return "total=" + total + " after=" + chan.receive()
              }
            }
            """, "ConcurrentChannelClose.on");
        assertSuccess("total=10 after=null", result);
    }

    // refuses null, which would be indistinguishable from an empty receive
    @Test public void test13RefusesNullWhichWouldBeIndistinguishableFromAnEmptyReceive() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val chan = Concurrent::channel(1)
                try {
                  chan.send(null)
                  return "accepted null"
                } catch e: Exception {
                  return "refused"
                }
              }
            }
            """, "ConcurrentChannelNull.on");
        assertSuccess("refused", result);
    }

    // carries one element type: a typed channel's receive needs no cast
    @Test public void test14CarriesOneElementTypeATypedChannelSReceiveNeedsNoCast() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val names: Concurrent.Channel[String] = Concurrent::channel(4)
                names.send("ada")
                val ints = Concurrent::channel[Int](4)
                ints.send(2)
                ints.send(3)
                var sum = 0
                sum += ints.receive()
                val rest: List[Int] = ints.drain()
                return names.receive().length + "," + sum + "," + rest[0]
              }
            }
            """, "ConcurrentTypedChannel.on");
        assertSuccess("3,2,3", result);
    }

    // rejects a send of the wrong type on a typed channel at compile time
    @Test public void test15RejectsASendOfTheWrongTypeOnATypedChannelAtCompileTime() {
        var result = run("""

            val ch: Concurrent.Channel[String] = Concurrent::channel(4)
            ch.send(42)
            """, "ConcurrentTypedChannelSend.on");
        assertFailure(-1, result);
    }

    // still accepts mixed values on a channel with no element type
    @Test public void test16StillAcceptsMixedValuesOnAChannelWithNoElementType() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val ch = Concurrent::channel(4)
                ch.send("x")
                ch.send(42)
                return "" + ch.receive() + ch.receive()
              }
            }
            """, "ConcurrentUntypedChannel.on");
        assertSuccess("x42", result);
    }
}
