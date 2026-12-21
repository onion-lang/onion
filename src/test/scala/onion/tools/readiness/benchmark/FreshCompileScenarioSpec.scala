package onion.tools.readiness.benchmark

import onion.compiler.{CompilerConfig, WarningLevel}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Paths}
import java.util.List as JList
import java.util.concurrent.Executors
import scala.jdk.CollectionConverters.*

class FreshCompileScenarioSpec extends AnyFunSpec with Matchers:
  private def config =
    CompilerConfig(
      classPath = Seq("."),
      superClass = "",
      encoding = "UTF-8",
      outputDirectory = "",
      maxErrorReports = 20,
      warningLevel = WarningLevel.Off
    )

  describe("CompileWorkload"):
    it("counts sources, lines, bytes, and hashes file contents deterministically"):
      val root = Files.createTempDirectory("onion-benchmark-workload")
      Files.writeString(root.resolve("One.on"), "val one = 1\n", StandardCharsets.UTF_8)
      Files.writeString(root.resolve("Two.on"), "val two = 2", StandardCharsets.UTF_8)

      val first = CompileWorkload.fromFiles(
        root,
        "fixture",
        "fixture",
        JList.of("One.on", "Two.on")
      )
      val second = CompileWorkload.fromFiles(
        root,
        "fixture",
        "fixture",
        JList.of("One.on", "Two.on")
      )

      first.sourceCount shouldBe 2
      first.lineCount shouldBe 2
      first.byteCount should be > 0L
      first.workloadHash shouldBe second.workloadHash

  describe("FreshCompileScenario"):
    it("creates a fresh compiler result with phase and source metadata"):
      val root = Files.createTempDirectory("onion-benchmark-compile")
      Files.writeString(
        root.resolve("Hello.on"),
        """IO::println("hello")""",
        StandardCharsets.UTF_8
      )
      val workload =
        CompileWorkload.fromFiles(root, "hello", "hello", JList.of("Hello.on"))
      val scenario = new FreshCompileScenario(workload, config)
      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(0, 1, 30000L),
        new SystemNanoClock(),
        executor
      )
      val result = try engine.run(scenario) finally engine.close()

      result.failure shouldBe null
      result.measurements.asScala should have size 1
      result.measurements.get(0).phases.asScala.map(_.name) should contain ("Parsing")
      result.measurements.get(0).phases.asScala.map(_.name) should contain ("BytecodeGeneration")
      result.measurements.get(0).sourceMetrics.generatedClasses should be > 0

  describe("CompileScenarioCatalog"):
    it("contains every honest practical performance protocol"):
      val root = Paths.get(".").toAbsolutePath.normalize()
      val scenarios =
        CompileScenarioCatalog.of(root, JvmRuntime.current(), 30000L).asScala.toVector
      scenarios.map(_.metadata.id) shouldBe Vector(
        "steady-fresh:onionc:hello",
        "steady-fresh:onionc:todo-manager",
        "steady-fresh:onionc:stats-app",
        "process-cold:onion:hello",
        "persistent-session:repl:growing-state",
        "multi-file:onionc:automation-project"
      )
      scenarios.last.metadata.kind shouldBe ScenarioKind.MULTI_FILE
      scenarios.last.metadata.workload shouldBe
        "benchmarks/fixtures/automation-project"

    it("uses a deterministic 20-file workload of approximately 2,000 lines"):
      val root = Paths.get(".").toAbsolutePath.normalize()
      val relativeFiles =
        (1 to 19).map { index =>
          f"benchmarks/fixtures/automation-project/Stage$index%02d.on"
        }.toVector :+
          "benchmarks/fixtures/automation-project/Pipeline.on"
      val workload = CompileWorkload.fromFiles(
        root,
        "automation-project",
        "benchmarks/fixtures/automation-project",
        relativeFiles.asJava
      )
      workload.sourceCount shouldBe 20
      workload.lineCount should (be >= 1900 and be <= 2200)

    it("compiles the complete deterministic multi-file fixture"):
      val root = Paths.get(".").toAbsolutePath.normalize()
      val scenario =
        CompileScenarioCatalog.of(root, JvmRuntime.current(), 30000L).asScala.last
      val executor = Executors.newSingleThreadExecutor()
      val engine = new BenchmarkEngine(
        BenchmarkRunConfig(0, 1, 30000L),
        new SystemNanoClock(),
        executor
      )

      val result = try engine.run(scenario) finally engine.close()

      result.failure shouldBe null
      result.measurements.asScala should have size 1
      result.measurements.get(0).sourceMetrics.sourceCount shouldBe 20
      result.measurements.get(0).sourceMetrics.lineCount shouldBe 2019

    it("removes a temporary REPL directory when process startup fails"):
      var capturedDirectory: java.nio.file.Path = null
      val factory = CompileScenarioCatalog.replFactory(
        JvmRuntime.current(),
        1000L,
        (_, directory, _) =>
          capturedDirectory = directory
          throw new BenchmarkScenarioException("startup failed")
      )

      intercept[BenchmarkScenarioException] {
        factory.open()
      }

      capturedDirectory should not be null
      Files.exists(capturedDirectory) shouldBe false

    it("regenerates byte-identical fixture files under a non-English locale"):
      val root = Paths.get(".").toAbsolutePath.normalize()
      val generated = Files.createTempDirectory("onion-fixture-locale")
      val process = new ProcessBuilder(
        JvmRuntime.current().javaExecutable.toString,
        "-Duser.language=ar",
        "-Duser.country=EG",
        root.resolve(
          "benchmarks/fixtures/automation-project/Generate.java"
        ).toString,
        generated.toString
      ).start()
      process.waitFor() shouldBe 0

      val expectedRoot =
        root.resolve("benchmarks/fixtures/automation-project")
      val expectedFiles =
        Files.list(expectedRoot)
      try
        expectedFiles.iterator().asScala
          .filter(path => path.toString.endsWith(".on"))
          .foreach { expected =>
            val actual = generated.resolve(expected.getFileName)
            Files.readAllBytes(actual) shouldBe Files.readAllBytes(expected)
          }
      finally expectedFiles.close()
