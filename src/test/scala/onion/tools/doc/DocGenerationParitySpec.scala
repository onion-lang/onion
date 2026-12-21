package onion.tools.doc

import onion.compiler.StandIns

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}
import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters.*

/**
 * `oniondoc` is written in Onion (`OnionDocGeneration`, a late source). `DocComment`, `DocModel`,
 * `Markdown` and `HtmlWriter` keep their Scala bodies as the stand-in, so both must document every
 * file alike: this spec builds the model and the pages of every Onion source in the repository
 * both ways and compares them.
 */
class DocGenerationParitySpec extends AnyFunSpec {
  private val roots = Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late", "dogfood")

  private lazy val sources: Seq[Path] =
    roots.map(Paths.get(_)).filter(Files.isDirectory(_)).flatMap { root =>
      val walk = Files.walk(root)
      try walk.iterator().asScala.filter(p => p.toString.endsWith(".on")).toList finally walk.close()
    }.sortBy(_.toString)

  private def read(p: Path): String = new String(Files.readAllBytes(p), StandardCharsets.UTF_8)

  private val markdownSamples = Seq(
    "# Title\n\n## Sub", "This is **bold** and *italic* and _also_.", "Use `x + 1` here.",
    "```onion\nval x = 1\n```", "```\nunclosed", "- one\n- two\n* three", "1. first\n2. second\n\ntext",
    "See [Onion](https://example.com/onion).", "a < b && c > d", "broken [link( and `tick and **open",
    "####### seven\n#nospace\n# ok", "line one\nline two\n\n- item\nafter", "x_y_z *a* __ ** **", "\r\nwin\r\nlines\r"
  )

  private val commentSamples = Seq(
    "/** Summary.\n * More.\n *\n * Second para.\n * @param x the x\n *   continued\n * @return y\n * @throws E when\n * @since 1\n */",
    "/***/", "/** */", "plain text", "/* not doc */", "/**\n@see Other\n@author A\n@author B\n@deprecated use C\n@custom tag body\n*/",
    "/** @param */", "/**\n *no space\n *\n   * indented\n */"
  )

  describe("oniondoc written in Onion matches the Scala stand-in") {
    it("is the generator this build runs") {
      assert(DocGeneration.inOnion != null, "onion.tools.doc.OnionDocGeneration is not on the classpath")
    }

    it("finds sources to compare") {
      assert(sources.size > 50)
    }

    it("reads doc comments alike") {
      for (raw <- commentSamples)
        assert(DocGeneration.inOnion.parseComment(raw) == StandIns.run(DocComment.parse(raw)), raw)
    }

    it("renders markdown alike") {
      for (md <- markdownSamples)
        assert(DocGeneration.inOnion.markdown(md) == StandIns.run(Markdown.toHtml(md)), md)
    }

    it("documents every source file alike, model and pages") {
      val onion = DocGeneration.inOnion
      val models = sources.map { p =>
        val text = read(p)
        val name = p.getFileName.toString
        val inOnion = onion.model(text, name)
        val inScala = StandIns.run(DocModel.fromSource(text, name))
        assert(inOnion == inScala, p.toString)
        inOnion
      }
      assert(models.exists(_.types.exists(_.doc.isDefined)), "no documented type in the corpus")
      for (file <- models; t <- file.types)
        assert(onion.typePage(t) == StandIns.run(HtmlWriter.typePage(t)), s"${file.sourceName}: ${t.name}")
      assert(onion.indexPage(models.asJava) == StandIns.run(HtmlWriter.indexPage(models.toList)))
    }
  }
}
