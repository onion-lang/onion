package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilationOutcome, CompilerConfig, OnionCompiler, StreamInputSource}
import org.scalatest.funspec.AnyFunSpec

/** A literal top-level `val` read from a class keeps its value when another file is the entry point (#2811). */
class TopLevelValConstantSpec extends AnyFunSpec {
  private def runMain(files: (String, String)*): String = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(files.map { case (n, s) => new StreamInputSource(() => new StringReader(s), n) }) match {
      case CompileSucceeded(cs) =>
        val loader = new ClassLoader(getClass.getClassLoader) {
          override def findClass(n: String): Class[?] =
            cs.find(_.className == n).map(c => defineClass(n, c.content, 0, c.content.length)).getOrElse(super.findClass(n))
        }
        loader.loadClass("Main").getMethod("get").invoke(null).toString
      case other => fail(s"did not compile: $other")
    }
  }

  describe("a top-level val with a literal initializer") {
    it("reads its value from a class when the entry point is another file") {
      val out = runMain(
        "A.on" -> "val k = 5\nval s = \"hi\"\nclass K { public: static def get(): String = \"\" + k + s }\n",
        "B.on" -> "class Main { public: static def get(): String = K::get() }\n")
      assert(out == "5hi")
    }
  }
}
