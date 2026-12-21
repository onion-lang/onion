package onion.tools

import onion.tools.project.Dependency
import scala.jdk.CollectionConverters.*
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

/**
 * `//> using` directive parsing: what is accepted, where, and that nothing in `//>` form is
 * silently ignored. Messages are English-only tool messages (like `onion.toml`'s), so the
 * substrings asserted here do not depend on the JVM locale.
 */
class ScriptDirectivesSpec extends AnyFunSuite with Matchers:

  private def parse(text: String) = ScriptDirectives.parse(text)

  private def parseAll(sources: Seq[(String, String)]) =
    ScriptDirectives.parseAll(sources.map(_._1).asJava, sources.map(_._2).asJava)

  test("no directives is an empty set"):
    parse("IO::println(\"hi\")\n").get shouldBe ScriptDirectives.Directives.empty

  test("reads quoted and bare dependencies, repositories, and trailing comments"):
    val directives = parse(
      """#!/usr/bin/env onion
        |// A script that needs POI.
        |/* license
        |   header */
        |
        |//> using dep "org.apache.poi:poi-ooxml:5.5.1"
        |//> using dep com.example:bare:1.0.0   // unquoted works too
        |//> using repository "https://example.com/maven"   // optional
        |//>using deps "a.b:c:1" "d.e:f:2"
        |//> using repository file:///tmp/repo
        |
        |tool go(): Int { return 0 }
        |""".stripMargin).get

    directives.dependencies.asScala shouldBe Seq(
      Dependency("org.apache.poi", "poi-ooxml", "5.5.1"),
      Dependency("com.example", "bare", "1.0.0"),
      Dependency("a.b", "c", "1"),
      Dependency("d.e", "f", "2")
    )
    directives.repositories.asScala shouldBe Seq("https://example.com/maven", "file:///tmp/repo")

  test("the same dependency twice at the same version is one dependency"):
    parse(
      """//> using dep "a:b:1"
        |//> using dep "a:b:1"
        |""".stripMargin).get.dependencies.asScala shouldBe Seq(Dependency("a", "b", "1"))

  test("a directive after code is an error that says to move it up"):
    val error = parse(
      """//> using dep "a:b:1"
        |val x: Int = 1
        |  //> using dep "c:d:2"
        |""".stripMargin).getError
    error.line shouldBe 3
    error.column shouldBe 3
    error.message should include("must come before any code")

  test("code sharing a line with the end of a block comment ends the leading block"):
    val error = parse(
      """/* header */ val x: Int = 1
        |//> using dep "a:b:1"
        |""".stripMargin).getError
    error.line shouldBe 2
    error.message should include("must come before any code")

  test("a //> line in the leading block must be a using directive"):
    val error = parse("//> usin dep \"a:b:1\"\n").getError
    error.line shouldBe 1
    error.message should include("Unknown directive `usin`")
    parse("//>\n").getError.message should include("Malformed directive")
    parse("//> using\n").getError.message should include("Malformed directive")

  test("an unsupported key is named, with what is supported"):
    val error = parse("//> using scala \"3.3.7\"\n").getError
    error.column shouldBe 11
    error.message should include("`using scala`")
    error.message should include("`using dep`")

  test("a key needs a value, and a quoted value must be terminated"):
    parse("//> using dep\n").getError.message should include("needs at least one value")
    parse("//> using dep \"a:b:1\n").getError.message should include("Unterminated string")

  test("a coordinate must be group:artifact:version"):
    val error = parse("//> using dep \"org.example:lib\"\n").getError
    error.line shouldBe 1
    error.column shouldBe 15
    error.message should include("expected \"group:artifact:version\"")
    parse("//> using dep \"a:b:c:d\"\n").getError.message should include("Invalid dependency coordinate")
    parse("//> using dep \"org::lib:1\"\n").getError.message should include("`::`")

  test("versions must be exact: no ranges, no latest, no +"):
    Seq("[1.0,2.0)", "(,1.0]", "latest.release", "LATEST", "RELEASE", "1.+").foreach { version =>
      withClue(version) {
        parse(s"//> using dep \"a:b:$version\"\n").getError.message should include("must be exact")
      }
    }

  test("a repository must be an absolute http, https or file URL"):
    parse("//> using repository \"ftp://example.com/maven\"\n").getError.message should
      include("Invalid repository URL")
    parse("//> using repository \"relative/path\"\n").getError.message should
      include("Invalid repository URL")

  test("two versions of one module is an error, not a silent pick"):
    val error = parse(
      """//> using dep "a:b:1"
        |//> using dep "a:b:2"
        |""".stripMargin).getError
    error.line shouldBe 2
    error.message should include("a:b is declared twice")

  test("renders like a compiler diagnostic, naming the script"):
    ScriptDirectives.DirectiveError(3, 5, "boom").render("s.on") shouldBe "s.on:3:5: error: boom"

  // ------------------------------------------------- several sources (onionc a.on b.on)

  test("parseAll unions the directives of several files, each module once"):
    val merged = parseAll(Seq(
      "a.on" -> "//> using repository \"https://one.example.com/maven\"\n//> using dep \"a:b:1\"\n",
      "b.on" -> "//> using dep \"a:b:1\" \"c:d:2\"\n//> using repository \"https://two.example.com/maven\"\n",
      "c.on" -> "IO::println(\"no directives\")\n"
    )).get
    merged.dependencies.asScala.map(_.render) shouldBe Seq("a:b:1", "c:d:2")
    merged.repositories.asScala shouldBe Seq("https://one.example.com/maven", "https://two.example.com/maven")

  test("parseAll of one file is parse"):
    val text = "//> using dep \"a:b:1\"\n//> using repository \"https://x.example.com/m\"\n"
    parseAll(Seq("s.on" -> text)).get shouldBe parse(text).get

  test("parseAll rejects two versions of one module across files, naming both"):
    val error = parseAll(Seq(
      "a.on" -> "//> using dep \"a:b:1\"\n",
      "b.on" -> "// header\n//> using dep \"a:b:2\"\n"
    )).getError
    error should startWith("b.on:2:15: error:")
    error should include("a:b is declared at 1 in a.on and at 2 here")

  test("parseAll reports a conflict within one file as parse does"):
    parseAll(Seq(
      "a.on" -> "//> using dep \"a:b:1\"\n//> using dep \"a:b:2\"\n"
    )).getError should (startWith("a.on:2:") and include("a:b is declared twice"))

  test("parseAll renders a single file's error against that file"):
    parseAll(Seq(
      "ok.on" -> "//> using dep \"a:b:1\"\n",
      "bad.on" -> "//> using dep \"a:b:[1,2)\"\n"
    )).getError should (startWith("bad.on:1:") and include("must be exact"))

  test("a byte order mark before the first directive is skipped"):
    parse("\uFEFF//> using dep \"a.b:c:1\"\nIO::println(1)\n").get.dependencies.asScala shouldBe
      Seq(Dependency("a.b", "c", "1"))

  test("only the word `using` after code is an error, not a longer word"):
    parse("IO::println(1)\n//> usingx is just a comment\n").get shouldBe ScriptDirectives.Directives.empty
    parse("IO::println(1)\n  //>\tusing dep \"a.b:c:1\"\n").getError.line shouldBe 2

  test("a bad value on an earlier line is reported before a malformed later line"):
    val error = parse("//> using dep \"a.b:c\"\n//> using nonsense x\n").getError
    error.line shouldBe 1
    error.message should include("Invalid dependency coordinate")

  test("the scanner reports the directives it read before its first problem"):
    val scan = ScriptDirectiveScanner.scan("//> using dep \"a.b:c:1\"\n//> using\n")
    scan.directives.size shouldBe 1
    scan.directives.get(0).values.get(0).column shouldBe 15
    scan.problem.line shouldBe 2
    ScriptDirectiveScanner.directiveLines("// x\n//> using dep a:b:1\ncode\n//> using dep c:d:1\n")
      .toString shouldBe "[2]"
