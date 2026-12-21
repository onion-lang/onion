package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}
import onion.compiler.exceptions.ScriptException
import onion.tools.Shell

import java.io.StringReader
import java.lang.reflect.Modifier

/**
 * A `Map`'s methods, and a `List`'s `groupBy`/`countBy`, are written in Onion, in the
 * prelude (`src/main/onion/onion/prelude/Prelude.on`, `extension[K, V] Map[K, V]` and
 * `extension[T] List[T]`). They replaced the Java class `onion.Maps`, which is gone.
 *
 * The prelude's containers are registered ahead of `onion.Colls`, which still declares
 * `keys`/`mapValues` for a `Map` and `groupBy` for a `List`: the cases below that look at
 * a result's mutability or class pin what those calls returned before.
 */
class PreludeMapSpec extends AbstractShellSpec {
  private val MapContainer = "onion.prelude.Extension$Map_K_V"
  private val ListContainer = "onion.prelude.Extension$List_T"

  private def newConfig: CompilerConfig = CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def errorCodes(code: String): Seq[String] =
    new OnionCompiler(newConfig).compile(Seq(new StreamInputSource(() => new StringReader(code), "Test.on"))) match {
      case CompileFailed(errors) => errors.flatMap(_.errorCode)
      case _ => Seq()
    }

  private val Setup =
    """    val m: Map[String, Int] = ["b": 2, "a": 1, "c": 3]
      |    val n: Map[String, Int] = ["c": 30, "d": 4]
      |    val xs: List[String] = ["apple", "bob", "avocado", "cat", "bear"]
      |""".stripMargin

  /** Runs `body` as the body of a `main` that returns a String; `m`, `n` and `xs` are in scope. */
  private def program(body: String): String =
    s"""class Main {
       |public:
       |  static def main(args: String[]): String {
       |$Setup
       |$body
       |  }
       |}""".stripMargin

  private def eval(body: String): Shell.Result = shell.run(program(body), "PreludeMap.on", Array())

  /** "mutable" or "unmodifiable", by whether `statement` throws UnsupportedOperationException. */
  private def mutability(statement: String): String =
    s"""    try {
       |      $statement
       |      return "mutable"
       |    } catch e: UnsupportedOperationException {
       |      return "unmodifiable"
       |    }""".stripMargin

  /** The class and method names on the stack when the lambda in `call` throws. */
  private def framesWhenLambdaThrows(call: String): Seq[String] = {
    val thrown = intercept[ScriptException] { eval(s"""    return "" + $call""") }
    thrown.getCause.getStackTrace.toSeq.map(f => f.getClassName + "#" + f.getMethodName)
  }

  describe("reading a map") {
    it("getOrElse: the value, or the supplier's result when the key is absent") {
      assert(Shell.Success("1 7") == eval("""return "" + m.getOrElse("a") { 7 } + " " + m.getOrElse("z") { 7 }"""))
    }

    it("getOrElse calls the supplier only when the key is absent") {
      assert(Shell.Success("1 calls=0") == eval(
        """    var calls = 0
          |    val v = m.getOrElse("a", () -> { calls = calls + 1; return -1 })
          |    return "" + v + " calls=" + calls""".stripMargin))
    }

    it("getOrElse returns a present key's null value, not the supplier's") {
      assert(Shell.Success("null") == eval(
        """    val h: Map[String, String] = new HashMap[String, String]()
          |    h.put("k", null)
          |    return "" + h.getOrElse("k") { "fallback" }""".stripMargin))
    }

    it("keys: an unmodifiable list in iteration order") {
      assert(Shell.Success("[b, a, c]B") == eval(
        """    val ks: List[String] = m.keys()
          |    return "" + ks + ks[0].toUpperCase()""".stripMargin))
      assert(Shell.Success("unmodifiable") == eval(mutability("""m.keys().add("z")""")))
    }

    it("keys is a snapshot: a later put does not show") {
      assert(Shell.Success("[b, a, c]") == eval(
        """    val ks = m.keys()
          |    m["z"] = 26
          |    return "" + ks""".stripMargin))
    }

    it("count, anyEntry and allEntries take a key and a value") {
      assert(Shell.Success("2 true false true") == eval(
        """    val empty: Map[String, Int] = [:]
          |    return "" + m.count { k, v -> v > 1 } + " " + m.anyEntry { k, v -> k == "c" && v > 2 } + " " +
          |      m.allEntries { k, v -> v > 2 } + " " + empty.allEntries { k, v -> false }""".stripMargin))
    }
  }

