package onion.tools.format

import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters.*

/**
 * The formatter behind `onion fmt` is written in Onion (`OnionSourceFormatting`, a late
 * source). `OnionFormatter` keeps its Scala bodies as the stand-in; this spec formats the
 * same sources both ways and compares the text and the token signature: every Onion source
 * in the repository, and the edge cases the formatter's own documentation names.
 */
class SourceFormattingParitySpec extends AnyFunSpec {
  private def same(source: String): Unit = {
    val onion = SourceFormatting.inOnion
    assert(onion.format(source) == OnionFormatter.standInFormat(source).text, s"format differs on:\n$source")
    assert(onion.signature(source).asScala.toSeq == OnionFormatter.standInSignature(source), s"signature differs on:\n$source")
  }

  private def sources(dir: String): Seq[File] = {
    val root = new File(dir)
    if (!root.exists) Seq.empty
    else Files.walk(root.toPath).iterator().asScala.map(_.toFile).filter(_.getName.endsWith(".on")).toSeq
  }

  describe("the formatter written in Onion matches the Scala stand-in") {
    it("is the formatter this build uses") {
      assert(SourceFormatting.inOnion != null, "onion.tools.format.OnionSourceFormatting is not on the classpath")
    }

    it("on the edge cases") {
      Seq(
        "", "   ", "\n\n", " \t \n",
        "val x = f(a , b)", "val x = f(- 1)\n", "IO::println(\"=\" .rep(60))\n",
        "val y = a - -b\nval z = !  done\n",
        "// only a comment", "val a = 1 // trailing\n/* block\n   comment */ val b = 2\n",
        "\tval t = 1\t+ 2\n\n\n", "val s = \"\"\"multi\nline\"\"\" .trim()\nval u = 3\n",
        "obj ?. call()\nxs ?[0]\n@ Ann\nclass C {}\n",
        "val crlf = 1\r\nval two = 2\r\n",
        "def f(): Int = return -1\n", "val x = y\n// at the end",
        "new Employee( 1, \"a\")\nnew Employee(10, \"b\")\n"
      ).foreach(same)
    }

    it("on every Onion source in the repository") {
      val all = Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late", "samples", "examples").flatMap(sources)
      assert(all.size > 100)
      all.foreach(f => same(new String(Files.readAllBytes(f.toPath), StandardCharsets.UTF_8)))
    }
  }
}
