package onion.compiler

import onion.compiler.optimization.TailCallOptimization

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.io.Source

/**
 * Tail call optimization is written in Onion (`OnionTailCallOptimization`, a late source).
 * The Scala `TailCallOptimization` is its stand-in in the build step that compiles it, so
 * the two must turn the same methods into the same loops. This spec compiles every Onion
 * source in the repository both ways and compares the class files byte for byte.
 */
class TailCallParitySpec extends AnyFunSpec {

  private def under(dir: String): Seq[File] = {
    def walk(f: File): Seq[File] =
      if (f.isDirectory) Option(f.listFiles()).getOrElse(Array.empty[File]).toSeq.sortBy(_.getName).flatMap(walk)
      else if (f.getName.endsWith(".on")) Seq(f) else Nil
    walk(new File(dir))
  }

  private def classesOf(file: File, code: String): Option[Seq[(String, Seq[Byte])]] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(code), file.getPath))) match {
      case CompilationOutcome.Success(classes) => Some(classes.map(c => c.className -> c.content.toSeq).sortBy(_._1))
      case _ => None
    }
  }

  describe("tail call optimization written in Onion matches the Scala stand-in") {
    it("is the one this build runs") {
      assert(TailCallOptimization.isAvailable, "onion.compiler.optimization.OnionTailCallOptimization is not on the classpath")
    }

    it("the stand-in is reachable: a tail-recursive method becomes a loop either way") {
      val code = "def count(n: Int, acc: Int): Int { if n == 0 { return acc } return count(n - 1, acc + 1) }\nprintln(count(100000, 0))\n"
      val file = new File("count.on")
      val inOnion = classesOf(file, code)
      val inScala = TailCallOptimization.withStandIn(classesOf(file, code))
      assert(inOnion.isDefined && inOnion == inScala)
    }

    Seq("run", "src/test/run", "src/main/onion").foreach { dir =>
      val files = under(dir)
      it(s"$dir: finds sources") { assert(files.nonEmpty) }
      files.foreach { f =>
        it(s"${f.getPath}: the same class files") {
          val code = Source.fromFile(f, "UTF-8").mkString
          val inOnion = classesOf(f, code)
          val inScala = TailCallOptimization.withStandIn(classesOf(f, code))
          assert(inOnion.map(_.map(_._1)) == inScala.map(_.map(_._1)), "different classes")
          assert(inOnion == inScala, "different bytes")
        }
      }
    }
  }
}
