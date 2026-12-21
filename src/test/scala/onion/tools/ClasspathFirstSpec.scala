package onion.tools

import java.nio.file.{Files, Path}
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

/**
 * `-Donion.bootstrap.classpathFirst=true` (docs/design/self-hosting-bootstrap.md): a class on
 * `-classpath` wins over the compiler's own class of the same name. A released compiler
 * needs it to compile a compiler part against the classes of the checkout it is building.
 */
class ClasspathFirstSpec extends AnyFunSuite with Matchers:

  private def write(dir: Path, name: String, text: String): String =
    val file = dir.resolve(name)
    Files.writeString(file, text)
    file.toString

  private def compile(args: String*): Int = new CompilerFrontend().run(args.toArray)

  test("a class on -classpath replaces the compiler's own onion.* class"):
    val dir = Files.createTempDirectory("onion-classpath-first")
    val lib = dir.resolve("lib").toString
    val out = dir.resolve("out").toString
    // A different onion.Stats from the one the compiler runs on: it has a method of its own.
    val libSource = write(dir, "Stats.on",
      """module onion
        |class Stats {
        |public:
        |  static def onlyInTheCheckout(): Int = 42
        |}
        |""".stripMargin)
    val useSource = write(dir, "Use.on",
      """class Use {
        |public:
        |  static def answer(): Int = onion.Stats::onlyInTheCheckout()
        |}
        |""".stripMargin)
    compile("-d", lib, libSource) shouldBe 0

    // By default the compiler's own onion.Stats is the one a program sees.
    compile("-classpath", lib, "-d", out, useSource) should not be 0

    System.setProperty("onion.bootstrap.classpathFirst", "true")
    try compile("-classpath", lib, "-d", out, useSource) shouldBe 0
    finally System.clearProperty("onion.bootstrap.classpathFirst")
    Files.exists(dir.resolve("out").resolve("Use.class")) shouldBe true

  test("substitution of a source array in List.toArray emits the same casts with either class table"):
    val dir = Files.createTempDirectory("onion-source-array")
    val source = write(dir, "Rows.on",
      """record Row(id: Int)
        |class Rows {
        |public:
        |  static def copy(rows: java.util.List[Row]): Row[] = rows.toArray(new Row[0])
        |}
        |""".stripMargin)
    val key = "onion.bootstrap.classpathFirst"
    val previous = Option(System.getProperty(key))
    def compileRows(mode: String): Array[Byte] =
      System.setProperty(key, mode)
      val out = dir.resolve(mode)
      compile("-d", out.toString, source) shouldBe 0
      Files.readAllBytes(out.resolve("Rows.class"))
    try compileRows("true") shouldBe compileRows("false")
    finally
      previous match
        case Some(value) => System.setProperty(key, value)
        case None => System.clearProperty(key)
