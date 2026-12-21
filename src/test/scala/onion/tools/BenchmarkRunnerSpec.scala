package onion.tools

import onion.tools.readiness.benchmark.{
  BenchmarkFailure,
  BenchmarkOptions,
  BenchmarkOutputFormat,
  BenchmarkRunConfig,
  BenchmarkScenario,
  BenchmarkSession,
  EnvironmentMetadata,
  FailureCategory,
  GitMetadata,
  IterationPayload,
  PerformanceBenchmarkReport,
  PhaseObservation,
  ScenarioKind,
  ScenarioMetadata,
  ScenarioResult,
  SourceMetrics
}
import onion.tools.readiness.policy.{
  AbsolutePerformanceCheck,
  AbsolutePerformanceEvaluation,
  PolicyOverallStatus
}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import java.nio.file.Files
import scala.jdk.CollectionConverters.*

class BenchmarkRunnerSpec extends AnyFunSpec with Matchers:
  private def report(
    policyStatus: PolicyOverallStatus,
    referenceLane: Boolean
  ): PerformanceBenchmarkReport =
    PerformanceBenchmarkReport(
      PerformanceBenchmarkReport.currentSchemaVersion(),
      "2026-07-24T00:00:00Z",
      GitMetadata("deadbeef", false),
      EnvironmentMetadata(
        "test",
        "21",
        "Linux",
        "amd64",
        "unknown",
        "unknown",
        2,
        0L,
        1L,
        Vector("test").asJava,
        Vector.empty[String].asJava
      ),
      BenchmarkRunConfig(0, 1, 1000L),
      Vector.empty[ScenarioResult].asJava,
      Vector.empty[BenchmarkFailure].asJava,
      AbsolutePerformanceEvaluation(
        referenceLane,
        "test",
        Vector.empty[AbsolutePerformanceCheck].asJava,
        policyStatus
      )
    )

  describe("PerformanceBenchmarkReport policy outcome"):
    it("keeps a successful non-reference report informational"):
      val result = report(
        PolicyOverallStatus.INFORMATIONAL,
        referenceLane = false
      )

      result.policy.overallStatus shouldBe PolicyOverallStatus.INFORMATIONAL
      result.succeeded shouldBe true

    it("fails a report whose reference policy failed"):
      val result = report(PolicyOverallStatus.FAIL, referenceLane = true)

      result.policy.overallStatus shouldBe PolicyOverallStatus.FAIL
      result.succeeded shouldBe false

  describe("BenchmarkRunner.buildReport"):
    it("returns a structured invalid-measurement report when workloads are missing"):
      val root = Files.createTempDirectory("onion-benchmark-missing-workloads")
      val options = BenchmarkOptions(
        BenchmarkRunConfig(0, 1, 1000L),
        root.resolve("report.json"),
        BenchmarkOutputFormat.TEXT,
        null
      )

      val report = BenchmarkRunner.buildReport(root, options)

      report.succeeded shouldBe false
      report.scenarios.asScala shouldBe empty
      report.failures.asScala.map(_.category) should contain (
        FailureCategory.INVALID_MEASUREMENT
      )
      report.failures.asScala.map(_.message).mkString(" ") should include (
        "workload source does not exist"
      )

    it("uses scenario warmups unless the CLI overrides them"):
      val processScenario = new BenchmarkScenario:
        override def metadata(): ScenarioMetadata =
          ScenarioMetadata("process", ScenarioKind.PROCESS_COLD, "test", "hash")
        override def defaultWarmupIterations(): Int = 3
        override def open(): BenchmarkSession =
          throw new UnsupportedOperationException()

      BenchmarkRunner.effectiveConfig(
        processScenario,
        BenchmarkOptions.defaults()
      ).warmupIterations shouldBe 3

      val overrideOptions =
        BenchmarkOptions.parse(Array("--warmups", "0")).options
      BenchmarkRunner.effectiveConfig(
        processScenario,
        overrideOptions
      ).warmupIterations shouldBe 0

    it("runs and records each scenario with its effective configuration"):
      def scenario(
        id: String,
        kind: ScenarioKind,
        warmups: Int
      ): BenchmarkScenario =
        new BenchmarkScenario:
          override def metadata(): ScenarioMetadata =
            ScenarioMetadata(id, kind, "test", "hash")
          override def defaultWarmupIterations(): Int = warmups
          override def open(): BenchmarkSession = new BenchmarkSession:
            override def runIteration(index: Int): IterationPayload =
              IterationPayload(
                Vector.empty[PhaseObservation].asJava,
                SourceMetrics(1, 1, 1L, 1),
                0
              )

      val scenarios = Vector(
        scenario("process", ScenarioKind.PROCESS_COLD, 3),
        scenario("steady", ScenarioKind.STEADY_FRESH, 8)
      )
      val options = BenchmarkOptions.defaults().copy(
        BenchmarkRunConfig(8, 1, 1000L),
        BenchmarkOptions.defaults().output,
        BenchmarkOutputFormat.TEXT,
        null
      )

      val results =
        BenchmarkRunner.runScenarios(scenarios.asJava, options).asScala.toVector

      results.map(_.runConfig.warmupIterations) shouldBe Vector(3, 8)
      results.map(_.warmups.size) shouldBe Vector(3, 8)