  describe("transforming a map") {
    it("filter, filterKeys and filterValues keep the map's order, in a mutable LinkedHashMap") {
      assert(Shell.Success("{b=2, c=3}{b=2, c=3}{b=2, c=3}java.util.LinkedHashMap") == eval(
        """    val f: Map[String, Int] = m.filter { k, v -> v > 1 }
          |    return "" + f + m.filterKeys { k -> k != "a" } + m.filterValues { v -> v > 1 } + f.getClass().getName()""".stripMargin))
      assert(Shell.Success("mutable") == eval(mutability("""m.filter { k, v -> v > 1 }.put("z", 0)""")))
      assert(Shell.Success("mutable") == eval(mutability("""m.filterKeys { k -> k != "a" }.put("z", 0)""")))
      assert(Shell.Success("mutable") == eval(mutability("""m.filterValues { v -> v > 1 }.put("z", 0)""")))
    }

    it("mapValues: the same keys in the same order, unmodifiable") {
      assert(Shell.Success("{b=4, a=2, c=6}") == eval("""return "" + m.mapValues { v -> v * 2 }"""))
      assert(Shell.Success("unmodifiable") == eval(mutability("""m.mapValues((v: Int) -> v * 2).put("z", 0)""")))
    }

    it("mapValues changes the value type") {
      assert(Shell.Success("N2") == eval(
        """    val names: Map[String, String] = m.mapValues { v -> "n" + v }
          |    return names["b"].toUpperCase()""".stripMargin))
    }

    it("mapValues is the prelude's method, not onion.Colls's") {
      val frames = framesWhenLambdaThrows("""m.mapValues { v -> v / 0 }""")
      assert(frames.contains(MapContainer + "#mapValues"), frames.take(6).mkString(", "))
      assert(!frames.exists(_.startsWith("onion.Colls#")), frames.take(6).mkString(", "))
    }

    it("mapKeys: mutable; the later entry wins when two keys become equal") {
      assert(Shell.Success("{b!=2, a!=1, c!=3}{x=3}") == eval(
        """return "" + m.mapKeys { k -> k + "!" } + m.mapKeys { k -> "x" }"""))
      assert(Shell.Success("mutable") == eval(mutability("""m.mapKeys { k -> k + "!" }.put("z", 0)""")))
    }

    it("invert: keys and values swapped, typed by the value type; the later entry wins") {
      assert(Shell.Success("{2=b, 1=a, 3=c}a{1=y}") == eval(
        """    val inv: Map[Int, String] = m.invert()
          |    val same: Map[String, Int] = ["x": 1, "y": 1]
          |    return "" + inv + inv[1] + same.invert()""".stripMargin))
      assert(Shell.Success("mutable") == eval(mutability("""m.invert().put(9, "z")""")))
    }

    it("map and toList(f): one value per entry, in a mutable list") {
      assert(Shell.Success("[b=2, a=1, c=3][b=2, a=1, c=3]") == eval(
        """return "" + m.map { k, v -> k + "=" + v } + m.toList { k, v -> k + "=" + v }"""))
      assert(Shell.Success("mutable") == eval(mutability("""m.map { k, v -> k }.add("z")""")))
      assert(Shell.Success("mutable") == eval(mutability("""m.toList((k: String, v: Int) -> k).add("z")""")))
    }

    it("map infers the element type for further List calls") {
      assert(Shell.Success("60") == eval("""return "" + m.map { k, v -> v * 10 }.sum()"""))
    }

    it("map with a one-parameter lambda does not compile") {
      val codes = errorCodes(program("""    return "" + m.map { e -> e }"""))
      assert(codes.nonEmpty)
    }

    it("toList() without a function is still the list of entries") {
      assert(Shell.Success("[b=2, a=1, c=3]b") == eval(
        """    val es: List[Map.Entry[String, Int]] = m.toList
          |    return "" + es + es[0].getKey()""".stripMargin))
    }

    it("update: a mutable copy with one value replaced; unchanged when the key is absent") {
      assert(Shell.Success("{b=2, a=101, c=3}{b=2, a=1, c=3}{b=2, a=1, c=3}") == eval(
        """return "" + m.update("a") { v -> v + 100 } + m.update("zz") { v -> v + 100 } + m"""))
      assert(Shell.Success("mutable") == eval(mutability("""m.update("a", (v: Int) -> v + 1).put("z", 0)""")))
    }

    it("merge: the argument's value wins; the receiver's order first") {
      assert(Shell.Success("{b=2, a=1, c=30, d=4}{b=2, a=1, c=3}") == eval("""return "" + m.merge(n) + m"""))
      assert(Shell.Success("mutable") == eval(mutability("""m.merge(n).put("z", 0)""")))
    }

    it("mergeWith: a key in both gets combine(receiver's, argument's)") {
      assert(Shell.Success("{b=2, a=1, c=-27, d=4}") == eval("""return "" + m.mergeWith(n) { x, y -> x - y }"""))
      assert(Shell.Success("mutable") == eval(mutability("""m.mergeWith(n, (x: Int, y: Int) -> x + y).put("z", 0)""")))
    }

    it("filter and mapValues chain") {
      assert(Shell.Success("{b=20, c=30}") == eval(
        """return "" + m.filter((k: String, v: Int) -> v > 1).mapValues((v: Int) -> v * 10)"""))
    }
  }

