package onion.tools.readiness.docs

import org.scalatest.funspec.AnyFunSpec

import scala.jdk.CollectionConverters.*

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Paths}

class DocumentationExampleFixturesSpec extends AnyFunSpec:
  private def fixture(name: String) =
    val resource = getClass.getResource(
      s"/documentation-examples/$name"
    )
    assert(resource != null, s"missing fixture: $name")
    val path = Paths.get(resource.toURI)
    path -> Files.readString(path, StandardCharsets.UTF_8)

  describe("documentation example fixtures"):
    it("extracts a complete valid manifest"):
      val (path, markdown) = fixture("extraction-valid.md")
      val result = MarkdownExampleExtractor.extract(path, markdown)

      assert(result.issues.asScala.isEmpty)
      assert(result.examples.asScala.size == 4)
      assert(result.examples.asScala.map(_.kind) == Vector(
        new CompileExample(),
        new RunExample(),
        new RejectExample("E0002"),
        new FragmentExample(
          "uses a value introduced by surrounding prose"
        )
      ))
      assert(result.examples.asScala(1).outputs.asScala.map(_.channel) == Vector(
        OutputChannel.STDOUT,
        OutputChannel.STDERR
      ))

    it("returns every invalid-fixture classification issue"):
      val (path, markdown) = fixture("extraction-invalid.md")
      val result = MarkdownExampleExtractor.extract(path, markdown)

      assert(result.examples.asScala.map(_.kind) == Vector(new RunExample()))
      assert(result.issues.asScala.exists(_.message.contains("unclassified")))
      assert(result.issues.asScala.exists(_.message.contains("missing stdout")))
      assert(result.issues.asScala.exists(_.message.contains("malformed")))
