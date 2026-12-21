package onion.tools.readiness.benchmark

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.OptionValues

import java.util.concurrent.{CountDownLatch, ExecutorService, Executors, TimeUnit}
import java.util.concurrent.atomic.AtomicBoolean
import scala.jdk.CollectionConverters.*

class BenchmarkEngineSpec extends AnyFunSpec with Matchers with OptionValues:
  private final class SequenceClock(values: Seq[Long]) extends NanoClock:
    private val iterator = values.iterator
    override def nanoTime(): Long = iterator.next()

  private def metadata =
    ScenarioMetadata("steady-fresh:test", ScenarioKind.STEADY_FRESH, "test", "hash")

  // The timeout counts from submit, so a thread that has not started yet can
  // time out a task that never ran (#3141). Start it first, and give the
  // timeout room: the iteration blocks until the test releases it anyway.
  private val iterationTimeoutMillis = 500L

  private def started(executor: ExecutorService): ExecutorService =
    executor.submit(new Runnable { def run(): Unit = () }).get(10L, TimeUnit.SECONDS)
    executor

  private def payload =
    IterationPayload(
      Vector.empty[PhaseObservation].asJava,
      SourceMetrics(1, 1, 1L, 1),
      0
    )

  describe("BenchmarkEngine"):
    it("keeps warmups separate and summarizes only measurements"):
      var calls = 0
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload =
            calls += 1
            payload

      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(1, 2, 1000L),
        new SequenceClock(Seq(0L, 5L, 5L, 12L, 12L, 23L)),
        executor
      )
      val result = try engine.run(scenario) finally engine.close()

      calls shouldBe 3
      result.warmups.asScala.map(_.elapsedNanos) shouldBe Seq(5L)
      result.measurements.asScala.map(_.elapsedNanos) shouldBe Seq(7L, 11L)
      result.summary shouldBe BenchmarkSummary(9L, 11L, 7L, 11L)
      result.failure shouldBe null

    it("returns completed observations when a later iteration fails"):
      var calls = 0
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload =
            calls += 1
            if calls == 3 then throw new BenchmarkScenarioException("compiler failed")
            payload

      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(1, 2, 1000L),
        new SequenceClock(Seq(0L, 1L, 1L, 3L, 3L)),
        executor
      )
      val result = try engine.run(scenario) finally engine.close()

      result.warmups.size shouldBe 1
      result.measurements.size shouldBe 1
      result.summary shouldBe null
      Option(result.failure).value.category shouldBe FailureCategory.SCENARIO_FAILURE
      Option(result.failure).value.iteration shouldBe Integer.valueOf(1)

    it("marks an iteration timeout as a scenario failure"):
      val entered = new CountDownLatch(1)
      val release = new CountDownLatch(1)
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload =
            entered.countDown()
            release.await()
            payload

      val executor = started(Executors.newSingleThreadExecutor())
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(0, 1, iterationTimeoutMillis),
        new SystemNanoClock(),
        executor
      )
      val result =
        try engine.run(scenario)
        finally
          release.countDown()
          engine.close()

      entered.getCount shouldBe 0L
      Option(result.failure).value.message should include ("timed out")
      result.measurements.asScala shouldBe empty

    it("defers session cleanup when a timed-out iteration ignores interruption"):
      val entered = new CountDownLatch(1)
      val release = new CountDownLatch(1)
      val closed = new CountDownLatch(1)
      val running = new AtomicBoolean(false)
      val closeWhileRunning = new AtomicBoolean(false)
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload =
            running.set(true)
            entered.countDown()
            while release.getCount > 0L do
              try release.await(10L, TimeUnit.MILLISECONDS)
              catch case _: InterruptedException => ()
            running.set(false)
            payload

          override def close(): Unit =
            closeWhileRunning.set(running.get())
            closed.countDown()

      val executor = started(Executors.newSingleThreadExecutor())
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(0, 1, iterationTimeoutMillis),
        new SystemNanoClock(),
        executor
      )
      val result =
        try
          val observed = engine.run(scenario)
          entered.getCount shouldBe 0L
          closeWhileRunning.get() shouldBe false
          observed
        finally
          release.countDown()
          engine.close()

      closed.await(1L, TimeUnit.SECONDS) shouldBe true
      Option(result.failure).value.message should include ("timed out")

    it("rejects nonzero scenario exit codes"):
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload =
            IterationPayload(payload.phases, payload.sourceMetrics, 7)

      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(0, 1, 1000L),
        new SequenceClock(Seq(0L, 1L)),
        executor
      )
      val result = try engine.run(scenario) finally engine.close()

      result.measurements.asScala shouldBe empty
      Option(result.failure).value.category shouldBe FailureCategory.SCENARIO_FAILURE
      Option(result.failure).value.message should include ("exit code 7")

    it("classifies invalid timing data as an invalid measurement"):
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload = payload

      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(0, 1, 1000L),
        new SequenceClock(Seq(2L, 1L)),
        executor
      )
      val result = try engine.run(scenario) finally engine.close()

      result.measurements.asScala shouldBe empty
      Option(result.failure).value.category shouldBe FailureCategory.INVALID_MEASUREMENT

    it("records the effective run configuration in the scenario result"):
      val scenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata = BenchmarkEngineSpec.this.metadata
        override def open(): BenchmarkSession = new BenchmarkSession:
          override def runIteration(index: Int): IterationPayload = payload

      val config = BenchmarkRunConfig(0, 1, 1000L)
      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        config,
        new SequenceClock(Seq(0L, 1L)),
        executor
      )
      val result = try engine.run(scenario) finally engine.close()

      result.runConfig shouldBe config
