package onion.compiler.tools

import onion.tools.doc.DocComment
import scala.jdk.CollectionConverters.*
import org.scalatest.funspec.AnyFunSpec

class DocCommentSpec extends AnyFunSpec {
  describe("DocComment.parse") {
    it("extracts summary, param, and return tags") {
      val raw =
        """/**
          | * Adds two numbers together.
          | *
          | * More detail about the addition goes here.
          | *
          | * @param a the first addend
          | * @param b the second addend
          | * @return the sum of a and b
          | */""".stripMargin
      val doc = DocComment.parse(raw)
      assert(doc.summary == "Adds two numbers together.")
      assert(doc.body.contains("More detail about the addition"))
      assert(doc.params.asScala.map(_.arg) == List("a", "b"))
      assert(doc.params.asScala.head.desc == "the first addend")
      assert(doc.returns != null)
      assert(doc.returns.desc == "the sum of a and b")
    }

    it("collects throws, see, since, deprecated, and author tags") {
      val raw =
        """/**
          | * Does something risky.
          | * @throws IllegalStateException when broken
          | * @see SomethingElse
          | * @since 1.2
          | * @deprecated use the other one
          | * @author Kota
          | */""".stripMargin
      val doc = DocComment.parse(raw)
      assert(doc.throwsTags.asScala.head.arg == "IllegalStateException")
      assert(doc.throwsTags.asScala.head.desc == "when broken")
      assert(doc.see.asScala.head.desc == "SomethingElse")
      assert(doc.since.desc == "1.2")
      assert(doc.deprecated.desc == "use the other one")
      assert(doc.author.asScala.head.desc == "Kota")
    }

    it("treats the whole first paragraph as summary when no tags precede a blank line") {
      val raw = "/** A one-line summary. */"
      val doc = DocComment.parse(raw)
      assert(doc.summary == "A one-line summary.")
      assert(doc.tags.isEmpty)
    }
  }
}
