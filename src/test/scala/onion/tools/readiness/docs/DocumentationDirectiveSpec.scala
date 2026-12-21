package onion.tools.readiness.docs

import org.scalatest.funspec.AnyFunSpec

import java.nio.file.Paths

class DocumentationDirectiveSpec extends AnyFunSpec:
  private def directive(line: String): Option[DocumentationDirective] =
    Option(DocumentationDirectives.parse(line, location)).flatMap(p => Option(p.directive()))
  private def issue(line: String): Option[DocumentationIssue] =
    Option(DocumentationDirectives.parse(line, location)).flatMap(p => Option(p.issue()))

  private val location = MarkdownLocation(Paths.get("docs/example.md"), 7)

  describe("DocumentationDirectives.parse"):
    it("parses every supported directive"):
      val cases = Vector(
        "<!-- onion-example: compile -->" ->
          new ExampleDirective(new CompileExample()),
        "<!-- onion-example: run -->" ->
          new ExampleDirective(new RunExample()),
        "<!-- onion-example: reject code=E0059 -->" ->
          new ExampleDirective(new RejectExample("E0059")),
        """<!-- onion-example: fragment reason="existing scope" -->""" ->
          new ExampleDirective(
            new FragmentExample("existing scope")
          ),
        "<!-- onion-output: stdout -->" ->
          new OutputDirective(OutputChannel.STDOUT),
        "<!-- onion-output: stderr -->" ->
          new OutputDirective(OutputChannel.STDERR)
      )

      cases.foreach { case (line, expected) =>
        assert(directive(line).contains(expected))
      }

    it("allows surrounding indentation but not invented syntax"):
      assert(
        directive("  <!-- onion-example: compile -->  ")
          .contains(new ExampleDirective(new CompileExample()))
      )

    it("ignores unrelated Markdown and HTML comments"):
      assert(DocumentationDirectives.parse("# Heading", location) == null)
      assert(DocumentationDirectives.parse("<!-- ordinary comment -->", location) == null)

    it("rejects malformed and unknown Onion directives"):
      val malformed = Vector(
        "<!-- onion-example: reject -->",
        "<!-- onion-example: reject code=59 -->",
        "<!-- onion-example: reject code=E59 -->",
        """<!-- onion-example: fragment reason="" -->""",
        "<!-- onion-example: execute -->",
        "<!--  onion-example: execute -->",
        "<!-- onion-output: stdio -->",
        "<!-- onion-example: compile",
        "<!-- onion-output: stdout --> trailing text"
      )

      malformed.foreach { line =>
        val found = issue(line)
          .getOrElse(fail(s"expected malformed directive issue for $line"))
        assert(found.location == location)
        assert(found.message.contains("unsupported or malformed"))
      }
