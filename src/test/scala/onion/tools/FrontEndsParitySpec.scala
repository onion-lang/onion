package onion.tools

import java.io.{ByteArrayOutputStream, PrintStream}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}

import onion.compiler.StandIns
import scala.jdk.CollectionConverters.*
import org.scalatest.funsuite.AnyFunSuite
import org.scalatest.matchers.should.Matchers

/**
 * `onionc` and `onion script.on` are written in Onion (`OnionCompilerFrontend.on`,
 * `OnionScriptRunner.on`), with no Scala stand-in left (docs/design/self-hosting-cli.md). Each
 * command line here still runs twice, the second time under `StandIns.run`, and must give the
 * same exit code, stdout, stderr and files: the two runs must not disturb each other.
 */
class FrontEndsParitySpec extends AnyFunSuite with Matchers:
  private final case class Run(exitCode: Int, out: String, err: String)

  private def capture(body: => Int): Run =
    val (outBuf, errBuf) = (new ByteArrayOutputStream(), new ByteArrayOutputStream())
    val (out, err) = (new PrintStream(outBuf, true, "UTF-8"), new PrintStream(errBuf, true, "UTF-8"))
    val (savedOut, savedErr) = (System.out, System.err)
    val code =
      try
        System.setOut(out); System.setErr(err)
        Console.withOut(out)(Console.withErr(err)(body))
      finally
        System.setOut(savedOut); System.setErr(savedErr)
    Run(code, outBuf.toString(StandardCharsets.UTF_8), errBuf.toString(StandardCharsets.UTF_8))

  private def bothWays(body: => Int): Run =
    val inOnion = capture(body)
    val inScala = capture(StandIns.run(body))
    inOnion shouldBe inScala
    inOnion

  private def source(text: String): Path =
    val file = Files.createTempFile("frontends", ".on")
    file.toFile.deleteOnExit()
    Files.writeString(file, text)
    file

  test("the shipped compiler has the front ends written in Onion"):
    classOf[CompilerFrontend].getProtectionDomain.getCodeSource should not be null
    classOf[ScriptRunner].getDeclaredMethods.map(_.getName) should contain ("prepare")

  test("onionc: usage, version and rejected command lines"):
    bothWays(CompilerFrontend.runCommandLine(Array("--help"))).out should include("Usage: onionc")
    bothWays(CompilerFrontend.runCommandLine(Array("-v"))).out should include("Onion Compiler version")
    bothWays(CompilerFrontend.runCommandLine(Array.empty)).exitCode shouldBe -1
    val hello = source("IO::println(\"hi\")\n").toString
    for args <- Seq(
        Seq("-classpath"), Seq("-maxErrorReports", "5", hello), Seq("--warn", "loud", hello),
        Seq("--contracts", "verify", hello), Seq("--contracts", "never", hello), Seq("-encoding", "no-such-charset", hello),
        Seq("-maxErrorReport", "0", hello), Seq("--Wno", "W9999", hello), Seq("--profile-format", "xml", hello),
        Seq("-d"), Seq("--print-classpath", "/no/such/file.on"))
    do bothWays(CompilerFrontend.runCommandLine(args.toArray)).exitCode shouldBe -1

  test("onionc: a compile error, a compile, --effects and --print-classpath"):
    val broken = source("val x: Int = \"no\"\n").toString
    bothWays(CompilerFrontend.runCommandLine(Array(broken))).err should include("E0")
    val tool = source("def greet(name: String): String = \"hi \" + name\nIO::println(greet(\"x\"))\n").toString
    val out = Files.createTempDirectory("frontends-out")
    val compiled = bothWays(CompilerFrontend.runCommandLine(Array("-d", out.toString, "--effects", "--dump-typed-ast", tool)))
    compiled.exitCode shouldBe 0
    compiled.err should include("greet")
    Files.list(out).count() should be > 0L
    val classpath = bothWays(CompilerFrontend.runCommandLine(Array("--print-classpath", "-d", out.toString, "-classpath", "a.jar", tool)))
    classpath.out.trim shouldBe Seq(out.toString, "a.jar").mkString(java.io.File.pathSeparator)

  test("onion: usage, version, a run, a compile error and a runtime error"):
    bothWays(ScriptRunner.runMain(Array("--help"))).out should include("Usage: onion")
    bothWays(ScriptRunner.runMain(Array("--version"))).out should include("Onion Script Runner version")
    bothWays(ScriptRunner.runMain(Array.empty)).exitCode shouldBe -1
    bothWays(ScriptRunner.runMain(Array("--watch"))).out should include("Usage: onion")
    val args = source("def main(args: String[]): Int { IO::println(\"n=\" + args.length); return 3 }\n").toString
    val ran = bothWays(ScriptRunner.runMain(Array("--Wno", "unused-parameter", args, "--count", "2")))
    ran shouldBe Run(3, "n=2" + System.lineSeparator(), "")
    val broken = source("val x: Int = \"no\"\n").toString
    bothWays(ScriptRunner.runMain(Array(broken))).exitCode shouldBe -1
    val throwing = source("throw new RuntimeException(\"boom\")\n").toString
    val thrown = bothWays(ScriptRunner.runMain(Array(throwing)))
    thrown.exitCode shouldBe 1
    thrown.err should include("boom")
    bothWays(new ScriptRunner().run(Array("-maxErrorReports", "5", args))).exitCode shouldBe -1

  test("onion: prepare and execute, as the daemon splits them"):
    val script = source("IO::println(\"split\")\n").toString
    val prepared = new ScriptRunner().prepare(Array(script)).prepared
    val viaScala = StandIns.run(new ScriptRunner().prepare(Array(script))).prepared
    prepared.scriptName shouldBe viaScala.scriptName
    prepared.classes.asScala.map(_.className) shouldBe viaScala.classes.asScala.map(_.className)
    bothWays(new ScriptRunner().execute(prepared)) shouldBe Run(0, "split" + System.lineSeparator(), "")
    val nothing = new ScriptRunner().prepare(Array.empty)
    nothing.prepared shouldBe null
    nothing.exitCode shouldBe -1