  describe("grouping a list") {
    it("groupBy: keys in first-seen order, elements in list order") {
      assert(Shell.Success("{a=[apple, avocado], b=[bob, bear], c=[cat]}AVOCADO") == eval(
        """    val g: Map[String, List[String]] = xs.groupBy { w -> w.substring(0, 1) }
          |    return "" + g + g["a"][1].toUpperCase()""".stripMargin))
    }

    it("groupBy returns an unmodifiable map of unmodifiable lists") {
      assert(Shell.Success("unmodifiable") == eval(mutability("""xs.groupBy { w -> w.length() }.put(9, ["z"])""")))
      assert(Shell.Success("unmodifiable") == eval(mutability("""xs.groupBy { w -> w.length() }[3].add("z")""")))
    }

    it("groupBy is the prelude's method, not onion.Colls's") {
      val frames = framesWhenLambdaThrows("""xs.groupBy { w -> w.length() / 0 }""")
      assert(frames.contains(ListContainer + "#groupBy"), frames.take(6).mkString(", "))
      assert(!frames.exists(_.startsWith("onion.Colls#")), frames.take(6).mkString(", "))
    }

    it("countBy: a mutable frequency map in first-seen order") {
      assert(Shell.Success("{a=2, b=2, c=1}3") == eval(
        """    val c: Map[String, Int] = xs.countBy { w -> w.substring(0, 1) }
          |    return "" + c + (c["a"] + 1)""".stripMargin))
      assert(Shell.Success("mutable") == eval(mutability("""xs.countBy { w -> w }.put("z", 0)""")))
    }

    it("groupBy and countBy work on an array") {
      assert(Shell.Success("{3=[the, fox, the]}{the=2, fox=1}") == eval(
        """    val words = Strings::split("the fox the", " ")
          |    return "" + words.groupBy { w -> w.length() } + words.countBy { w -> w }""".stripMargin))
    }
  }

  describe("the JDK's own methods are not replaced") {
    it("getOrDefault is java.util.Map's") {
      assert(Shell.Success("1 9") == eval("""return "" + m.getOrDefault("a", 9) + " " + m.getOrDefault("z", 9)"""))
    }

    it("values is java.util.Map's: a live view, not a snapshot") {
      assert(Shell.Success("[2, 1, 3, 26]") == eval(
        """    val vs = m.values()
          |    m["z"] = 26
          |    return "" + vs""".stripMargin))
    }

    it("forEach is java.util.Map's") {
      assert(Shell.Success("6") == eval(
        """    var total = 0
          |    m.forEach((k: String, v: Int) -> { total = total + v })
          |    return "" + total""".stripMargin))
    }

    it("a three-argument merge is still java.util.Map's") {
      assert(Shell.Success("11") == eval(
        """    val h: Map[String, Int] = new HashMap[String, Int]()
          |    h.put("a", 1)
          |    h.merge("a", 10, (x: Int, y: Int) -> x + y)
          |    return "" + h["a"]""".stripMargin))
    }
  }

