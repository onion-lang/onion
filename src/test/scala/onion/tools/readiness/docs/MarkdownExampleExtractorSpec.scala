package onion.tools.readiness.docs

import org.scalatest.funspec.AnyFunSpec

import scala.jdk.CollectionConverters.*

import java.nio.file.Paths

class MarkdownExampleExtractorSpec extends AnyFunSpec:
  private val path = Paths.get("docs/example.md")

  describe("MarkdownExampleExtractor.extract"):
    it("extracts all four example kinds and declared output"):
      val markdown =
        """# Examples
          |<!-- onion-example: compile -->
          |```onion
          |val x = 1
          |```
          |
          |<!-- onion-example: run -->
          |```onion
          |println("ok")
          |```
          |<!-- onion-output: stdout -->
          |```text
          |ok
          |```
          |
          |<!-- onion-example: reject code=E0059 -->
          |```onion
          |bad
          |```
          |
          |<!-- onion-example: fragment reason="existing scope" -->
          |```onion
          |value.method()
          |```
          |""".stripMargin

      val result = MarkdownExampleExtractor.extract(path, markdown)

      assert(result.issues.asScala.isEmpty)
      assert(result.examples.asScala.map(_.kind) == Vector(
        new CompileExample(),
        new RunExample(),
        new RejectExample("E0059"),
        new FragmentExample("existing scope")
      ))
      assert(result.examples.asScala.map(_.location.line) == Vector(3, 8, 17, 22))
      assert(result.examples.asScala.map(_.codeLine) == Vector(4, 9, 18, 23))
      assert(result.examples.asScala(1).outputs.asScala == Vector(
        ExpectedOutput(
          MarkdownLocation(path, 12),
          OutputChannel.STDOUT,
          "ok\n"
        )
      ))
      assert(result.examples.asScala(1).outputs.asScala.map(_.location.line) == Vector(12))

    it("accepts blank lines between a directive and its fence"):
      val result = MarkdownExampleExtractor.extract(
        path,
        "<!-- onion-example: compile -->\n\n```onion\n1\n```\n"
      )

      assert(result.issues.asScala.isEmpty)
      assert(result.examples.asScala.map(_.code) == Vector("1\n"))

    it("normalizes CRLF and preserves a nested shorter backtick marker"):
      val result = MarkdownExampleExtractor.extract(
        path,
        "<!-- onion-example: compile -->\r\n" +
          "````onion\r\n```text\r\n````\r\n"
      )

      assert(result.issues.asScala.isEmpty)
      assert(result.examples.asScala.head.code == "```text\n")

    it("ignores directive-looking lines inside fenced content"):
      val result = MarkdownExampleExtractor.extract(
        path,
        """<!-- onion-example: compile -->
          |````onion
          |<!-- onion-example: run -->
          |```
          |````
          |""".stripMargin
      )

      assert(result.issues.asScala.isEmpty)
      assert(result.examples.asScala.map(_.kind) == Vector(new CompileExample()))

    it("extracts stdout followed by optional stderr"):
      val markdown =
        """<!-- onion-example: run -->
          |```onion
          |System::err.println("warn")
          |println("ok")
          |```
          |<!-- onion-output: stdout -->
          |```text
          |ok
          |```
          |<!-- onion-output: stderr -->
          |```text
          |warn
          |```
          |""".stripMargin

      val result = MarkdownExampleExtractor.extract(path, markdown)

      assert(result.issues.asScala.isEmpty)
      assert(result.examples.asScala.head.outputs.asScala == Vector(
        ExpectedOutput(
          MarkdownLocation(path, 7),
          OutputChannel.STDOUT,
          "ok\n"
        ),
        ExpectedOutput(
          MarkdownLocation(path, 11),
          OutputChannel.STDERR,
          "warn\n"
        )
      ))

    it("rejects an unclassified Onion fence"):
      val result = MarkdownExampleExtractor.extract(
        path,
        "```onion\n1\n```\n"
      )
      assert(result.examples.asScala.isEmpty)
      assert(result.issues.asScala.exists(_.message.contains("unclassified")))

    it("rejects multiple example directives for one fence"):
      val markdown =
        """<!-- onion-example: compile -->
          |<!-- onion-example: run -->
          |```onion
          |println("x")
          |```
          |<!-- onion-output: stdout -->
          |```text
          |x
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.examples.asScala.isEmpty)
      assert(result.issues.asScala.exists(_.message.contains("multiple")))

    it("reports a malformed directive without a duplicate unclassified issue"):
      val markdown =
        """<!--  onion-example: execute -->
          |```onion
          |1
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.examples.asScala.isEmpty)
      assert(result.issues.asScala.size == 1)
      assert(result.issues.asScala.head.message.contains("malformed"))

    it("rejects an orphaned example directive"):
      val result = MarkdownExampleExtractor.extract(
        path,
        "<!-- onion-example: compile -->\nordinary text\n"
      )
      assert(result.issues.asScala.exists(_.message.contains("orphaned")))

    it("reports directive issues in source order"):
      val markdown = (1 to 12)
        .map(index => s"<!-- onion-example: unknown-$index -->")
        .mkString("\n")

      val result = MarkdownExampleExtractor.extract(path, markdown)

      assert(result.issues.asScala.map(_.location.line) == (1 to 12).toVector)

    it("reports issues in source order across extraction phases"):
      val markdown =
        """```onion
          |1
          |```
          |<!-- onion-example: execute -->
          |""".stripMargin

      val result = MarkdownExampleExtractor.extract(path, markdown)

      assert(result.issues.asScala.map(_.location.line) == Vector(1, 4))

    it("does not attach output declarations to non-run examples"):
      val markdown =
        """<!-- onion-example: compile -->
          |```onion
          |val x = 1
          |```
          |<!-- onion-output: stdout -->
          |```text
          |ignored
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.examples.asScala.map(_.outputs.asScala.toVector) == Vector(Vector.empty))
      assert(result.issues.asScala.exists(_.message.contains("orphaned")))

    it("requires stdout as the first run output"):
      val markdown =
        """<!-- onion-example: run -->
          |```onion
          |println("x")
          |```
          |<!-- onion-output: stderr -->
          |```text
          |x
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.issues.asScala.exists(_.message.contains("stdout")))

    it("requires each output directive to be followed by a text fence"):
      val markdown =
        """<!-- onion-example: run -->
          |```onion
          |println("x")
          |```
          |<!-- onion-output: stdout -->
          |```json
          |"x"
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.issues.asScala.exists(_.message.contains("text fence")))

    it("rejects duplicate and orphaned output directives"):
      val markdown =
        """<!-- onion-example: run -->
          |```onion
          |println("x")
          |```
          |<!-- onion-output: stdout -->
          |```text
          |x
          |```
          |<!-- onion-output: stdout -->
          |```text
          |again
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.issues.asScala.exists(issue =>
        issue.message.contains("duplicate") ||
          issue.message.contains("orphaned")
      ))

    it("reports unsupported output streams at their source line"):
      val markdown =
        """<!-- onion-example: run -->
          |```onion
          |println("x")
          |```
          |<!-- onion-output: stdio -->
          |```text
          |x
          |```
          |""".stripMargin
      val result = MarkdownExampleExtractor.extract(path, markdown)
      assert(result.issues.asScala.exists(issue =>
        issue.location.line == 5 && issue.message.contains("malformed")
      ))

    it("rejects an unterminated Onion fence without scanning its content"):
      val result = MarkdownExampleExtractor.extract(
        path,
        "<!-- onion-example: compile -->\n" +
          "```onion\n<!-- onion-example: execute -->\n"
      )
      assert(result.issues.asScala.map(_.message) == Vector(
        "unterminated Markdown fence"
      ))
