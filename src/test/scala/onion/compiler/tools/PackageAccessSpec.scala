package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import onion.tools.Shell
import java.io.StringReader
import java.nio.file.{Files, Path}
import javax.tools.ToolProvider

/**
 * Package access. An `internal` member is visible in its module only, whatever section it
 * is written in, and is package-private on the JVM; a Java member or class with no access
 * modifier is used from the module of the same name and from nowhere else.
 */
class PackageAccessSpec extends AbstractShellSpec {
  private def errorCodes(classpath: Seq[String], sources: (String, String)*): Seq[String] = {
    val config = new CompilerConfig("." +: classpath, null, "UTF-8", "", 10)
    val inputs = sources.map { case (name, src) => new StreamInputSource(() => new StringReader(src.stripMargin), name) }
    new OnionCompiler(config).compile(inputs) match {
      case CompileFailed(errs) => errs.flatMap(_.errorCode)
      case _ => Seq.empty
    }
  }

  private def compiled(sources: (String, String)*): Map[String, Array[Byte]] = {
    val config = new CompilerConfig(Seq("."), null, "UTF-8", "", 10)
    val inputs = sources.map { case (name, src) => new StreamInputSource(() => new StringReader(src.stripMargin), name) }
    new OnionCompiler(config).compile(inputs) match {
      case CompileSucceeded(classes) => classes.map(c => c.className -> c.content).toMap
      case CompileFailed(errs) => fail(s"expected a clean compile, got: ${errs.map(_.message)}")
    }
  }

  private val counter =
    """module pkg.a
      |class Counter {
      |  internal var hits: Int
      |public:
      |  def this { hits = 0 }
      |  internal def bump(): Int { hits += 1; return hits }
      |  internal static def start(): Int = 10
      |  def read(): Int = hits
      |}
      |"""

  describe("an internal member") {
    it("is used from another class of its module, also from a lambda") {
      val result = shell.run(
        """
          |class Counter {
          |  internal var hits: Int
          |public:
          |  def this { hits = 0 }
          |  internal def bump(): Int { hits += 1; return hits }
          |  internal static def start(): Int = 10
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val c = new Counter()
          |    c.bump()
          |    val again: () -> Int = () -> c.bump()
          |    c.hits = c.hits + again()
          |    return c.hits + Counter::start()
          |  }
          |}
        """.stripMargin, "InternalMember.on", Array())
      assert(Shell.Success(13) == result)
    }

    it("is used from another file of the same module") {
      assert(errorCodes(Nil,
        "a.on" -> counter,
        "b.on" ->
          """module pkg.a
            |class Same {
            |public:
            |  static def run(): Int { val c = new Counter(); return c.bump() + c.hits + Counter::start() }
            |}
            |""").isEmpty)
    }

    it("is not accessible from another module (E0013), in a public section too") {
      val codes = errorCodes(Nil,
        "a.on" -> counter,
        "b.on" ->
          """module pkg.b
            |import { pkg.a.Counter }
            |class Other {
            |public:
            |  static def viaMethod(): Int = new Counter().bump()
            |  static def viaStatic(): Int = Counter::start()
            |  static def viaPublic(): Int = new Counter().read()
            |}
            |""")
      assert(codes == Seq("E0013", "E0013"), s"got: $codes")
    }

    it("is package-private in the class file, and an internal class is too") {
      val classes = compiled(
        "a.on" ->
          """module pkg.a
            |internal class Hidden {
            |public:
            |  def this { }
            |  def open(): Int = 1
            |  internal def closed(): Int = 2
            |}
            |""")
      val loader = new ClassLoader(getClass.getClassLoader) {
        override def findClass(name: String): Class[?] = {
          val bytes = classes.getOrElse(name, throw new ClassNotFoundException(name))
          defineClass(name, bytes, 0, bytes.length)
        }
      }
      val hidden = loader.loadClass("pkg.a.Hidden")
      import java.lang.reflect.Modifier as M
      def isPackagePrivate(mods: Int): Boolean = !M.isPublic(mods) && !M.isProtected(mods) && !M.isPrivate(mods)
      assert(isPackagePrivate(hidden.getModifiers))
      assert(isPackagePrivate(hidden.getDeclaredMethod("closed").getModifiers))
      assert(M.isPublic(hidden.getDeclaredMethod("open").getModifiers))
    }
  }

  describe("an internal class") {
    it("is not named from another module (E0015)") {
      val codes = errorCodes(Nil,
        "a.on" -> "module pkg.a\ninternal class Hidden {\npublic:\n  def this { }\n}\n",
        "b.on" ->
          """module pkg.b
            |import { pkg.a.Hidden }
            |class Other {
            |public:
            |  static def make(): Object = new Hidden()
            |}
            |""")
      assert(codes.contains("E0015"), s"got: $codes")
    }
  }

  describe("a Java class or member with no access modifier") {
    it("is not used from another package (E0015, E0013)") {
      assert(errorCodes(Nil, "a.on" ->
        """import { java.lang.AbstractStringBuilder }
          |val b: AbstractStringBuilder = new StringBuilder()
          |""").contains("E0015"))
      assert(errorCodes(Nil, "b.on" ->
        """import { java.util.ArrayList }
          |val xs = new ArrayList[String]()
          |println(xs.elementData)
          |""").exists(c => c == "E0013" || c == "E0014"))
    }

    it("is used from the module of the same name") {
      val dir = Files.createTempDirectory("onion-package-access")
      try {
        val source = dir.resolve("jp/Hidden.java")
        Files.createDirectories(source.getParent)
        Files.writeString(source,
          """package jp;
            |class Hidden {
            |  static int count = 3;
            |  Hidden() { }
            |  static int twice(int n) { return n * 2; }
            |  int plus(int n) { return n + count; }
            |}
            |""".stripMargin)
        val javac = ToolProvider.getSystemJavaCompiler
        assert(javac.run(null, null, null, "-d", dir.toString, source.toString) == 0)
        val use =
          """class Use {
            |public:
            |  static def run(): Int = Hidden::twice(Hidden::count) + new Hidden().plus(1)
            |}
            |"""
        assert(errorCodes(Seq(dir.toString), "a.on" -> ("module jp\n" + use)).isEmpty)
        val elsewhere = errorCodes(Seq(dir.toString), "b.on" -> ("module other\nimport { jp.Hidden }\n" + use))
        assert(elsewhere.contains("E0015"), s"got: $elsewhere")
      } finally deleteRecursively(dir)
    }
  }

  private def deleteRecursively(dir: Path): Unit = {
    val stream = Files.walk(dir)
    try stream.sorted(java.util.Comparator.reverseOrder()).forEach(p => Files.deleteIfExists(p))
    finally stream.close()
  }
}
