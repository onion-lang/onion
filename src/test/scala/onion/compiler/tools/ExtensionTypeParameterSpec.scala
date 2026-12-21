package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}
import onion.compiler.typing.ExtensionMethodFallbackSupport
import onion.tools.Shell

import java.io.StringReader

/**
 * An `extension` block declares its own type parameters after the keyword:
 * `extension[K, V] Map[K, V] { ... }`. They are in scope for the receiver type and
 * for every method, and a call infers them from the receiver.
 *
 * The prelude (`src/main/onion/onion/prelude/Prelude.on`) is written with them and
 * is visible to every program without an import.
 */
class ExtensionTypeParameterSpec extends AbstractShellSpec {
  private def newConfig: CompilerConfig = CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def errorCodes(code: String): Seq[String] =
    new OnionCompiler(newConfig).compile(Seq(new StreamInputSource(() => new StringReader(code), "Test.on"))) match {
      case CompileFailed(errors) => errors.flatMap(_.errorCode)
      case _ => Seq()
    }

  private def run(body: String): Shell.Result =
    shell.run(
      s"""
         |$body
         |""".stripMargin, "ExtTypeParams.on", Array())

  describe("extension[T] List[T]") {
    it("returns the receiver's element type") {
      val result = run(
        """
          |extension[T] List[T] {
          |  def second(): T = this[1]
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String {
          |    val s: String = ["x", "y"].second()
          |    val n: Int = [10, 20].second()
          |    return s.toUpperCase() + (n + 1)
          |  }
          |}""".stripMargin)
      assert(Shell.Success("Y21") == result)
    }

    it("combines with a method's own type parameter") {
      val result = run(
        """
          |extension[T] List[T] {
          |  def pairWith[U](u: U): Map[T, U] {
          |    val m: Map[T, U] = [:]
          |    foreach x in this { m[x] = u }
          |    return m
          |  }
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String {
          |    val m: Map[Int, String] = [1, 2].pairWith("z")
          |    return m[2] + m.size
          |  }
          |}""".stripMargin)
      assert(Shell.Success("z2") == result)
    }

    it("honours a bound") {
      val result = run(
        """
          |extension[T extends Comparable[T]] List[T] {
          |  def biggest(): T {
          |    var b: T = this[0]
          |    foreach x in this { if x.compareTo(b) > 0 { b = x } }
          |    return b
          |  }
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String = ["b", "c", "a"].biggest()
          |}""".stripMargin)
      assert(Shell.Success("c") == result)
    }

    it("checks the body against the type parameter") {
      val codes = errorCodes(
        """
          |extension[T] List[T] {
          |  def bad(): Int = this[0]
          |}
          |""".stripMargin)
      assert(codes.contains("E0000"), s"expected E0000 in $codes")
    }

    it("is ambiguous beside a block for one instantiation, as a raw receiver is") {
      val codes = errorCodes(
        """
          |extension[T] List[T] { def tag(): String = "generic" }
          |extension List[Int] { def tag(): String = "int" }
          |class Main {
          |public:
          |  static def main(args: String[]): String = [1].tag()
          |}
          |""".stripMargin)
      assert(codes.contains("E0006"), s"expected E0006 in $codes")
    }
  }

  describe("extension[K, V] Map[K, V]") {
    it("infers both type parameters from the receiver") {
      val result = run(
        """
          |extension[K, V] Map[K, V] {
          |  def firstKey(): K? {
          |    foreach e in this.entrySet() { return e.getKey() }
          |    return null
          |  }
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String {
          |    val m: Map[String, Int] = ["a": 1]
          |    val k: String? = m.firstKey()
          |    return k ?: "none"
          |  }
          |}""".stripMargin)
      assert(Shell.Success("a") == result)
    }
  }

  describe("the prelude") {
    it("has one class per registered container") {
      ExtensionMethodFallbackSupport.PreludeExtensionContainers.foreach { name =>
        assert(getClass.getClassLoader.getResource(name.replace('.', '/') + ".class") != null, s"$name is not on the classpath")
      }
    }

    it("gives a range `step`") {
      val result = run(
        """
          |class Main {
          |public:
          |  static def main(args: String[]): String = "" + (0..<10).step(3) + (1..10).step(4)
          |}""".stripMargin)
      assert(Shell.Success("[0, 3, 6, 9][1, 5, 9]") == result)
    }

    it("gives a map `toList`, typed by the map's type arguments") {
      val result = run(
        """
          |class Main {
          |public:
          |  static def main(args: String[]): String {
          |    val m: Map[String, Int] = ["a": 1, "b": 2]
          |    val es: List[Map.Entry[String, Int]] = m.toList
          |    return es[1].getKey().toUpperCase() + es.size
          |  }
          |}""".stripMargin)
      assert(Shell.Success("B2") == result)
    }

    it("gives a primitive array `toList`, and leaves an object array's alone") {
      val result = run(
        """
          |class Main {
          |public:
          |  static def main(args: String[]): String {
          |    val a: Int[] = new Int[2]
          |    a[0] = 7
          |    val d: Double[] = new Double[1]
          |    val s: String[] = new String[1]
          |    s[0] = "x"
          |    val xs: List[Int] = a.toList
          |    return "" + xs + d.toList + s.toList
          |  }
          |}""".stripMargin)
      assert(Shell.Success("[7, 0][0.0][x]") == result)
    }

    it("is shadowed by a program's own extension of the same name") {
      val result = run(
        """
          |extension onion.Range {
          |  def step(n: Int): List[Int] = [n]
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String = "" + (0..<10).step(3)
          |}""".stripMargin)
      assert(Shell.Success("[3]") == result)
    }
  }
}
