package onion.compiler.tools

import java.io.{ByteArrayOutputStream, File}
import java.net.URLClassLoader
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import javax.tools.ToolProvider

import onion.compiler.{CompilationOutcome, CompiledClass, CompilerConfig, OnionCompiler, StringInputSource}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

/**
 * A Java method whose trailing parameter carries `@onion.internal.Dictionary` is read as a
 * `[T: Trait]` method, and one without the mark stays an ordinary method (RFC #2760, stage 1
 * item 2).
 */
class JavaDictionaryAnnotationSpec extends AnyFunSpec with Matchers {

  private val javaSource =
    """package jlib;
      |import java.util.List;
      |import onion.internal.Dictionary;
      |import onion.typeclass.Numeric;
      |public class Agg {
      |  public static <T> T marked(List<T> xs, @Dictionary Numeric<T> num) {
      |    T acc = num.zero();
      |    for (T x : xs) acc = num.plus(acc, x);
      |    return acc;
      |  }
      |  public static <T> T unmarked(List<T> xs, Numeric<T> num) {
      |    return marked(xs, num);
      |  }
      |}
      |""".stripMargin

  private lazy val javaClasses: File = {
    val src = Files.createTempDirectory("onion-jdict-src").resolve("Agg.java")
    Files.writeString(src, javaSource)
    val out = Files.createTempDirectory("onion-jdict-out").toFile
    val compiler = Option(ToolProvider.getSystemJavaCompiler).getOrElse(fail("needs a JDK compiler"))
    val errs = new ByteArrayOutputStream()
    val cp = Seq(classOf[onion.typeclass.Numeric[?]], classOf[onion.internal.Dictionary])
      .map(c => new File(c.getProtectionDomain.getCodeSource.getLocation.toURI).getAbsolutePath)
      .distinct.mkString(File.pathSeparator)
    val code = compiler.run(null, null, errs, "-cp", cp, "-d", out.getAbsolutePath, src.toString)
    withClue(errs.toString(UTF_8)) { code shouldBe 0 }
    out
  }

  private def compile(client: String, out: File): CompilationOutcome =
    new OnionCompiler(CompilerConfig(Seq(javaClasses.getAbsolutePath), null, "UTF-8", out.getAbsolutePath, 10))
      .compile(Seq(StringInputSource(client, "Client.on")))

  private def write(dir: File, classes: Seq[CompiledClass]): Unit =
    for c <- classes do
      val f = new File(dir, c.className.replace('.', '/') + ".class")
      Option(f.getParentFile).foreach(_.mkdirs())
      Files.write(f.toPath, c.content)

  private def run(body: String): AnyRef = {
    val out = Files.createTempDirectory("onion-jdict-client").toFile
    compile(client(body), out) match
      case CompilationOutcome.Success(classes) =>
        write(out, classes)
        val loader = new URLClassLoader(Array(out.toURI.toURL, javaClasses.toURI.toURL), getClass.getClassLoader)
        loader.loadClass("Client").getMethod("run").invoke(null)
      case CompilationOutcome.Failure(errors) => fail(errors.mkString("; "))
  }

  private def errors(body: String): String = {
    val out = Files.createTempDirectory("onion-jdict-client").toFile
    compile(client(body), out) match
      case CompilationOutcome.Success(_)      => ""
      case CompilationOutcome.Failure(errors) => errors.mkString("; ")
  }

  private def client(body: String): String =
    s"""import { jlib.Agg; onion.typeclass.Numeric }
       |class Client {
       |public:
       |  static def run(): Object = $body
       |}
       |""".stripMargin

  describe("@onion.internal.Dictionary on a Java parameter") {
    it("lets an Onion caller omit the dictionary, which the compiler fills") {
      run("Agg::marked([3, 4])") shouldBe Integer.valueOf(7)
      run("Agg::marked([1.5, 2.0])") shouldBe java.lang.Double.valueOf(3.5)
    }
    it("still accepts the dictionary written out") {
      run("Agg::marked([3, 4], Numeric::forInt())") shouldBe Integer.valueOf(7)
    }
  }

  describe("A Java parameter of the same shape without the mark") {
    it("stays an ordinary argument the caller must pass") {
      errors("Agg::unmarked([3, 4])") should include("E0005")
      run("Agg::unmarked([3, 4], Numeric::forInt())") shouldBe Integer.valueOf(7)
    }
  }
}
