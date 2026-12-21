package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import java.nio.file.Files
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import onion.tools.CompiledClassWriter
import scala.jdk.CollectionConverters.*
import org.scalatest.funspec.AnyFunSpec

/** A default argument of a class compiled earlier and read from the classpath can be omitted (#2635). */
class ClasspathDefaultArgumentSpec extends AnyFunSpec {
  private def compile(classpath: Seq[String], file: (String, String)): CompilationOutcome =
    new OnionCompiler(new CompilerConfig(classpath, null, "UTF-8", "", 10))
      .compile(Seq(new StreamInputSource(() => new StringReader(file._2), file._1)))

  private val par =
    """class Par {
      |public:
      |  def this {}
      |  def f(n: Int = 5): Int = n * 2
      |  def g(a: Int, b: Int = 7): Int = a + b
      |  static def s(x: String = "d"): String = x
      |}
      |""".stripMargin

  private def againstPar(kid: String): CompilationOutcome = {
    val out = Files.createTempDirectory("onion-cp-defaults")
    compile(Seq("."), "Par.on" -> par) match {
      case CompileSucceeded(classes) =>
        val written = CompiledClassWriter.writeAll(classes.map(c => c.copy(c.className, out.toString, c.content)).asJava)
        assert(written.error == null, String.valueOf(written.error))
      case other => fail(other.toString)
    }
    compile(Seq(out.toString), "Kid.on" -> kid)
  }

  describe("a method default read from the classpath") {
    it("can be omitted in an instance call, a later-parameter call and a static call") {
      val r = againstPar("val p = new Par()\nIO::println(p.f())\nIO::println(p.g(1))\nIO::println(Par::s())\n")
      assert(r.isInstanceOf[CompilationOutcome.Success], r.toString)
    }
    it("still rejects a call that omits a parameter with no default") {
      val r = againstPar("val p = new Par()\nIO::println(p.g())\n")
      assert(r.isInstanceOf[CompilationOutcome.Failure])
    }
  }

  private val cx =
    """class Cx {
      |public:
      |  def this {}
      |  def total(x: Int, y: Int = 1): Int = x * 10 + y
      |  static def pad(s: String, width: Int = 4, ch: String = "."): String = s + width + ch
      |}
      |""".stripMargin

  private def againstCx(kid: String): CompilationOutcome = {
    val out = Files.createTempDirectory("onion-cp-named")
    compile(Seq("."), "Cx.on" -> cx) match {
      case CompileSucceeded(classes) =>
        val written = CompiledClassWriter.writeAll(classes.map(c => c.copy(c.className, out.toString, c.content)).asJava)
        assert(written.error == null, String.valueOf(written.error))
      case other => fail(other.toString)
    }
    compile(Seq(out.toString), "Kid.on" -> kid)
  }

  describe("named arguments of a method read from the classpath (#2635)") {
    it("takes them in any order, with a default left out") {
      val r = againstCx("val c = new Cx()\nIO::println(c.total(y = 2, x = 3))\nIO::println(Cx::pad(ch = \"-\", s = \"a\"))\n")
      assert(r.isInstanceOf[CompilationOutcome.Success], r.toString)
    }
    it("rejects a name the method does not have") {
      val r = againstCx("val c = new Cx()\nIO::println(c.total(z = 2, x = 3))\n")
      assert(r.isInstanceOf[CompilationOutcome.Failure])
    }
  }
}
