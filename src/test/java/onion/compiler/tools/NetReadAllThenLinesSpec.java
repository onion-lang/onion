package onion.compiler.tools;

import org.junit.Test;

/** Bytes a timed-out `readAll` kept still split into lines for a later `readLine` (#3236). */
public class NetReadAllThenLinesSpec extends ShellTest {
    // Net.Conn.readLine after a timed-out readAll

    // keeps the line breaks of the saved bytes
    @Test public void test1KeepsTheLineBreaksOfTheSavedBytes() {
        var result = run("""

            class Test {
            public:
              static def main(args: String[]): String {
                val l = Net::listen(0)
                val port = l.port()
                val t = new Thread(() -> {
                  val s = l.accept()
                  s.write("a\\nb")
                  Thread::sleep(600L)
                  s.write("c\\nd")
                  s.close()
                })
                t.start()
                val c = Net::connect("127.0.0.1", port)
                c.timeout(200)
                val out = new ArrayList[String]
                try { out.add(c.readAll()) } catch e: RuntimeException { out.add("TIMEOUT") }
                c.timeout(0)
                out.add(c.readLine())
                out.add(c.readLine())
                out.add(c.readLine())
                c.close()
                l.close()
                t.join()
                return String::join(",", out)
              }
            }
            """, "NetReadAllThenLines.on");
        assertSuccess("TIMEOUT,a,bc,d", result);
    }
}
