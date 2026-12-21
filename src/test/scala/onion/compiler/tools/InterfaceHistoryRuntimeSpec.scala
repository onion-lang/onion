package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompilerConfig, ContractMode, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** An interface's `history` is enforced on its implementations under `--contracts runtime` (#2735). */
class InterfaceHistoryRuntimeSpec extends AnyFunSpec {
  private val src =
    """interface P {
      |  def x(): Int
      |  history x() >= old(x())
      |}
      |class Q conforms P {
      |  var v: Int
      |public:
      |  def this { v = 0 }
      |  def x(): Int = v
      |  def setX(k: Int): void { v = k }
      |}""".stripMargin

  describe("an interface history") {
    it("throws ContractViolation when an implementation breaks it, under --contracts runtime") {
      val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10).withContracts(ContractMode.Runtime)
      new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "Q.on"))) match {
        case CompileSucceeded(cs) =>
          val loader = new ClassLoader(getClass.getClassLoader) {
            override def findClass(n: String): Class[?] =
              cs.find(_.className == n).map(c => defineClass(n, c.content, 0, c.content.length)).getOrElse(super.findClass(n))
          }
          val q = loader.loadClass("Q").getConstructor().newInstance()
          val set = q.getClass.getMethod("setX", classOf[Int])
          try set.invoke(q, Int.box(7)) catch { case t: java.lang.reflect.InvocationTargetException => fail("first call: " + t.getCause + " " + t.getCause.getStackTrace.take(4).mkString(";")) }
          val e = intercept[java.lang.reflect.InvocationTargetException](set.invoke(q, Int.box(2)))
          assert(e.getCause.getClass.getName == "onion.ContractViolation", e.getCause)
        case other => fail(s"did not compile: $other")
      }
    }
  }
}
