package onion.tools.readiness.benchmark

import onion.Json
import onion.tools.readiness.policy.{
  AbsolutePerformanceCheck,
  AbsolutePerformanceEvaluation,
  PolicyCheckStatus,
  PolicyOverallStatus
}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import scala.jdk.CollectionConverters.*

class BenchmarkRenderSpec extends AnyFunSpec with Matchers:
  private val scenario =
    ScenarioResult(
      ScenarioMetadata(
        "steady-fresh:onionc:hello",
        ScenarioKind.STEADY_FRESH,
        "run/Hello.on",
        "abc"
      ),
      BenchmarkRunConfig(0, 1, 30000L),
      Vector.empty[IterationObservation].asJava,
      Vector(
        IterationObservation(
          0,
          ObservationKind.MEASUREMENT,
          1000000L,
          Vector(PhaseObservation("Parsing", 100L, 1, 1)).asJava,
          SourceMetrics(1, 1, 10L, 1),
          0
        )
      ).asJava,
      BenchmarkSummary(1000000L, 1000000L, 1000000L, 1000000L),
      null
    )

  private val report =
    PerformanceBenchmarkReport(
      PerformanceBenchmarkReport.currentSchemaVersion(),
      "2026-07-24T00:00:00Z",
      GitMetadata("deadbeef", false),
      EnvironmentMetadata(
        "Eclipse Adoptium",
        "21",
        "Linux",
        "amd64",
        "ubuntu",
        "24.04",
        2,
        4294967296L,
        2147483648L,
        Vector("G1 Young Generation", "G1 Old Generation").asJava,
        Vector("-Xmx2g").asJava
      ),
      BenchmarkRunConfig(0, 1, 30000L),
      Vector(scenario).asJava,
      Vector.empty[BenchmarkFailure].asJava,
      AbsolutePerformanceEvaluation(
        true,
        "reference environment matched",
        Vector(
          AbsolutePerformanceCheck(
            "steady-fresh:onionc:hello",
            PolicyCheckStatus.PASS,
            java.lang.Long.valueOf(1000000L),
            java.lang.Long.valueOf(1000000L),
            150000000L,
            300000000L,
            "within absolute ceiling"
          )
        ).asJava,
        PolicyOverallStatus.PASS
      )
    )

  describe("BenchmarkRender"):
    it("writes schema-versioned JSON with raw nanosecond observations"):
      val json = BenchmarkRender.json(report)
      Json.parseOrNull(json) should not be null
      PerformanceBenchmarkReport.currentSchemaVersion() shouldBe 3
      json should include ("\"schemaVersion\": 3")
      json should include ("\"elapsedNanos\": 1000000")
      json should include ("\"kind\": \"steady-fresh\"")
      json should include ("\"runConfig\"")
      json should include ("\"warmupIterations\": 0")
      json should include ("\"osReleaseId\": \"ubuntu\"")
      json should include ("\"osReleaseVersion\": \"24.04\"")
      json should include ("\"totalMemoryBytes\": 4294967296")
      json should include ("\"overallStatus\": \"pass\"")
      json should include ("\"medianCeilingNanos\": 150000000")
      json should not include "elapsedMillis"

    it("renders a concise human summary in milliseconds"):
      val text = BenchmarkRender.text(report)
      text should include ("steady-fresh:onionc:hello")
      text should include ("median=1.00ms")
      text should include ("p95=1.00ms")
      text should include ("1 measured")
      text should include ("absolute-policy=pass")
      text should include ("reference-lane=true")
