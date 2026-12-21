package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader
import java.lang.reflect.Modifier as M

/**
 * `volatile` on a field reaches the class file. It was accepted and dropped, so a field
 * shared between threads was an ordinary one.
 */
class VolatileFieldSpec extends AbstractShellSpec {
  private def compiled(source: String): Map[String, Array[Byte]] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    val input = new StreamInputSource(() => new StringReader(source.stripMargin), "Volatile.on")
    new OnionCompiler(config).compile(Seq(input)) match {
      case CompileSucceeded(classes) => classes.map(c => c.className -> c.content).toMap
      case CompileFailed(errs) => fail(s"expected a clean compile, got: ${errs.map(_.message)}")
    }
  }

  describe("a volatile field") {
    it("is volatile in the class file, instance or static, in any section") {
      val classes = compiled(
        """class Shared {
          |  volatile var hits: Int
          |  static volatile var last: String?
          |  var plain: Int
          |public:
          |  volatile var open: Long
          |  def this { }
          |}
          |""")
      val loader = new ClassLoader(getClass.getClassLoader) {
        override def findClass(name: String): Class[?] = {
          val bytes = classes.getOrElse(name, throw new ClassNotFoundException(name))
          defineClass(name, bytes, 0, bytes.length)
        }
      }
      val shared = loader.loadClass("Shared")
      def isVolatile(field: String): Boolean = M.isVolatile(shared.getDeclaredField(field).getModifiers)
      assert(isVolatile("hits"))
      assert(isVolatile("last"))
      assert(isVolatile("open"))
      assert(!isVolatile("plain"))
    }
  }
}
