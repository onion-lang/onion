package onion.compiler.tools

import onion.tools.Shell

/**
 * `onion.Net` and `onion.Server`, tested against each other.
 *
 * Onion could reach the network only as an HTTP client: there was no way to speak any
 * other protocol and no way to accept a connection at all. These two close that, and the
 * cheapest honest test of either is the other — a server answering a request that a raw
 * socket sent proves the whole path, including that an Onion lambda converts to
 * `Server.Handler` and that a handler's response actually reaches a client.
 *
 * Every server binds `localhost` on port 0: the OS picks a free port, `port()` reports it,
 * and nothing here is reachable from the rest of the network or collides with a developer's
 * running service.
 */
class NetServerSpec extends AbstractShellSpec {

  describe("Net.Conn") {
    it("readBytes sees the bytes a preceding readLine had buffered") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val l = Net::listen(0)
          |    val port = l.port()
          |    val t = new Thread(() -> {
          |      val c = l.accept()
          |      c.write("HEADER\nBODYBYTES-1234567890")
          |      c.close()
          |    })
          |    t.start()
          |    val c = Net::connect("127.0.0.1", port)
          |    val first = c.readLine()
          |    val rest = c.readBytes().length
          |    c.close()
          |    l.close()
          |    t.join()
          |    return first + ":" + rest
          |  }
          |}
          |""".stripMargin,
        "NetReadBytesAfterLine.on",
        Array()
      )
      assert(Shell.Success("HEADER:20") == result)
    }
  }

  describe("Server") {
    it("answers a request sent over a raw socket") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val server = Server::start("127.0.0.1", 0)
          |    server.handle("/hello", (req) -> Server::text("hi " + req.method()))
          |    val conn = Net::connect("localhost", server.port())
          |    conn.writeLine("GET /hello HTTP/1.0")
          |    conn.writeLine("Host: localhost")
          |    conn.writeLine("")
          |    val text = conn.readAll()
          |    conn.close()
          |    server.stop()
          |    if text.contains("200") && text.contains("hi GET") { return "ok" }
          |    return text
          |  }
          |}
          |""".stripMargin,
        "ServerRoundTrip.on",
        Array()
      )
      assert(Shell.Success("ok") == result)
    }

    it("reports the port the OS actually chose, which is what makes it testable") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val server = Server::start("127.0.0.1", 0)
          |    val port = server.port()
          |    server.stop()
          |    if port > 0 && port <= 65535 { return "bound" }
          |    return "port was " + port
          |  }
          |}
          |""".stripMargin,
        "ServerEphemeralPort.on",
        Array()
      )
      assert(Shell.Success("bound") == result)
    }

    it("falls back to handleAll, which is where select over the path belongs") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val server = Server::start("127.0.0.1", 0)
          |    server.handleAll((req) -> select req.path() {
          |      case "/health": Server::text("ok")
          |      else: Server::notFound()
          |    })
          |    val conn = Net::connect("localhost", server.port())
          |    conn.writeLine("GET /health HTTP/1.0")
          |    conn.writeLine("")
          |    val healthy = conn.readAll()
          |    conn.close()
          |
          |    val other = Net::connect("localhost", server.port())
          |    other.writeLine("GET /nope HTTP/1.0")
          |    other.writeLine("")
          |    val missing = other.readAll()
          |    other.close()
          |    server.stop()
          |
          |    if healthy.contains("ok") && missing.contains("404") { return "routed" }
          |    return healthy + "|" + missing
          |  }
          |}
          |""".stripMargin,
        "ServerHandleAll.on",
        Array()
      )
      assert(Shell.Success("routed") == result)
    }

    it("answers HEAD with the headers and no body, without a JDK warning (#2808)") {
      val records = new java.util.concurrent.CopyOnWriteArrayList[String]()
      val logger = java.util.logging.Logger.getLogger("com.sun.net.httpserver")
      val handler = new java.util.logging.Handler {
        override def publish(r: java.util.logging.LogRecord): Unit = records.add(r.getMessage)
        override def flush(): Unit = ()
        override def close(): Unit = ()
      }
      logger.addHandler(handler)
      try {
        val result = shell.run(
          """
            |class Test {
            |public:
            |  static def main(args: String[]): String {
            |    val server = Server::start("127.0.0.1", 0)
            |    server.handle("/hi", (req) -> Server::text("hello"))
            |    val conn = Net::connect("localhost", server.port())
            |    conn.writeLine("HEAD /hi HTTP/1.0")
            |    conn.writeLine("")
            |    val text = conn.readAll()
            |    conn.close()
            |    server.stop()
            |    return text
            |  }
            |}
            |""".stripMargin,
          "ServerHead.on",
          Array()
        )
        result match {
          case Shell.Success(text: String) =>
            assert(text.startsWith("HTTP/1.0 200") || text.startsWith("HTTP/1.1 200"))
            assert(text.toLowerCase.contains("content-length: 5"))
            assert(!text.contains("hello"))
          case other => fail(other.toString)
        }
        assert(records.isEmpty, records.toString)
      } finally logger.removeHandler(handler)
    }

    it("answers 500 instead of hanging when a handler throws") {
      // A handler that blows up must not take the server down or leave the client waiting
      // on a socket that never answers, which is the failure mode worth testing.
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val server = Server::start("127.0.0.1", 0)
          |    server.handle("/boom", (req) -> throw new RuntimeException("deliberate"))
          |    val conn = Net::connect("localhost", server.port())
          |    conn.writeLine("GET /boom HTTP/1.0")
          |    conn.writeLine("")
          |    val text = conn.readAll()
          |    conn.close()
          |    server.stop()
          |    if text.contains("500") { return "handled" }
          |    return text
          |  }
          |}
          |""".stripMargin,
        "ServerHandlerThrows.on",
        Array()
      )
      assert(Shell.Success("handled") == result)
    }

    it("reports a throwing handler in one line naming the request, not a raw JVM trace (#3516)") {
      val err = new java.io.ByteArrayOutputStream()
      val saved = System.err
      System.setErr(new java.io.PrintStream(err, true, "UTF-8"))
      val result =
        try shell.run(
          """
            |class Test {
            |public:
            |  static def main(args: String[]): String {
            |    val server = Server::start("localhost", 0)
            |    server.handle("/boom", (req) -> throw new RuntimeException("kaboom"))
            |    val r = Http::request("GET", "http://localhost:" + server.port() + "/boom?x=1")
            |      .timeoutSeconds(5).send()
            |    server.stop()
            |    return select r {
            |      case o is Result.Ok: "status " + o.value().status
            |      case e is Result.Err: "err " + e.error().kind()
            |    }
            |  }
            |}
            |""".stripMargin,
          "ServerHandlerReport.on",
          Array()
        )
        finally System.setErr(saved)
      assert(Shell.Success("status 500") == result)
      val text = err.toString("UTF-8")
      assert(text.contains("ServerHandlerReport.on:6: error in handler for GET /boom: RuntimeException: kaboom"), text)
      assert(text.contains("--stacktrace"), text)
      assert(!text.contains("jdk.httpserver"), text)
      assert(!text.contains("\tat "), text)
    }

    it("answers 500 instead of hanging when a handler throws an Error, not just a RuntimeException") {
      // dispatch() used to catch only RuntimeException, so a handler throwing a plain
      // Error (StackOverflowError, OutOfMemoryError, ...) left send() never called and
      // the client hanging until its own timeout (#2168). Use Http::request's own bounded
      // timeout rather than a raw socket read, so a regression fails fast instead of
      // hanging this test run.
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val server = Server::start("127.0.0.1", 0)
          |    server.handle("/boom", (req) -> throw new StackOverflowError())
          |    val r = Http::request("GET", "http://localhost:" + server.port() + "/boom")
          |      .timeoutSeconds(5).send()
          |    server.stop()
          |    return select r {
          |      case o is Result.Ok: "status " + o.value().status
          |      case e is Result.Err: "err " + e.error().kind()
          |    }
          |  }
          |}
          |""".stripMargin,
        "ServerHandlerThrowsError.on",
        Array()
      )
      assert(Shell.Success("status 500") == result)
    }

    it("starts its internal dispatcher thread as a daemon, so forgetting stop() doesn't hang the JVM") {
      // Server.start's own doc comment claims its daemon handler pool is why a script
      // that never calls stop() still exits. That is only half true: the JDK's built-in
      // HttpServer spawns its own internal "HTTP-Dispatcher" thread, independent of the
      // executor passed to setExecutor, and that thread is not a daemon unless the code
      // that calls HttpServer.start() was itself running on a daemon thread. Reproduce
      // that gap directly against the Java class, bypassing stop() on purpose.
      val server = onion.Server.start("localhost", 0)
      try {
        var group = Thread.currentThread().getThreadGroup
        while (group.getParent != null) group = group.getParent
        val buffer = new Array[Thread](group.activeCount() + 16)
        val n = group.enumerate(buffer, true)
        val dispatchers = buffer.take(n).filter(t => t != null && t.getName == "HTTP-Dispatcher")
        assert(dispatchers.nonEmpty, "expected to find the HttpServer's internal dispatcher thread while the server is running")
        assert(dispatchers.forall(_.isDaemon), "Server.start's internal HTTP-Dispatcher thread must be a daemon thread, or a script that forgets to call stop() hangs after main returns")
      } finally {
        server.stop()
      }
    }

    it("builds a response value without any socket, so a handler is testable alone") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val r = Server::json("{\"a\":1}").withStatus(201).withHeader("X-Test", "yes")
          |    return r.status() + ":" + r.body()
          |  }
          |}
          |""".stripMargin,
        "ServerResponseValue.on",
        Array()
      )
      assert(Shell.Success("201:{\"a\":1}") == result)
    }
  }

  describe("Net") {
    it("accepts a connection and talks to it") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val listener = Net::listen("localhost", 0, 4)
          |    val port = listener.port()
          |
          |    val server = Future::async(() -> {
          |      val peer = listener.accept()
          |      val line = peer.readLine()
          |      peer.writeLine("echo: " + line)
          |      peer.close()
          |      return "served"
          |    })
          |
          |    val client = Net::connect("localhost", port)
          |    client.writeLine("ping")
          |    val reply = client.readLine()
          |    client.close()
          |    server.await()
          |    listener.close()
          |    return reply
          |  }
          |}
          |""".stripMargin,
        "NetEcho.on",
        Array()
      )
      assert(Shell.Success("echo: ping") == result)
    }

    it("names the address in the failure when a connection is refused") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    // Bind and immediately release a port, so nothing is listening on it.
          |    val listener = Net::listen("localhost", 0, 1)
          |    val port = listener.port()
          |    listener.close()
          |    try {
          |      Net::connect("localhost", port, 500)
          |      return "unexpectedly connected"
          |    } catch e: Exception {
          |      if e.getMessage().contains("" + port) { return "named" }
          |      return e.getMessage()
          |    }
          |  }
          |}
          |""".stripMargin,
        "NetRefused.on",
        Array()
      )
      assert(Shell.Success("named") == result)
    }

    it("rejects a port outside the valid range before touching the network") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    try {
          |      Net::listen("localhost", 70000, 1)
          |      return "unexpectedly bound"
          |    } catch e: Exception {
          |      if e.getMessage().contains("70000") { return "rejected" }
          |      return e.getMessage()
          |    }
          |  }
          |}
          |""".stripMargin,
        "NetBadPort.on",
        Array()
      )
      assert(Shell.Success("rejected") == result)
    }
  }

  describe("printing a server or listener") {
    it("shows the bound address and port, not Class@hash") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val s = Server::start("127.0.0.1", 0)
          |    val l = Net::listen(0)
          |    val out = "" + s + "|" + l
          |    val ok = out == "Server on 127.0.0.1:" + s.port() + "|Listener on port " + l.port()
          |    s.stop()
          |    l.close()
          |    return if ok { "ok" } else { out }
          |  }
          |}
          |""".stripMargin,
        "ServerToString.on",
        Array()
      )
      assert(Shell.Success("ok") == result)
    }
  }
}
