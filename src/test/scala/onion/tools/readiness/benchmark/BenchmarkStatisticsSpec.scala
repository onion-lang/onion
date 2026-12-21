package onion.tools.readiness.benchmark

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.OptionValues

class BenchmarkStatisticsSpec extends AnyFunSpec with Matchers with OptionValues:
  describe("BenchmarkStatistics.summarize"):
    it("calculates median and nearest-rank p95 without dropping observations"):
      val result = BenchmarkStatistics.summarize(Array(50L, 10L, 40L, 20L, 30L))
      result shouldBe SummaryOutcome(
        BenchmarkSummary(30L, 50L, 10L, 50L),
        null
      )

    it("uses the mean of the middle pair for an even observation count"):
      BenchmarkStatistics.summarize(Array(7L, 11L)) shouldBe SummaryOutcome(
        BenchmarkSummary(9L, 11L, 7L, 11L),
        null
      )

    it("rejects an empty observation set as an invalid measurement"):
      val result = BenchmarkStatistics.summarize(Array.emptyLongArray)
      result.summary shouldBe null
      Option(result.failure).value.category shouldBe FailureCategory.INVALID_MEASUREMENT

    it("rejects a negative duration"):
      val result = BenchmarkStatistics.summarize(Array(1L, -1L))
      result.summary shouldBe null
      Option(result.failure).value.message should include ("negative")
