package onion.tools.readiness.benchmark

import onion.compiler.{
  CompilerConfig,
  FileInputSource,
  OnionCompiler,
  WarningLevel
}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import java.security.MessageDigest
import java.util.List as JList
import scala.jdk.CollectionConverters.*

// The compile scenarios and their catalog use the compiler, so they stay Scala; the rest of
// the readiness benchmark is written in Onion (src/main/onion/onion/tools/readiness/benchmark).

final class FreshCompileScenario(
  workload: CompileWorkload,
  compilerConfig: CompilerConfig,
  scenarioKind: ScenarioKind = ScenarioKind.STEADY_FRESH,
  driver: String = "onionc"
) extends BenchmarkScenario:
  private val scenarioMetadata: ScenarioMetadata =
    ScenarioMetadata(
      s"${scenarioKind.wireName}:$driver:${workload.id}",
      scenarioKind,
      workload.label,
      workload.workloadHash
    )

  override def metadata(): ScenarioMetadata = scenarioMetadata

  override def open(): BenchmarkSession = new BenchmarkSession:
    override def runIteration(index: Int): IterationPayload =
      val sources =
        workload.paths.asScala.map(path => new FileInputSource(path.toString)).toSeq
      val result = new OnionCompiler(compilerConfig).compileDetailed(sources)
      if result.hasErrors then
        val messages = result.allErrors.map(_.message).mkString("; ")
        throw BenchmarkScenarioException(
          s"compilation failed for ${workload.label}: $messages"
        )
      IterationPayload(
        result.timings.map { phase =>
          PhaseObservation(
            phase.name,
            phase.elapsedNanos,
            phase.inputCount,
            phase.outputCount
          )
        }.asJava,
        SourceMetrics(
          workload.sourceCount,
          workload.lineCount,
          workload.byteCount,
          result.classes.size
        ),
        0
      )

/** The catalog `BenchmarkRunner` (Onion) loads by name. */
final class DefaultScenarioCatalog extends ScenarioCatalog:
  override def scenarios(
    repoRoot: Path,
    runtime: JvmRuntime,
    timeoutMillis: Long
  ): JList[BenchmarkScenario] =
    CompileScenarioCatalog.default(repoRoot, runtime, timeoutMillis).asJava

object CompileScenarioCatalog:
  def default(repoRoot: Path): Vector[BenchmarkScenario] =
    default(repoRoot, JvmRuntime.current(), 30000L)

  def default(
    repoRoot: Path,
    runtime: JvmRuntime,
    timeoutMillis: Long
  ): Vector[BenchmarkScenario] =
    val config = CompilerConfig(
      classPath = Seq("."),
      superClass = "",
      encoding = "UTF-8",
      outputDirectory = "",
      maxErrorReports = 20,
      warningLevel = WarningLevel.Off
    )
    val hello = CompileWorkload.fromFiles(
      repoRoot,
      "hello",
      "run/Hello.on",
      JList.of("run/Hello.on")
    )
    val todoManager = CompileWorkload.fromFiles(
      repoRoot,
      "todo-manager",
      "run/TodoManager.on",
      JList.of("run/TodoManager.on")
    )
    val statsApp = CompileWorkload.fromFiles(
      repoRoot,
      "stats-app",
      "run/StatsApp.on",
      JList.of("run/StatsApp.on")
    )
    val multiFilePaths =
      (1 to 19).map { index =>
        f"benchmarks/fixtures/automation-project/Stage$index%02d.on"
      }.toVector :+
        "benchmarks/fixtures/automation-project/Pipeline.on"
    val multiFile = CompileWorkload.fromFiles(
      repoRoot,
      "automation-project",
      "benchmarks/fixtures/automation-project",
      multiFilePaths.asJava
    )
    Vector(
      new FreshCompileScenario(hello, config),
      new FreshCompileScenario(todoManager, config),
      new FreshCompileScenario(statsApp, config),
      new ProcessColdScenario(
        hello,
        runtime,
        new SystemProcessLauncher(),
        "Hello\n"
      ),
      new PersistentReplScenario(
        replFactory(runtime, timeoutMillis),
        hashText("onion-repl-growing-state-v1")
      ),
      new FreshCompileScenario(
        multiFile,
        config,
        ScenarioKind.MULTI_FILE,
        "onionc"
      )
    )

  private[benchmark] def replFactory(
    runtime: JvmRuntime,
    timeoutMillis: Long,
    startClient: (JvmRuntime, Path, Long) => ReplClient =
      ProcessReplClient.start
  ): ReplClientFactory =
    new ReplClientFactory:
      override def open(): ReplClient =
        val workingDirectory =
          Files.createTempDirectory("onion-repl-benchmark")
        try
          val delegate =
            startClient(runtime, workingDirectory, timeoutMillis)
          new ReplClient:
            override def submit(code: String): String = delegate.submit(code)

            override def close(): Unit =
              try delegate.close()
              finally ProcessColdScenario.deleteRecursively(workingDirectory)
        catch
          case error: Throwable =>
            try ProcessColdScenario.deleteRecursively(workingDirectory)
            catch case closeError: Throwable => error.addSuppressed(closeError)
            throw error

  private def hashText(value: String): String =
    CompileWorkload.hex(
      MessageDigest.getInstance("SHA-256")
        .digest(value.getBytes(StandardCharsets.UTF_8))
    )
