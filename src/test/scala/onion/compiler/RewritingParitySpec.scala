package onion.compiler

import onion.compiler.exceptions.CompilationException
import onion.compiler.parser.JJOnionParser
import onion.compiler.rewrite.RewritingPhase

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.io.Source

/**
 * The rewriting phase is written in Onion (`OnionRewriting`, a late source). It used to be
 * compared here with a Scala stand-in, now deleted; this spec only runs the phase over every
 * Onion source in the repository: a tree or compile errors, never an internal error.
 * Kept until the parity specs are retired together.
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

  describe("the rewriting phase written in Onion") {
    it("is the phase this build runs") {
      assert(RewritingPhase.create(config) != null)
    }

    Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late").foreach { dir =>
      val files = under(dir)
      it(s"$dir: finds sources") { assert(files.nonEmpty) }
      files.foreach { f =>
        it(s"${f.getPath}: a tree, or compile errors") {
          val code = Source.fromFile(f, "UTF-8").mkString
          val parsed =
            try Some(new JJOnionParser(new StringReader(code)).unit().copy(sourceFile = f.getPath))
            catch { case _: onion.compiler.parser.ParseException => None }
          parsed.foreach { unit =>
            // An internal error escapes; a program the phase rejects is fine.
            try RewritingPhase.rewrite(config, Seq(unit))
            catch { case _: CompilationException => () }
          }
        }
      }
    }
  }
}
