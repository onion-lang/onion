package onion.tools.project

import onion.compiler.CompilerTestApi.*

import ProjectFixtures.*
import scala.jdk.CollectionConverters.*

import java.nio.file.Files
import java.nio.file.Path

import onion.compiler.CompilerConfig
import onion.compiler.FileInputSource
import onion.compiler.Parsing
import onion.compiler.AST
import org.scalatest.OptionValues.convertOptionToValuable
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

class EntryPointDiscoverySpec extends AnyFunSuite with Matchers:
  // Scala 3 cannot resolve the nested Scala AST type from Onion's JVM signatures.
  // Keep the reflective boundary here until the AST itself moves to Onion.
  private val entries = new OnionEntryPoints()

  private def discoverEntries(root: Path, units: Seq[AST.CompilationUnit]) =
    attempt:
      val discover = entries.getClass.getMethod("discover", classOf[Path], classOf[java.util.List[?]])
      try discover.invoke(entries, root, units.asJava).asInstanceOf[java.util.List[EntryPoint]].asScala.toVector
      catch case wrapped: java.lang.reflect.InvocationTargetException => throw wrapped.getCause

  private val parserConfig =
    CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def parse(root: Path, sources: (String, String)*): Seq[AST.CompilationUnit] =
    val files = sources.map { case (relative, contents) =>
      val file = root.resolve(relative)
      Files.createDirectories(file.getParent)
      Files.writeString(file, contents)
      file
    }
    // The cast: Scala reads the element type of a class compiled by Onion by its JVM name.
    new Parsing(parserConfig).process(files.map(file => new FileInputSource(file.toString))).asInstanceOf[Seq[AST.CompilationUnit]]

  test("discovers executable src/main.on by convention"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(root, "src/main.on" -> """IO::println("hello")""")

    // Column 5 is `println`, not column 3 which was the `::`. A call is anchored at its
    // name now that its location spans the whole call, and pointing at the method rather
    // than at the scope-resolution operator is what a reader expects of "the entry point
    // is here".
    discoverEntries(root, units).toOption.value shouldBe
      Vector(EntryPoint("mainMain", "src/main.on", 1, 5))

  test("does not treat declaration-only src/main.on as executable"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(root, "src/main.on" -> "class Helper {}")

    discoverEntries(root, units).toOption.value shouldBe Vector.empty

  test("discovers an explicit top-level main and retains its location"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/runner.on" ->
        """class Helper {}
          |
          |  def main(): void {}
          |""".stripMargin
    )

    discoverEntries(root, units).toOption.value shouldBe
      Vector(EntryPoint("runnerMain", "src/runner.on", 3, 3))

  test("explicit main wins when src/main.on also satisfies the convention"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/main.on" ->
        """IO::println("setup")
          |
          |  def main(): void {}
          |""".stripMargin
    )

    discoverEntries(root, units).toOption.value shouldBe
      Vector(EntryPoint("mainMain", "src/main.on", 3, 3))

  test("ignores helper functions types extensions and globals"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/helpers.on" ->
        """val answer: Int = 42
          |def helper(): Int = answer
          |class Helper {}
          |extension String {
          |  def identity(): String = this
          |}
          |""".stripMargin
    )

    discoverEntries(root, units).toOption.value shouldBe Vector.empty

  test("a tool-only source is an entrypoint: the compiler synthesizes its CLI main"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/main.on" ->
        """// a CLI made of tools
          |def helper(): Int = 1
          |tool greet(name: String): Int requires { console } {
          |  println("hi " + name)
          |  return 0
          |}
          |""".stripMargin
    )

    discoverEntries(root, units).toOption.value shouldBe
      Vector(EntryPoint("mainMain", "src/main.on", 3, 1))

  test("a tool in any production source counts, not only src/main.on"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(root, "src/cli.on" -> "tool ping(): Int { return 0 }\n")

    discoverEntries(root, units).toOption.value.map(_.source) shouldBe
      Vector("src/cli.on")

  test("tools beside top-level statements are not a CLI, so they add no candidate"):
    // Rewriting synthesizes the tool CLI main only when the file has no top-level
    // statement; with one, the statements are what the class runs.
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/helpers.on" ->
        """val answer: Int = 42
          |tool ping(): Int { return answer }
          |""".stripMargin
    )

    discoverEntries(root, units).toOption.value shouldBe Vector.empty

  test("a tool source and an explicit main elsewhere are two candidates"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/cli.on" -> "tool ping(): Int { return 0 }\n",
      "src/runner.on" -> "def main(): void {}\n"
    )

    discoverEntries(root, units).toOption.value.map(_.source) shouldBe
      Vector("src/cli.on", "src/runner.on")

  test("returns multiple candidates in deterministic source order"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val parsed = parse(
      root,
      "src/zeta.on" -> "def main(): void {}",
      "src/alpha.on" -> "def main(): void {}"
    )

    discoverEntries(root, parsed.reverse).toOption.value shouldBe Vector(
      EntryPoint("alphaMain", "src/alpha.on", 1, 1),
      EntryPoint("zetaMain", "src/zeta.on", 1, 1)
    )

  test("prefixes the generated top-level class with the source module"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/runner.on" ->
        """module demo.cli
          |def main(): void {}
          |""".stripMargin
    )

    discoverEntries(root, units).toOption.value shouldBe
      Vector(EntryPoint("demo.cli.runnerMain", "src/runner.on", 2, 1))

  test("rejects generated top-level class collisions when only one unit is an entry"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val units = parse(
      root,
      "src/first/helper.on" -> "def main(): void {}",
      "src/second/helper.on" -> "class Second {}"
    )

    val error = discoverEntries(root, units).swap.toOption.value

    error.message should include("helperMain")
    error.message should include("src/first/helper.on")
    error.message should include("src/second/helper.on")

  test("rejects a source symlink that escapes the canonical project root"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val outside = Files.createTempDirectory("entry-point-discovery-outside")
    val outsideUnit = parse(outside, "runner.on" -> "def main(): void {}").head
    val sourceDirectory = Files.createDirectories(root.resolve("src"))
    val linkedSource =
      Files.createSymbolicLink(sourceDirectory.resolve("runner.on"), outside.resolve("runner.on"))
    val unit = onion.compiler.AST.withSourceFile(outsideUnit, linkedSource.toString)

    val error = discoverEntries(root, Seq(unit)).swap.toOption.value

    error.message should include(outside.resolve("runner.on").toRealPath().toString)

  test("derives a test entry directly even without executable block content"):
    val root = Files.createTempDirectory("entry-point-discovery")
    val unit = parse(
      root,
      "tests/helper_test.on" ->
        """module demo.tests
          |class HelperTest {}
          |""".stripMargin
    ).head

    val testEntry = entries.getClass.getMethod("testEntry", classOf[Path], classOf[AST.CompilationUnit])
    testEntry.invoke(entries, root, unit) shouldBe
      EntryPoint("demo.tests.helper_testMain", "tests/helper_test.on", 1, 1)
