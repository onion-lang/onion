package onion.compiler.parser

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

class SourceContextSpec extends AnyFunSpec with Matchers {
  describe("SourceContext.at") {
    it("extracts hint context and the full source line from a 1-based position") {
      val source =
        """first line
          |  switch (value) {
          |last line""".stripMargin

      val result = SourceContext.at(source, 2, 3)

      result.context shouldBe "switch (value) {\nlast line"
      result.sourceLine shouldBe "  switch (value) {"
    }

    it("bounds hint context without truncating the source line") {
      val longLine = "x" * 205

      val result = SourceContext.at(s"header\n$longLine", 2, 1)

      result.context shouldBe "x" * 200
      result.sourceLine shouldBe longLine
    }

    it("maps a column that counts each tab as 8 back to a character offset") {
      val source = "\t\tval n = (1;"

      // two tabs = 16 columns, then `val n = (1` is 10 more, so `;` is column 27
      SourceContext.at(source, 1, 27).context shouldBe ";"
      SourceContext.at("a\tb;", 1, 10).context shouldBe ";"
    }

    it("returns empty text when the requested line is past the end of the source") {
      val result = SourceContext.at("first\nsecond", 3, 1)

      result.context shouldBe empty
      result.sourceLine shouldBe empty
    }
  }
}
