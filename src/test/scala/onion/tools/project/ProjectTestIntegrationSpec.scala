package onion.tools.project

import ProjectFixtures.*

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.attribute.FileTime
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import javax.tools.ToolProvider

import scala.jdk.CollectionConverters.*
import scala.util.Using

import onion.tools.OnionCli
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class ProjectTestIntegrationSpec extends AnyFunSuite with Matchers:
  private final case class Fixture(root: Path, paths: ProjectPaths)
  private final case class Invocation(exitCode: Int, stdout: String, stderr: String)

  test("passes an assertion, hides successful output, and shows it in verbose mode"):
    val project = fixture(
      tests = Map(
        "tests/pass_test.on" ->
          """println("passing-out")
            |IO::eprintln("passing-err")
            |Assert::isTrue(2 + 2 == 4)
            |""".stripMargin
      )
    )

    invoke(project.root) shouldBe Invocation(
      0,
      """test tests/pass_test.on ... ok
        |
        |1 tests, 1 passed, 0 failed
        |""".stripMargin,
      ""
    )

    invoke(project.root, verbose = true) shouldBe Invocation(
      0,
      """test tests/pass_test.on ... ok
        |passing-out
        |
        |1 tests, 1 passed, 0 failed
        |""".stripMargin,
      "passing-err\n"
    )
    temporaryTestDirectories(project.paths) shouldBe empty

  test("always renders successful compile warnings once on injected stderr"):
    val project = fixture(
      tests = Map(
        "tests/warning_test.on" ->
          """def main(args: String[]): Int {
            |  return 0
            |}
            |""".stripMargin
      )
    )
    val expectedOut =
      """test tests/warning_test.on ... ok
        |
        |1 tests, 1 passed, 0 failed
        |""".stripMargin
    val expectedErr =
      s"""[W0006] tests/warning_test.on:1:10: warning: ${onion.compiler.toolbox.Message("warning.W0006", "args")}
        |1 warning(s)
        |""".stripMargin

    invoke(project.root) shouldBe Invocation(0, expectedOut, expectedErr)
    invoke(project.root, verbose = true) shouldBe Invocation(0, expectedOut, expectedErr)

  test("shows captured output and a concise assertion failure, at its line"):
    val project = fixture(
      tests = Map(
        "tests/assertion_test.on" ->
          """println("assertion-out")
            |IO::eprintln("assertion-err")
            |Assert::isTrue(false, "not true")
            |""".stripMargin
      )
    )

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stdout shouldBe
      """test tests/assertion_test.on ... FAILED
        |assertion-out
        |
        |1 tests, 0 passed, 1 failed
        |""".stripMargin
    result.stderr shouldBe
      """assertion-err
        |error: tests/assertion_test.on:3: AssertionError: not true
        |  3 | Assert::isTrue(false, "not true")
        |""".stripMargin
    temporaryTestDirectories(project.paths) shouldBe empty

  test("compile and runtime failures do not prevent later tests"):
    val project = fixture(
      tests = Map(
        "tests/a_compile_test.on" -> "missingName\n",
        "tests/b_runtime_test.on" ->
          """throw new IllegalStateException("runtime boom")
            |""".stripMargin,
        "tests/c_pass_test.on" ->
          """println("continued")
            |Assert::isTrue(true)
            |""".stripMargin
      )
    )

    val result = invoke(project.root, verbose = true)

    result.exitCode shouldBe 1
    result.stdout should include("test tests/a_compile_test.on ... FAILED\n")
    result.stdout should include("test tests/b_runtime_test.on ... FAILED\n")
    result.stdout should include("test tests/c_pass_test.on ... ok\ncontinued\n")
    result.stdout should endWith("\n3 tests, 1 passed, 2 failed\n")
    result.stderr should include("a_compile_test.on")
    result.stderr should include("error: tests/a_compile_test.on: Test compilation failed\n")
    result.stderr should include(
      "error: tests/b_runtime_test.on:1: IllegalStateException: runtime boom\n"
    )
    temporaryTestDirectories(project.paths) shouldBe empty

  test("reports a failed assertion inside a function at the assertion, not the call"):
    val project = fixture(
      tests = Map(
        "tests/helper_test.on" ->
          """def check(n: Int): void {
            |  Assert::equals(3, n)
            |}
            |check(3)
            |check(2)
            |""".stripMargin
      )
    )

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stderr shouldBe
      """error: tests/helper_test.on:2: AssertionError: Expected <3> but was <2>
        |  2 |   Assert::equals(3, n)
        |""".stripMargin

  test("maps an assertion in a project source back to that file"):
    val project = fixture(
      production =
        """class Checks {
          |public:
          |  static def positive(n: Int): void {
          |    Assert::isTrue(n > 0, "not positive")
          |  }
          |}
          |def main(): void {}
          |""".stripMargin,
      tests = Map("tests/uses_checks_test.on" -> "Checks::positive(1)\nChecks::positive(-1)\n")
    )

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stderr shouldBe
      """error: src/main.on:4: AssertionError: not positive
        |  4 |     Assert::isTrue(n > 0, "not positive")
        |""".stripMargin

  test("a nonzero raw-argv main fails while an auto-CLI wrapper remains successful"):
    val project = fixture(
      tests = Map(
        "tests/a_nonzero_test.on" ->
          """def main(args: String[]): Int {
            |  return 7
            |}
            |""".stripMargin,
        "tests/b_auto_cli_test.on" ->
          """def main(): Int {
            |  return 7
            |}
            |""".stripMargin
      )
    )

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stdout shouldBe
      """test tests/a_nonzero_test.on ... FAILED
        |test tests/b_auto_cli_test.on ... ok
        |
        |2 tests, 1 passed, 1 failed
        |""".stripMargin
    result.stderr shouldBe
      s"""[W0006] tests/a_nonzero_test.on:1:10: warning: ${onion.compiler.toolbox.Message("warning.W0006", "args")}
        |1 warning(s)
        |error: tests/a_nonzero_test.on: Test returned nonzero numeric result: 7
        |""".stripMargin

  test("loads production classes for every test with fresh static state"):
    val project = fixture(
      production =
        """class Counter {
          |private:
          |  static var count: Int = 0
          |public:
          |  static def next(): Int {
          |    Counter::count = Counter::count + 1
          |    return Counter::count
          |  }
          |}
          |
          |def main(): void {}
          |""".stripMargin,
      tests = Map(
        "tests/a_counter_test.on" -> "Assert::equals(1, Counter::next())\n",
        "tests/b_counter_test.on" -> "Assert::equals(1, Counter::next())\n"
      )
    )

    invoke(project.root) shouldBe Invocation(
      0,
      """test tests/a_counter_test.on ... ok
        |test tests/b_counter_test.on ... ok
        |
        |2 tests, 2 passed, 0 failed
        |""".stripMargin,
      ""
    )

  test("test compilation prefers target classes over a stale context-classloader API"):
    val project = fixture(
      production =
        """class CompileApi {
          |public:
          |  static def fresh(): Int {
          |    return 42
          |  }
          |}
          |
          |def main(): void {}
          |""".stripMargin,
      tests = Map(
        "tests/classpath_test.on" ->
          "Assert::equals(42, CompileApi::fresh())\n"
      )
    )
    loadBuild(project)
    val stale = compileJava(
      "CompileApi",
      """public final class CompileApi {
        |  public static int stale() { return -1; }
        |}
        |""".stripMargin
    )
    val thread = Thread.currentThread()
    val previous = thread.getContextClassLoader
    val staleParent = URLClassLoader(Array(stale.toUri.toURL), previous)

    val result =
      try
        thread.setContextClassLoader(staleParent)
        invoke(project.root)
      finally
        thread.setContextClassLoader(previous)
        staleParent.close()

    result shouldBe Invocation(
      0,
      """test tests/classpath_test.on ... ok
        |
        |1 tests, 1 passed, 0 failed
        |""".stripMargin,
      ""
    )

  test("compiles each test source alone instead of sharing earlier test classes"):
    val project = fixture(
      tests = Map(
        "tests/a_defines_test.on" ->
          """class TestOnly {}
            |Assert::isTrue(true)
            |""".stripMargin,
        "tests/b_uses_test.on" -> "Assert::notNull(new TestOnly())\n"
      )
    )

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stdout shouldBe
      """test tests/a_defines_test.on ... ok
        |test tests/b_uses_test.on ... FAILED
        |
        |2 tests, 1 passed, 1 failed
        |""".stripMargin
    result.stderr should include("tests/b_uses_test.on")
    result.stderr should include("TestOnly")
    result.stderr should endWith(
      "error: tests/b_uses_test.on: Test compilation failed\n"
    )

  test("missing and empty test directories have the exact successful zero summary"):
    val missing = fixture(tests = Map.empty, createTestsDirectory = false)
    val empty = fixture(tests = Map.empty, createTestsDirectory = true)

    invoke(missing.root) shouldBe Invocation(
      0,
      "0 tests, 0 passed, 0 failed\n",
      ""
    )
    invoke(empty.root) shouldBe Invocation(
      0,
      "0 tests, 0 passed, 0 failed\n",
      ""
    )

  test("the unified onion test command discovers a project from a nested cwd"):
    val project = fixture(
      tests = Map("tests/nested_test.on" -> "Assert::isTrue(true)\n")
    )
    val nested = Files.createDirectories(project.root.resolve("work/deep"))

    invokeCli(nested) shouldBe Invocation(
      0,
      """test tests/nested_test.on ... ok
        |
        |1 tests, 1 passed, 0 failed
        |""".stripMargin,
      ""
    )

  test("a cached production build still recompiles and executes changed tests"):
    val project = fixture(
      tests = Map("tests/cache_test.on" -> "println(\"first-test\")\n")
    )

    invoke(project.root, verbose = true).stdout should include("first-test\n")
    val preservedTime = FileTime.fromMillis(1000)
    Files.setLastModifiedTime(project.paths.buildState, preservedTime)
    Files.writeString(
      project.root.resolve("tests/cache_test.on"),
      "println(\"second-test\")\n",
      UTF_8
    )

    val second = invoke(project.root, verbose = true)

    second.exitCode shouldBe 0
    second.stdout should include("second-test\n")
    second.stdout should not include "first-test"
    Files.getLastModifiedTime(project.paths.buildState) shouldBe preservedTime
    temporaryTestDirectories(project.paths) shouldBe empty

  test("a production build failure prevents every test from executing"):
    val project = fixture(
      production = "missingProductionName\n",
      tests = Map("tests/would_run_test.on" -> "println(\"must-not-run\")\n")
    )

    val result = invoke(project.root, verbose = true)

    result.exitCode shouldBe 1
    result.stdout shouldBe empty
    result.stderr should include("Project compilation failed")
    result.stderr should not include "must-not-run"
    temporaryTestDirectories(project.paths) shouldBe empty

  test("rejects a symlinked target without touching or staging beneath its target"):
    val project = fixture(
      tests = Map("tests/safe_test.on" -> "Assert::isTrue(true)\n")
    )
    val external = Files.createTempDirectory("onion-project-test-external-target")
    val sentinel = Files.writeString(external.resolve("keep.txt"), "keep", UTF_8)
    Files.createSymbolicLink(project.paths.target, external)

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stdout shouldBe empty
    result.stderr should include("target")
    Files.readString(sentinel, UTF_8) shouldBe "keep"
    directoryNames(external) shouldBe Vector("keep.txt")

  test("rejects a symlinked target/classes without touching its external target"):
    val project = fixture(
      tests = Map("tests/safe_test.on" -> "Assert::isTrue(true)\n")
    )
    Files.createDirectory(project.paths.target)
    val external = Files.createTempDirectory("onion-project-test-external-classes")
    val sentinel = Files.writeString(external.resolve("keep.txt"), "keep", UTF_8)
    Files.createSymbolicLink(project.paths.classes, external)

    val result = invoke(project.root)

    result.exitCode shouldBe 1
    result.stdout shouldBe empty
    result.stderr should include("symbolic link")
    Files.readString(sentinel, UTF_8) shouldBe "keep"
    directoryNames(external) shouldBe Vector("keep.txt")
    Files.notExists(project.paths.onionState, NOFOLLOW_LINKS) shouldBe true

  test("rejects a symlinked state topology without touching its external target"):
    val project = fixture(
      tests = Map("tests/safe_test.on" -> "Assert::isTrue(true)\n")
    )
    invoke(project.root).exitCode shouldBe 0
    val build = loadBuild(project)
    val preserved = project.root.resolve("preserved-state")
    Files.move(project.paths.onionState, preserved)
    val external = Files.createTempDirectory("onion-project-test-external")
    val sentinel = Files.writeString(external.resolve("keep.txt"), "keep", UTF_8)
    Files.createSymbolicLink(project.paths.onionState, external)
    val stdout = ByteArrayOutputStream()
    val stderr = ByteArrayOutputStream()
    val out = PrintStream(stdout, true, UTF_8)
    val err = PrintStream(stderr, true, UTF_8)

    val result =
      try new OnionProjectTests().run(new OnionTestBackend(), build, out, err, false)
      finally
        out.close()
        err.close()

    result.failed shouldBe 1
    result.cases.asScala.head.failure should include("symbolic")
    Files.readString(sentinel, UTF_8) shouldBe "keep"
    Using.resource(Files.list(external))(_.iterator.asScala.toVector.map(_.getFileName.toString)) shouldBe
      Vector("keep.txt")

  private def fixture(
    production: String = "def main(): void {}\n",
    tests: Map[String, String],
    createTestsDirectory: Boolean = true
  ): Fixture =
    val root = Files.createTempDirectory("onion-project-tests").toRealPath()
    Files.writeString(
      root.resolve("onion.toml"),
      """[package]
        |name = "demo"
        |version = "1.0.0"
        |""".stripMargin,
      UTF_8
    )
    Files.createDirectory(root.resolve("src"))
    Files.writeString(root.resolve("src/main.on"), production, UTF_8)
    if createTestsDirectory then Files.createDirectory(root.resolve("tests"))
    tests.foreach { case (relative, contents) =>
      val path = root.resolve(relative)
      Files.createDirectories(path.getParent)
      Files.writeString(path, contents, UTF_8)
    }
    Fixture(root, locateProject(root).toOption.value)

  private def loadBuild(project: Fixture): ProjectBuild =
    val manifest = loadManifest(project.paths.manifest).toOption.value
    val layout = discoverLayout(project.paths).toOption.value
    val stderr = ByteArrayOutputStream()
    val err = PrintStream(stderr, true, UTF_8)
    try makeBuilder().build(project.paths, manifest, layout, err)
    finally err.close()

  private def invoke(cwd: Path, verbose: Boolean = false): Invocation =
    val stdout = ByteArrayOutputStream()
    val stderr = ByteArrayOutputStream()
    val out = PrintStream(stdout, true, UTF_8)
    val err = PrintStream(stderr, true, UTF_8)
    val exitCode =
      try ProjectCommands().test(cwd, verbose, out, err)
      finally
        out.close()
        err.close()
    Invocation(exitCode, Captured.text(stdout), Captured.text(stderr))

  private def invokeCli(cwd: Path, verbose: Boolean = false): Invocation =
    val stdout = ByteArrayOutputStream()
    val stderr = ByteArrayOutputStream()
    val out = PrintStream(stdout, true, UTF_8)
    val err = PrintStream(stderr, true, UTF_8)
    val args = if verbose then Array("test", "--verbose") else Array("test")
    val exitCode =
      try OnionCli.run(args, cwd, out, err)
      finally
        out.close()
        err.close()
    Invocation(exitCode, Captured.text(stdout), Captured.text(stderr))

  private def compileJava(className: String, source: String): Path =
    val root = Files.createTempDirectory("onion-project-test-stale-api")
    val sourceRoot = Files.createDirectory(root.resolve("src"))
    val classesRoot = Files.createDirectory(root.resolve("classes"))
    val sourceFile = sourceRoot.resolve(className.replace('.', '/') + ".java")
    Files.createDirectories(sourceFile.getParent)
    Files.writeString(sourceFile, source, UTF_8)
    val errors = ByteArrayOutputStream()
    val compiler = Option(ToolProvider.getSystemJavaCompiler)
      .getOrElse(fail("ProjectTestIntegrationSpec requires a JDK compiler"))
    val exitCode = compiler.run(
      null,
      null,
      errors,
      "-d",
      classesRoot.toString,
      sourceFile.toString
    )
    withClue(errors.toString(UTF_8)) {
      exitCode shouldBe 0
    }
    classesRoot

  private def directoryNames(path: Path): Vector[String] =
    Using.resource(Files.list(path)) { stream =>
      stream.iterator.asScala.map(_.getFileName.toString).toVector.sorted
    }

  private def temporaryTestDirectories(paths: ProjectPaths): Vector[Path] =
    if !Files.isDirectory(paths.onionState, NOFOLLOW_LINKS) then Vector.empty
    else
      Using.resource(Files.list(paths.onionState)) { stream =>
        stream.iterator.asScala
          .filter(path => path.getFileName.toString.startsWith("test-"))
          .toVector
      }
