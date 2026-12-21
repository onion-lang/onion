package onion.tools.readiness.benchmark

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import java.nio.file.Files
import java.util.{List as JList, Map as JMap}

class JvmRuntimeSpec extends AnyFunSpec with Matchers:
  describe("JvmRuntime.current"):
    it("resolves an executable Java command and the loaded Onion classpath"):
      val runtime = JvmRuntime.current()

      Files.isRegularFile(runtime.javaExecutable) shouldBe true
      runtime.classPath.split(java.io.File.pathSeparator).exists { entry =>
        entry.contains("classes") || entry.endsWith(".jar")
      } shouldBe true

    it("loads the runtime and compiler from the child classpath alone"):
      val urls = JvmRuntime.current().classPath.split(java.io.File.pathSeparator)
        .map(entry => java.nio.file.Path.of(entry).toUri.toURL)
      scala.util.Using.resource(new java.net.URLClassLoader(urls, ClassLoader.getPlatformClassLoader)): loader =>
        for name <- Seq("onion.Function0", "onion.compiler.OnionCompiler", "onion.tools.ScriptRunner") do
          loader.loadClass(name).getName shouldBe name
        // Test dependencies must never leak into the compiler's child JVM.
        for name <- Seq("scala.Option", "scala.deriving.Mirror") do
          assertThrows[ClassNotFoundException](loader.loadClass(name))

  describe("SystemProcessLauncher"):
    it("captures stdout, stderr, and exit code"):
      val runtime = JvmRuntime.current()
      val workingDirectory = Files.createTempDirectory("onion-process-probe")
      val outcome = new SystemProcessLauncher().run(
        JList.of(
          runtime.javaExecutable.toString,
          "-version"
        ),
        workingDirectory,
        JMap.of()
      )

      outcome.exitCode shouldBe 0
      (outcome.stdout + outcome.stderr).toLowerCase should include ("version")
