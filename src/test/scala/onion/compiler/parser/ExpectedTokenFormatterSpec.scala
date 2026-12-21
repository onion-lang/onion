package onion.compiler.parser

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import scala.jdk.CollectionConverters._

class ExpectedTokenFormatterSpec extends AnyFunSpec with Matchers {
  private def format(images: Array[String], kinds: Int*): String =
    ExpectedTokenFormatter.formatKinds(kinds.map(Int.box).asJava, images)

  describe("ExpectedTokenFormatter.formatKinds") {
    it("falls back when no expected token is available") {
      format(Array.empty) shouldBe "valid token"
      format(Array("unused")) shouldBe "valid token"
    }

    it("names each token once and in encounter order") {
      format(Array("<EOF>", "\"class\"", "\"interface\"", "\"record\""), 2, 1, 2) shouldBe
        "\"interface\" or \"class\""
    }

    it("joins one to three expected tokens with the existing separators") {
      val images = Array("<EOF>", "a", "b", "c")
      format(images, 1) shouldBe "a"
      format(images, 1, 2) shouldBe "a or b"
      format(images, 1, 2, 3) shouldBe "a, b or c"
    }

    it("keeps the existing four-token boundary and truncates after four") {
      val images = Array("<EOF>", "a", "b", "c", "d", "e", "f")
      format(images, 1, 2, 3, 4) shouldBe "a, b, c, d, ... (0 more)"
      format(images, 1, 2, 3, 4, 5, 6) shouldBe "a, b, c, d, ... (2 more)"
    }
  }

  describe("ExpectedTokenFormatter.formatAllKinds") {
    it("lists every token without truncating") {
      val images = Array("<EOF>", "a", "b", "c", "d", "e", "f")
      ExpectedTokenFormatter.formatAllKinds(Seq(1, 2, 3, 4, 5, 6).map(Int.box).asJava, images) shouldBe
        "a, b, c, d, e, f"
    }
  }
}
