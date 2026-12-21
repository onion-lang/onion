package onion.tools.readiness.benchmark

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers
import org.scalatest.OptionValues

import java.nio.file.Paths

class BenchmarkOptionsSpec extends AnyFunSpec with Matchers with OptionValues:
  private def parsed(args: String*): BenchmarkOptions =
    val result = BenchmarkOptions.parse(args.toArray)
    result.error shouldBe null
    Option(result.options).value

  private def error(args: String*): String =
    val result = BenchmarkOptions.parse(args.toArray)
    result.options shouldBe null
    Option(result.error).value

  describe("BenchmarkOptions.parse"):
    it("uses readiness-safe defaults"):
      parsed() shouldBe
        BenchmarkOptions(
          BenchmarkRunConfig(8, 25, 30000L),
          Paths.get("target/readiness/benchmark-v3.json"),
          BenchmarkOutputFormat.TEXT,
          null
        )
      parsed().warmupOverride shouldBe null

    it("preserves --iterations and --json compatibility"):
      val options = parsed("--iterations", "3", "--json")
      options.runConfig.measuredIterations shouldBe 3
      options.stdoutFormat shouldBe BenchmarkOutputFormat.JSON

    it("accepts explicit warmup, timeout, and output values"):
      val options = parsed(
        "--warmups", "2",
        "--timeout-seconds", "5",
        "--output", "target/custom.json",
        "--format", "text"
      )
      options.runConfig shouldBe BenchmarkRunConfig(2, 25, 5000L)
      options.output shouldBe Paths.get("target/custom.json")
      options.warmupOverride shouldBe Integer.valueOf(2)

    it("rejects unknown and invalid options"):
      error("--iterations", "0") should include ("positive")
      error("--wat") should include ("unknown")
