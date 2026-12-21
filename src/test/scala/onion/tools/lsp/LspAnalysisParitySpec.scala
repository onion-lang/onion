package onion.tools.lsp

import onion.compiler.{CompileError, CompileWarning, Location, WarningCategory}
import org.eclipse.lsp4j.{DiagnosticSeverity, SymbolKind}

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}
import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters.*

/**
 * The language server's analysis of a document is written in Onion (`OnionLspAnalysis`, a late
 * source). `LspStandIn`, `SourceRegions` and `OnionSemanticTokens` keep their Scala bodies as the
 * stand-in, so both must answer alike: this spec asks both every question the server asks, over
 * every Onion source in the repository and a set of hand-written edge cases.
 */
class LspAnalysisParitySpec extends AnyFunSpec {
  private val roots = Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late", "dogfood")

  private lazy val sources: Seq[(String, String)] = {
    val files = roots.map(Paths.get(_)).filter(Files.isDirectory(_)).flatMap { root =>
      val walk = Files.walk(root)
      try walk.iterator().asScala.filter(_.toString.endsWith(".on")).toList finally walk.close()
    }.sortBy(_.toString)
    files.map(p => p.toString -> new String(Files.readAllBytes(p), StandardCharsets.UTF_8)) ++ edgeCases.zipWithIndex.map {
      case (text, i) => s"edge-$i" -> text
    }
  }

  private val edgeCases = Seq(
    "", "\n", "class", "\"unterminated", "'c", "re\"\\d+\" // x", "/* open", "val s = \"a #{b + \"#{c}\"} d\"",
    "\tclass\tTab {\n\t\tdef f(x: Int, y: String): Int = x\n\t}", "def g(\n  a: Int) { f(1, (2), g(3, ",
    "class A {\r\n  val x: Int\r\n    var y: Int = 1\r\n}\r\n", "record R(a: Int) enum E { A } interface I {}",
    "x = 1 /** doc */ `class` \"\"\"multi\nline\"\"\" 0x1F 1.5e3 'q' file\"a\\\"b\" IO::println(1)"
  )

  private def same[A](what: String, inOnion: A, inScala: A): Unit =
    assert(java.util.Objects.deepEquals(inOnion, inScala), s"$what: $inOnion against $inScala")

  private lazy val onion = LspAnalysis.inOnion

  describe("the language server's analysis written in Onion matches the Scala stand-in") {
    it("is the analysis this build runs") {
      assert(onion != null, "onion.tools.lsp.OnionLspAnalysis is not on the classpath")
    }

    it("reads every document alike: code mask, symbols, outline, semantic tokens") {
      assert(sources.size > 50)
      for ((name, text) <- sources) {
        same(s"$name codeMask", onion.codeMask(text), LspStandIn.codeMask(text))
        val defs = LspStandIn.definitions("file:///x.on", text)
        same(s"$name definitions", onion.definitions("file:///x.on", text), defs)
        same(s"$name documentSymbols", onion.documentSymbols(text), LspStandIn.documentSymbols(text))
        val classifier = new SemanticClassifier {
          def kindOf(n: String): SymbolKind = defs.asScala.find(_.name == n).map(_.kind).orNull
          def isDeclarationAt(n: String, line: Int, column: Int): Boolean = defs.asScala.exists(d => d.name == n && d.line == line)
        }
        same(s"$name semanticTokens", onion.semanticTokens(text, classifier), LspStandIn.semanticTokens(text, classifier))
      }
    }

    it("answers alike at positions in every document: words, completion, hover, signatures, rename") {
      for ((name, text) <- sources) {
        val defs = LspStandIn.definitions("file:///x.on", text)
        val lines = text.split("\n", -1)
        // A sample of positions: a few per line on the first lines, so the spec stays quick.
        for (line <- 0 until math.min(lines.length + 1, 40); column <- Seq(-1, 0, 1, 3, 6, 10, 17, 25, 40, 200)) {
          val where = s"$name:$line:$column"
          val lineText = LspStandIn.lineAt(text, line)
          same(s"$where lineAt", onion.lineAt(text, line), lineText)
          val word = LspStandIn.wordAt(lineText, column)
          same(s"$where wordAt", onion.wordAt(lineText, column), word)
          val method = LspStandIn.methodNameBefore(lineText, column)
          same(s"$where methodNameBefore", onion.methodNameBefore(lineText, column), method)
          same(s"$where completions", onion.completions(lineText, column, defs), LspStandIn.completions(lineText, column, defs))
          val first = defs.asScala.find(_.name == word).orNull
          same(s"$where hover", onion.hoverText(word, first), LspStandIn.hoverText(word, first))
          val named = defs.asScala.filter(_.name == method).asJava
          same(s"$where signatureHelp", onion.signatureHelp(lineText, column, named), LspStandIn.signatureHelp(lineText, column, named))
          if (column >= 0 && column <= 10 && line % 3 == 0)
            same(s"$where rename", onion.renameEdits(text, line, column, "renamed"), LspStandIn.renameEdits(text, line, column, "renamed"))
        }
      }
    }

    it("turns compiler locations and messages into the same diagnostics") {
      val content = "class A {\n\tdef f(x: Int): Int = y.z + 1\n  val q = \"s\"\n}\n//> using dep \"a:b:1\"\r\n  //> using dep \"c:d:2\"\r\n"
      val locations = Seq(null, Location(1, 1), Location(2, 9), Location(2, 23), Location(2, 23, 2, 25), Location(2, 23, 3, 2),
        Location(2, 30, 2, 29), Location(3, 11), Location(3, 3), Location(9, 4), Location(0, 0), Location(2, 200))
      for (loc <- locations) {
        same(s"range $loc", onion.locationToRange(loc, content), LspStandIn.locationToRange(loc, content))
        val error = CompileError("A.on", loc, "message", if (loc == null) None else Some("E0005"))
        same(s"error $loc", onion.errorDiagnostic(error, content), LspStandIn.errorDiagnostic(error, content))
        for (category <- Seq(WarningCategory.LibraryEffectTableMalformed, WarningCategory.values.head)) {
          val warning = CompileWarning("A.on", loc, category, "careful")
          same(s"warning $loc $category", onion.warningDiagnostic(warning, content), LspStandIn.warningDiagnostic(warning, content))
        }
      }
      for (line <- -1 to 8; column <- Seq(-1, 0, 1, 5, 99))
        same(s"directive error $line:$column", onion.directiveErrorDiagnostic(content, line, column, "bad"),
          LspStandIn.directiveErrorDiagnostic(content, line, column, "bad"))
      for (lines <- Seq(Seq.empty[Int], Seq(5), Seq(5, 6), Seq(9, 12)); severity <- DiagnosticSeverity.values) {
        val boxed = lines.map(Integer.valueOf).asJava
        same(s"directive block $lines", onion.directiveBlockDiagnostic(content, boxed, severity, "note"),
          LspStandIn.directiveBlockDiagnostic(content, boxed, severity, "note"))
      }
      val crash = new IllegalStateException("boom")
      same("internal error", onion.internalErrorDiagnostic(crash), LspStandIn.internalErrorDiagnostic(crash))
      same("pending", onion.projectPendingDiagnostic(), LspStandIn.projectPendingDiagnostic())
    }
  }
}
