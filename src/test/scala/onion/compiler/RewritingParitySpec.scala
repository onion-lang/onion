package onion.compiler

import onion.compiler.exceptions.CompilationException
import onion.compiler.parser.JJOnionParser
import onion.compiler.rewrite.RewritingPhase

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.io.Source

/**
 * The rewriting phase the compiler runs is written in Onion (`OnionRewriting`, a late
 * source). The Scala `Rewriting` is its stand-in in the build step that compiles it, so the
 * two must give the same tree, or the same errors, for every program: a difference would
 * make the compiler's own late sources mean something else than a user's program.
 * `RewritingPhase.checked` runs both and fails when they disagree; this spec runs it over
 * every Onion source in the repository.
 */
class RewritingParitySpec extends AnyFunSpec {

  private def under(dir: String): Seq[File] = {
    def walk(f: File): Seq[File] =
      if (f.isDirectory) Option(f.listFiles()).getOrElse(Array.empty[File]).toSeq.sortBy(_.getName).flatMap(walk)
      else if (f.getName.endsWith(".on")) Seq(f) else Nil
    walk(new File(dir))
  }

  private val config = CompilerConfig(
    classPath = Nil, superClass = "java.lang.Object", encoding = "UTF-8", outputDirectory = ".", maxErrorReports = 10)

  describe("the rewriting phase written in Onion matches the Scala stand-in") {
    it("is the phase this build runs") {
      assert(RewritingPhase.isAvailable, "onion.compiler.rewrite.OnionRewriting is not on the classpath")
    }

    Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late").foreach { dir =>
      val files = under(dir)
      it(s"$dir: finds sources") { assert(files.nonEmpty) }
      files.foreach { f =>
        it(s"${f.getPath}: the same tree, or the same errors") {
          val code = Source.fromFile(f, "UTF-8").mkString
          val parsed =
            try Some(new JJOnionParser(new StringReader(code)).unit().copy(sourceFile = f.getPath))
            catch { case _: onion.compiler.parser.ParseException => None }
          parsed.foreach { unit =>
            // A disagreement is an IllegalStateException; a program both reject is fine.
            try RewritingPhase.checked(config, Seq(unit))
            catch { case _: CompilationException => () }
          }
        }
      }
    }
  }
}
