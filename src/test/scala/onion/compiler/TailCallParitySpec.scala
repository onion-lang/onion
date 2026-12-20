package onion.compiler

import onion.compiler.optimization.{MutualRecursionOptimization, TailCallOptimization}

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.io.Source

/**
 * The optimizations are written in Onion (`OnionTailCallOptimization` and
 * `OnionMutualRecursionOptimization`, late sources). The Scala `TailCallOptimization` and
 * `MutualRecursionOptimization` are their stand-ins in the build step that compiles them,
 * so each pair must turn the same methods into the same loops. This spec compiles every Onion
 * source in the repository both ways and compares the class files byte for byte.
 *
 * `withStandIn` switches every part that has a stand-in (`StandIns`), so the same
 * comparison also holds the AST walks and the generic signature encoder to their Scala
 * versions.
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

    it("a mutual-recursion group becomes the same state machine either way") {
      val code =
        """class Parity {
          |  static @TailRecursive def isEven(n: Int): Boolean { if n == 0 { return true } return isOdd(n - 1) }
          |  static @TailRecursive def isOdd(n: Int): Boolean { if n == 0 { return false } return isEven(n - 1) }
          |public:
          |  static def main(args: String[]): void { println(isEven(100000)) }
          |}
          |""".stripMargin
      val file = new File("parity.on")
      val inOnion = classesOf(file, code)
      val inScala = TailCallOptimization.withStandIn(classesOf(file, code))
      assert(MutualRecursionOptimization.isAvailable)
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
