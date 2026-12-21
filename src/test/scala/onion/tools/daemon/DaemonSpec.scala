package onion.tools.daemon

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

import java.nio.file.{Files, Path}
import java.util.concurrent.CountDownLatch

/**
 * The compile daemon end to end, in-process: a server on a temporary socket, requests
 * through the client's wire code, a compile that produces class files, a compile that
 * fails with diagnostics relayed, and `stop`.
 */
class DaemonSpec extends AnyFunSpec with Matchers {

  private def unixSocketsSupported: Boolean =
    try { java.nio.channels.ServerSocketChannel.open(java.net.StandardProtocolFamily.UNIX).close(); true }
    catch { case _: Throwable => false }

  private def withDaemon[A](body: Path => A): A = {
    val dir = Files.createTempDirectory("onion-daemon-spec")
    val socket = dir.resolve("d.sock")
    val ready = new CountDownLatch(1)
    val server = new Thread(() => OnionDaemon.serve(socket, 60000L, new CompilerWork(), () => ready.countDown()), "daemon-under-test")
    server.setDaemon(true)
    server.start()
    ready.await()
    try body(socket)
    finally {
      try DaemonClient.request(socket, new DaemonRequest("stop", "", Array.empty[String])) catch { case _: Throwable => () }
      server.join(10000)
    }
  }

  describe("the compile daemon") {
    it("answers ping, compiles a file to class files, relays diagnostics, and stops") {
      assume(unixSocketsSupported, "Unix domain sockets are not available on this platform")
      withDaemon { socket =>
        val pong = DaemonClient.request(socket, new DaemonRequest("ping", "", Array.empty[String]))
        pong.exitCode shouldBe 0
        pong.out.trim shouldBe "pong"

        val work = Files.createTempDirectory("onion-daemon-work")
        val source = work.resolve("Hello.on")
        Files.writeString(source, "IO::println(\"hello from the daemon\")\n")
        val out = work.resolve("out")
        val args = DaemonClient.absolutize(Array("Hello.on", "-d", "out"), work)
        val ok = DaemonClient.request(socket, new DaemonRequest("compile", work.toString, args))
        withClue(ok.err) { ok.exitCode shouldBe 0 }
        Files.exists(out.resolve("HelloMain.class")) shouldBe true

        Files.writeString(source, "val x: Int = \"not an int\"\n")
        val bad = DaemonClient.request(socket, new DaemonRequest("compile", work.toString, args))
        bad.exitCode should not be 0
        bad.err should include ("E0")
      }
    }

    it("compiles a script for the client to run, returning its classes and class path") {
      assume(unixSocketsSupported, "Unix domain sockets are not available on this platform")
      withDaemon { socket =>
        val work = Files.createTempDirectory("onion-daemon-script")
        val source = work.resolve("Greet.on")
        Files.writeString(source, "def main(name: String): Int {\n  IO::println(\"hi \" + name)\n  return 3\n}\n")
        val runner = DaemonClient.absolutizeRunnerOptions(Array.empty, work) :+ source.toString
        val channel = java.nio.channels.SocketChannel.open(java.net.UnixDomainSocketAddress.of(socket))
        try {
          val out = new java.io.DataOutputStream(java.nio.channels.Channels.newOutputStream(channel))
          val in = new java.io.DataInputStream(java.nio.channels.Channels.newInputStream(channel))
          DaemonProtocol.writeRequest(out, new DaemonRequest("compile-script", work.toString, runner :+ "world"))
          val response = DaemonProtocol.readResponse(in)
          withClue(response.err) { response.exitCode shouldBe 0 }
          val bundle = DaemonProtocol.readBundle(in)
          bundle.scriptName shouldBe "Greet.on"
          bundle.classPath.toList shouldBe List(work.toString)
          bundle.classes.map(_.className) should contain ("GreetMain")
          bundle.classes.forall(_.content.length > 0) shouldBe true
        } finally channel.close()
      }
    }

    it("compiles a script against its //> using dep jars and returns them in the class path") {
      // The daemon's half directly, without a socket: the directive handling is in
      // ScriptRunner.prepare, which the daemon runs.
      if (System.getProperty("onion.cache.dir") == null)
        System.setProperty("onion.cache.dir", Files.createTempDirectory("onion-script-cache").toString)
      val repository = onion.tools.project.FixtureMavenRepository.publish()
      locally {
        val work = Files.createTempDirectory("onion-daemon-deps")
        val source = work.resolve("Deps.on")
        Files.writeString(source,
          s"""//> using repository "${repository.toUri}"
             |//> using dep "${onion.tools.project.FixtureMavenRepository.Coordinate.render}"
             |import { com.example.oniontest.Greeter }
             |IO::println(Greeter::greet())
             |""".stripMargin)
        val runner = DaemonClient.absolutizeRunnerOptions(Array.empty, work) :+ source.toString
        val result = OnionDaemon.compileScript(new CompilerWork(), runner)
        val response = result.response
        val bundle = result.bundle
        withClue(response.err) { response.exitCode shouldBe 0 }
        bundle.classPath.head shouldBe work.toString
        bundle.classPath.exists(_.endsWith("greeter-1.0.0.jar")) shouldBe true
        bundle.classPath.exists(_.endsWith("core-1.0.0.jar")) shouldBe true
      }
    }

    it("makes source, -d and -classpath paths absolute and supplies the defaults") {
      // Paths are the platform's: `/`-rooted with `:`-separated class paths on POSIX,
      // drive-rooted with `\` and `;` on Windows.
      if (java.io.File.separatorChar == '/') {
        val cwd = Path.of("/work/dir")
        val args = DaemonClient.absolutize(Array("--warn", "off", "a.on", "sub/b.on"), cwd)
        args.toList shouldBe List("--warn", "off", "/work/dir/a.on", "/work/dir/sub/b.on", "-d", "/work/dir", "-classpath", "/work/dir")
        val explicit = DaemonClient.absolutize(Array("-d", "out", "-classpath", "lib/a.jar:/abs/b.jar", "x.on"), cwd)
        explicit.toList shouldBe List("-d", "/work/dir/out", "-classpath", "/work/dir/lib/a.jar:/abs/b.jar", "/work/dir/x.on")
      } else {
        val cwd = Path.of("C:\\work\\dir")
        val args = DaemonClient.absolutize(Array("--warn", "off", "a.on", "sub/b.on"), cwd)
        args.toList shouldBe List("--warn", "off", "C:\\work\\dir\\a.on", "C:\\work\\dir\\sub\\b.on", "-d", "C:\\work\\dir", "-classpath", "C:\\work\\dir")
        val explicit = DaemonClient.absolutize(Array("-d", "out", "-classpath", "lib/a.jar;D:\\abs\\b.jar;\\rooted\\c.jar", "x.on"), cwd)
        explicit.toList shouldBe List("-d", "C:\\work\\dir\\out", "-classpath", "C:\\work\\dir\\lib\\a.jar;D:\\abs\\b.jar;C:\\rooted\\c.jar", "C:\\work\\dir\\x.on")
      }
    }
  }
}
