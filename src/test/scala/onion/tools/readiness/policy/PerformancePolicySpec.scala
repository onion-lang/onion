package onion.tools.readiness.policy

import onion.tools.readiness.benchmark.*
import org.scalatest.OptionValues
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import scala.jdk.CollectionConverters.*

class PerformancePolicySpec
    extends AnyFunSpec
    with Matchers
    with OptionValues:
  private val fourGiB = 4L * 1024L * 1024L * 1024L
  private val twoGiB = 2L * 1024L * 1024L * 1024L

  private def environment(
    javaVendor: String = "Eclipse Adoptium",
    javaVersion: String = "21.0.11",
    osName: String = "Linux",
    osArch: String = "amd64",
    osReleaseId: String = "ubuntu",
    osReleaseVersion: String = "24.04",
    processors: Int = 2,
    totalMemoryBytes: Long = fourGiB,
    maxHeapBytes: Long = twoGiB,
    garbageCollectors: Vector[String] =
      Vector("G1 Young Generation", "G1 Old Generation"),
    jvmArguments: Vector[String] = Vector("-Xmx2g", "-XX:+UseG1GC")
  ): EnvironmentMetadata =
    EnvironmentMetadata(
      javaVendor,
      javaVersion,
      osName,
      osArch,
      osReleaseId,
      osReleaseVersion,
      processors,
      totalMemoryBytes,
      maxHeapBytes,
      garbageCollectors.asJava,
      jvmArguments.asJava
    )

  private val reference = environment()

  private def scenario(
    budget: PerformanceBudget,
    medianNanos: Long = -1L,
    p95Nanos: Long = -1L,
    failure: Option[BenchmarkFailure] = None
  ): ScenarioResult =
    val kind =
      if budget.scenarioId.startsWith("process-cold") then ScenarioKind.PROCESS_COLD
      else if budget.scenarioId.startsWith("persistent-session") then
        ScenarioKind.PERSISTENT_SESSION
      else if budget.scenarioId.startsWith("multi-file") then ScenarioKind.MULTI_FILE
      else ScenarioKind.STEADY_FRESH
    val median =
      if medianNanos < 0L then budget.medianCeilingNanos else medianNanos
    val p95 = if p95Nanos < 0L then budget.p95CeilingNanos else p95Nanos
    ScenarioResult(
      ScenarioMetadata(
        budget.scenarioId,
        kind,
        "test workload",
        "hash"
      ),
      BenchmarkRunConfig(0, 1, 30000L),
      Vector.empty[IterationObservation].asJava,
      Vector.empty[IterationObservation].asJava,
      if failure.isEmpty then BenchmarkSummary(median, p95, median, p95)
      else null,
      failure.orNull
    )

  private def budgets: Vector[PerformanceBudget] =
    AbsolutePerformancePolicy.budgets().asScala.toVector

  private def atCeilings: Vector[ScenarioResult] =
    budgets.map(scenario(_))

  private def evaluate(
    environment: EnvironmentMetadata,
    scenarios: Vector[ScenarioResult]
  ): AbsolutePerformanceEvaluation =
    AbsolutePerformancePolicy.evaluate(environment, scenarios.asJava)

  describe("AbsolutePerformancePolicy reference lane"):
    it("recognizes only the complete reference environment"):
      AbsolutePerformancePolicy.isReferenceLane(reference) shouldBe true

      val nonReference = Vector(
        environment(osName = "Mac OS X"),
        environment(osReleaseId = "debian"),
        environment(osReleaseVersion = "22.04"),
        environment(osArch = "aarch64"),
        environment(javaVendor = "Oracle Corporation"),
        environment(javaVersion = "17.0.12"),
        environment(processors = 3),
        environment(totalMemoryBytes = fourGiB + 1L),
        environment(maxHeapBytes = twoGiB - 1L),
        environment(garbageCollectors = Vector("ZGC"))
      )

      nonReference.foreach { environment =>
        withClue(environment) {
          AbsolutePerformancePolicy.isReferenceLane(environment) shouldBe false
        }
      }

  describe("AbsolutePerformancePolicy.evaluate"):
    it("passes every result exactly at its inclusive ceiling"):
      val result =
        evaluate(reference, atCeilings)

      result.referenceLane shouldBe true
      result.overallStatus shouldBe PolicyOverallStatus.PASS
      result.checks.asScala should have size 5
      all(result.checks.asScala.map(_.status)) shouldBe PolicyCheckStatus.PASS

    it("fails a median that exceeds its ceiling by one nanosecond"):
      val hello =
        budgets
          .find(_.scenarioId == "steady-fresh:onionc:hello")
          .value
      val scenarios =
        atCeilings.map {
          case result if result.metadata.id == hello.scenarioId =>
            scenario(hello, medianNanos = hello.medianCeilingNanos + 1L)
          case result => result
        }

      val result =
        evaluate(reference, scenarios)
      val check = result.checks.asScala.find(_.scenarioId == hello.scenarioId).value

      result.overallStatus shouldBe PolicyOverallStatus.FAIL
      check.status shouldBe PolicyCheckStatus.FAIL
      check.message should include ("median")

    it("fails a p95 that exceeds its ceiling by one nanosecond"):
      val repl =
        budgets
          .find(_.scenarioId.startsWith("persistent-session"))
          .value
      val scenarios =
        atCeilings.map {
          case result if result.metadata.id == repl.scenarioId =>
            scenario(repl, p95Nanos = repl.p95CeilingNanos + 1L)
          case result => result
        }

      val check =
        evaluate(reference, scenarios)
          .checks
          .asScala
          .find(_.scenarioId == repl.scenarioId)
          .value

      check.status shouldBe PolicyCheckStatus.FAIL
      check.message should include ("p95")

    it("marks every absolute check not-applicable off the reference lane"):
      val result =
        evaluate(
          environment(processors = 16),
          atCeilings
        )

      result.referenceLane shouldBe false
      result.overallStatus shouldBe PolicyOverallStatus.INFORMATIONAL
      all(result.checks.asScala.map(_.status)) shouldBe
        PolicyCheckStatus.NOT_APPLICABLE

    it("fails with unknown checks when reference evidence is missing"):
      val result =
        evaluate(reference, Vector.empty)

      result.overallStatus shouldBe PolicyOverallStatus.FAIL
      all(result.checks.asScala.map(_.status)) shouldBe PolicyCheckStatus.UNKNOWN

    it("marks a failed reference scenario unknown"):
      val budget = budgets.head
      val failure = BenchmarkFailure.of(
        FailureCategory.SCENARIO_FAILURE,
        "child failed"
      )
      val scenarios =
        atCeilings.map {
          case result if result.metadata.id == budget.scenarioId =>
            scenario(budget, failure = Some(failure))
          case result => result
        }

      val check =
        evaluate(reference, scenarios)
          .checks
          .asScala
          .find(_.scenarioId == budget.scenarioId)
          .value

      check.status shouldBe PolicyCheckStatus.UNKNOWN
      check.message should include ("child failed")