  describe("a null receiver") {
    it("throws NullPointerException instead of reading as an empty map") {
      val thrown = intercept[ScriptException] {
        shell.run(
          """class Main {
            |public:
            |  static def main(args: String[]): String {
            |    val maps: HashMap[String, Map[String, Int]] = new HashMap[String, Map[String, Int]]
            |    val m: Map[String, Int] = maps.get("missing") as Map[String, Int]
            |    return "" + m.filter { k, v -> v > 1 }
            |  }
            |}""".stripMargin, "PreludeMapNull.on", Array())
      }
      assert(thrown.getCause.isInstanceOf[NullPointerException])
    }
  }

  describe("onion.Maps") {
    it("is gone: a Maps:: call does not compile") {
      val codes = errorCodes(
        """class Main {
          |public:
          |  static def main(args: String[]): Int = onion.Maps::keys(["a": 1]).size()
          |}""".stripMargin)
      assert(codes.nonEmpty, "onion.Maps::keys still compiles")
      assert(getClass.getClassLoader.getResource("onion/Maps.class") == null, "onion.Maps is still on the classpath")
    }

    it("has a replacement for newMap: an empty map literal with a declared type") {
      assert(Shell.Success("{k=1}java.util.LinkedHashMap") == eval(
        """    val fresh: Map[String, Int] = [:]
          |    fresh["k"] = 1
          |    return "" + fresh + fresh.getClass().getName()""".stripMargin))
    }
  }

  describe("a program's own extension") {
    it("shadows the prelude's method of the same name") {
      val result = shell.run(
        """extension[K, V] Map[K, V] {
          |  def keys(): List[K] = []
          |}
          |extension[T] List[T] {
          |  def countBy[K](keyOf: T -> K): Int = this.size
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String = "" + ["a": 1].keys() + [1, 2].countBy { x -> x }
          |}""".stripMargin, "PreludeMapShadow.on", Array())
      assert(Shell.Success("[]2") == result)
    }
  }

  describe("the reference") {
    def read(p: String): String = java.nio.file.Files.readString(java.nio.file.Path.of(p))

    def section(doc: String, heading: String): String = {
      val lines = doc.linesIterator.toIndexedSeq
      val start = lines.indexWhere(_.trim == heading)
      assert(start >= 0, s"""could not find the "$heading" heading""")
      val rest = lines.drop(start + 1)
      val end = rest.indexWhere(l => l.startsWith("## ") || l.startsWith("---"))
      (if (end < 0) rest else rest.take(end)).mkString("\n")
    }

    def methodNames(container: String): Set[String] =
      Class.forName(container).getMethods
        .filter(m => Modifier.isStatic(m.getModifiers) && m.getDeclaringClass.getName == container)
        .map(_.getName).toSet

    it("finds the prelude's Map and List methods by reflection") {
      assert(methodNames(MapContainer).contains("mergeWith") && methodNames(MapContainer).contains("toList"))
      assert(methodNames(ListContainer) == Set("groupBy", "countBy"))
    }

    for ((path, heading) <- Seq(
      "docs/reference/stdlib.md" -> "## Map Methods",
      "docs/ja/reference/stdlib.md" -> "## Map のメソッド")) {
      it(s"$path documents every Map method as a call on the map, and groupBy/countBy on a list") {
        val doc = section(read(path), heading)
        val missing =
          (methodNames(MapContainer) ++ Set("getOrDefault", "values", "forEach")).filterNot(n => doc.contains(s"m.$n(")) ++
            methodNames(ListContainer).filterNot(n => doc.contains(s"xs.$n("))
        assert(missing.isEmpty, s"$path's \"$heading\" section is missing: ${missing.toSeq.sorted.mkString(", ")}")
        assert(!doc.contains("Maps::"), s"$path's \"$heading\" section still spells a call as Maps::")
      }
    }
  }
}
