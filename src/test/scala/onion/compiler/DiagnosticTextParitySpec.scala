package onion.compiler

import onion.compiler.diagnostics.{DiagnosticRenderer, DiagnosticText}

import java.io.File
import java.nio.charset.Charset
import java.nio.file.Files
import org.scalatest.funspec.AnyFunSpec

/**
 * How errors, warnings and the typed classes of `--dump-typed-ast` read on the console is
 * written in Onion (`OnionDiagnosticText`, a late source). `DiagnosticRenderer` keeps its
 * Scala bodies as the stand-in; this spec renders the same diagnostics both ways and
 * compares the text: real files (tabs, UTF-8 and Shift_JIS lines, spans), files that
 * cannot be read, and every sample program's typed classes.
 */
class DiagnosticTextParitySpec extends AnyFunSpec {
  private def compile(files: Seq[String], dumpTyped: Boolean = false): pipeline.CompilationResult = {
    val config = CompilerConfig(Seq("."), null, "UTF-8", "", 100, dumpTypedAst = dumpTyped)
    new OnionCompiler(config).compileDetailed(files.toArray)
  }

  private def written(code: String, charset: Charset = java.nio.charset.StandardCharsets.UTF_8): String = {
    val f = File.createTempFile("diagnostic-text", ".on")
    f.deleteOnExit()
    Files.write(f.toPath, code.getBytes(charset))
    f.getPath
  }

  private def sameErrors(errors: Seq[CompileError]): Unit = {
    assert(errors.nonEmpty)
    errors.foreach { e =>
      assert(DiagnosticText.inOnion.formatError(e) == DiagnosticRenderer.standInFormatError(e))
    }
  }

  describe("the diagnostic text written in Onion matches the Scala stand-in") {
    it("is the text this build uses") {
      assert(DiagnosticText.inOnion != null, "onion.compiler.diagnostics.OnionDiagnosticText is not on the classpath")
    }

    it("quotes the source line with a marker under the span, tabs expanded") {
      val src = written("class A {\npublic:\n\tdef f(): Int {\n\t\tval x: Int = naem\n\t\treturn \"s\"\n\t}\n}\nfoo(1, 2)\n")
      sameErrors(compile(Seq(src)).allErrors)
    }

    it("quotes a UTF-8 line and a line in the platform charset alike") {
      val utf8 = written("val 名前: Int = \"文字列\"\n")
      val sjis = written("val 名前: Int = \"文字列\"\n", Charset.forName("Shift_JIS"))
      sameErrors(compile(Seq(utf8)).allErrors)
      sameErrors(compile(Seq(sjis)).allErrors)
    }

    it("writes errors without a file, without a line and with an unreadable file") {
      val errors = Seq(
        CompileError(null, null, "no file", Some("E0001")),
        CompileError("", Location(3, 4), "empty file name"),
        CompileError("does/not/exist.on", Location(3, 4), "missing file", Some("E0002")),
        CompileError("does/not/exist.on", null, "no location"),
        CompileError("does/not/exist.on", Location(0, 0), "line zero"),
        CompileError(written("a\nb\n"), Location(2, 0), "column zero"),
        CompileError(written("a\nb\n"), Location(9, 1), "past the end"),
        CompileError(written("abcdef\n"), Location(1, 2, 1, 5), "a span")
      )
      sameErrors(errors)
    }

    it("writes warnings with and without a location") {
      val warnings = Seq(
        CompileWarning("a.on", Location(1, 2), WarningCategory.UnusedVariable, "unused"),
        CompileWarning("a.on", null, WarningCategory.UnusedImport, "no location"),
        CompileWarning(null, Location(5, 1), WarningCategory.EmptyBlock, "no file")
      )
      warnings.foreach { w =>
        assert(DiagnosticText.inOnion.formatWarning(w) == DiagnosticRenderer.standInFormatWarning(w))
      }
    }

    val samples = Option(new File("run").listFiles()).getOrElse(Array.empty[File]).filter(_.getName.endsWith(".on")).sortBy(_.getName)
    it("finds the sample programs") { assert(samples.nonEmpty) }
    samples.foreach { f =>
      it(s"${f.getPath}: the same typed classes") {
        compile(Seq(f.getPath), dumpTyped = true).debugArtifacts.typedClasses.getOrElse(Seq.empty).foreach { cls =>
          assert(DiagnosticText.inOnion.formatClass(cls) == DiagnosticRenderer.standInFormatClass(cls))
        }
      }
    }
  }
}
