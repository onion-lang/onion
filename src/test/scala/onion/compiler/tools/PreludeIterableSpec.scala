package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}
import onion.compiler.exceptions.ScriptException
import onion.tools.Shell

import java.io.StringReader
import java.lang.reflect.Modifier

/**
 * An `Iterable`'s methods (`map`, `filter`, `toList`, `foldl`, `exists`, `forAll`), a `Map`'s
 * `mapMap` and a `List`'s `sort()` are written in Onion, in the prelude
 * (`src/main/onion/onion/prelude/Prelude.on`). They replaced the Java class
 * `onion.Iterables`, which is gone.
 *
 * `onion.Iterables` also declared `map`/`filter`/`first`/`last`/`take`/`drop`/`reverse`/
 * `reduce` for a `List` and `sort(List, Comparator)`. A method call never reached those on a
 * value declared as a `List`: `onion.Colls`, or `java.util.List` itself, came first. They
 * were not ported, and "what a List call reaches" below pins the calls that stay.
 */
class PreludeIterableSpec extends AbstractShellSpec {
  private val IterableContainer = "onion.prelude.Extension$Iterable_T"
  private val SortContainer = "onion.prelude.Extension$List_C"

  private def newConfig: CompilerConfig = CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def errorCodes(code: String): Seq[String] =
    new OnionCompiler(newConfig).compile(Seq(new StreamInputSource(() => new StringReader(code), "Test.on"))) match {
      case CompileFailed(errors) => errors.flatMap(_.errorCode)
      case _ => Seq()
    }

  private val Setup =
    """    val r = 1..4
      |    val xs: List[Int] = [3, 1, 2]
      |    val al: ArrayList[Int] = new ArrayList[Int]([3, 1, 2])
      |    val set: Set[Int] = new LinkedHashSet[Int]([3, 1, 2])
      |    val hs: HashSet[Int] = new HashSet[Int]([1, 2, 3])
      |    val dq: ArrayDeque[Int] = new ArrayDeque[Int]([3, 1, 2])
      |    val m: Map[String, Int] = ["b": 2, "a": 1]
      |""".stripMargin

  /** `body` as the body of a `main` that returns a String, with the values above in scope. */
  private def program(body: String): String =
    s"""class Main {
       |public:
       |  static def main(args: String[]): String {
       |$Setup
       |$body
       |  }
       |}""".stripMargin

  private def eval(body: String): Shell.Result = shell.run(program(body), "PreludeIterable.on", Array())

  private def value(expr: String): Shell.Result = eval(s"""    return "" + $expr""")

  /** The value's class, then "mutable" or "unmodifiable" by whether `add(99)` is refused. */
  private def kind(expr: String): Shell.Result =
    eval(
      s"""    val made = $expr
         |    try {
         |      made.add(99)
         |      return made.getClass().getSimpleName() + " mutable"
         |    } catch e: UnsupportedOperationException {
         |      return made.getClass().getSimpleName() + " unmodifiable"
         |    }""".stripMargin)

  describe("on any Iterable") {
    it("map: f of each element, in order, in a new mutable ArrayList") {
      assert(Shell.Success("[2, 3, 4, 5]") == value("r.map { x -> x + 1 }"))
      assert(Shell.Success("[4, 2, 3]") == value("dq.map { x -> x + 1 }"))
      assert(Shell.Success("[3, 2]") == value("m.values().map { x -> x + 1 }"))
      assert(Shell.Success("ArrayList mutable") == kind("r.map { x -> x + 1 }"))
      assert(Shell.Success("ArrayList mutable") == kind("dq.map((x: Int) -> x + 1)"))
    }

    it("map changes the element type, and the result is a List") {
      assert(Shell.Success("2") == eval(
        """    val names: List[String] = r.map { x -> "n" + x }
          |    return "" + names[1].length()""".stripMargin))
    }

    it("filter: the accepted elements, in a new mutable ArrayList") {
      assert(Shell.Success("[2, 4]") == value("r.filter { x -> x % 2 == 0 }"))
      assert(Shell.Success("[3, 2]") == value("dq.filter((x: Int) -> x > 1)"))
      assert(Shell.Success("ArrayList mutable") == kind("r.filter { x -> x > 1 }"))
      assert(Shell.Success("ArrayList mutable") == kind("m.values().filter { x -> x > 1 }"))
    }

    it("toList: the elements in order, in a new mutable ArrayList") {
      assert(Shell.Success("[1, 2, 3, 4]") == value("r.toList()"))
      assert(Shell.Success("[3, 1, 2]") == value("dq.toList()"))
      assert(Shell.Success("ArrayList mutable") == kind("r.toList()"))
    }

    it("foldl: from the left, starting at the given value") {
      assert(Shell.Success("s1234") == value("""r.foldl("s") { acc, x -> acc + x }"""))
      assert(Shell.Success("312") == value("dq.foldl(0, (acc: Int, x: Int) -> acc * 10 + x)"))
      assert(Shell.Success("312") == value("set.foldl(0) { acc, x -> acc * 10 + x }"))
      assert(Shell.Success("312") == value("xs.foldl(0) { acc, x -> acc * 10 + x }"))
      assert(Shell.Success("7") == value("(1..<1).foldl(7) { acc, x -> acc + x }"))
    }

    it("foldl's result is typed by the start value") {
      assert(Shell.Success("11") == eval(
        """    val total: Int = r.foldl(0) { acc, x -> acc + x }
          |    return "" + (total + 1)""".stripMargin))
    }

    it("exists: true if one element is accepted, false for no elements") {
      assert(Shell.Success("true false false") == value(
        """r.exists { x -> x > 3 } + " " + set.exists { x -> x > 5 } + " " + (1..<1).exists { x -> true }"""))
      assert(Shell.Success("true") == value("xs.exists((x: Int) -> x == 2)"))
    }

    it("forAll: true if every element is accepted, true for no elements") {
      assert(Shell.Success("true false true") == value(
        """r.forAll { x -> x > 0 } + " " + set.forAll { x -> x > 1 } + " " + (1..<1).forAll { x -> false }"""))
      assert(Shell.Success("false") == value("xs.forAll((x: Int) -> x > 1)"))
    }

    it("exists and forAll stop at the element that decides") {
      assert(Shell.Success("true 1 false 1") == eval(
        """    var seen = 0
          |    val any = r.exists { x -> seen += 1; x == 1 }
          |    val first = seen
          |    seen = 0
          |    val all = r.forAll { x -> seen += 1; x > 1 }
          |    return "" + any + " " + first + " " + all + " " + seen""".stripMargin))
    }

    it("a predicate that returns null counts as false") {
      assert(Shell.Success("[] false false") == value(
        """r.filter { x -> null } + " " + r.exists { x -> null } + " " + r.forAll { x -> null }"""))
    }

    it("takes a function value as well as a lambda") {
      assert(Shell.Success("[3, 4] true") == eval(
        """    val big: Int -> Boolean = (x) -> x > 2
          |    return "" + r.filter(big) + " " + r.exists(big)""".stripMargin))
    }
  }

  describe("map, filter and toList by the receiver's declared type") {
    it("a List: map and filter are the List's own, unmodifiable") {
      assert(Shell.Success("[4, 2, 3]") == value("xs.map { x -> x + 1 }"))
      assert(Shell.Success("true") == eval(
        """    try {
          |      xs.map((x: Int) -> x * 2).add(8)
          |      return "false"
          |    } catch e: UnsupportedOperationException {
          |      return "true"
          |    }""".stripMargin))
      assert(Shell.Success("true") == eval(
        """    try {
          |      xs.filter { x -> x > 1 }.add(8)
          |      return "false"
          |    } catch e: UnsupportedOperationException {
          |      return "true"
          |    }""".stripMargin))
    }

    it("a List: toList is a mutable copy, not the list itself") {
      assert(Shell.Success("ArrayList mutable") == kind("xs.toList()"))
      assert(Shell.Success("true false [3, 1, 2]") == eval(
        """    val copy = xs.toList()
          |    copy.add(9)
          |    return "" + (copy != xs) + " " + (xs.toList() === xs) + " " + xs""".stripMargin))
    }

    it("an ArrayList or a LinkedList: map and filter give a mutable ArrayList") {
      assert(Shell.Success("ArrayList mutable") == kind("al.map { x -> x + 1 }"))
      assert(Shell.Success("ArrayList mutable") == kind("al.filter { x -> x > 1 }"))
      assert(Shell.Success("ArrayList mutable") == kind("new LinkedList[Int](xs).map { x -> x + 1 }"))
      assert(Shell.Success("[4, 2, 3] [3, 2]") == value("""al.map { x -> x + 1 } + " " + al.filter { x -> x > 1 }"""))
    }

    it("a Set: map, filter and toList are the Set's own") {
      assert(Shell.Success("LinkedHashSet mutable") == kind("set.map { x -> x + 1 }"))
      assert(Shell.Success("LinkedHashSet mutable") == kind("set.filter { x -> x > 1 }"))
      assert(Shell.Success("[3, 1, 2]") == value("set.toList()"))
      assert(Shell.Success("true") == eval(
        """    try {
          |      set.toList().add(8)
          |      return "false"
          |    } catch e: UnsupportedOperationException {
          |      return "true"
          |    }""".stripMargin))
    }

    it("a HashSet or a TreeSet: map and filter are the Set's own too") {
      assert(Shell.Success("LinkedHashSet mutable") == kind("hs.map { x -> x * 2 }"))
      assert(Shell.Success("LinkedHashSet mutable") == kind("hs.filter { x -> x > 1 }"))
      assert(Shell.Success("LinkedHashSet mutable") == kind("new TreeSet[Int](xs).map((x: Int) -> x * 2)"))
      assert(Shell.Success("[2, 3]") == eval(
        """    val kept: Set[Int] = new TreeSet[Int](xs).filter { x -> x > 1 }
          |    return "" + kept""".stripMargin))
    }
  }

  describe("a Map's mapMap") {
    it("makes a new mutable LinkedHashMap of f's entries, in the receiver's order") {
      assert(Shell.Success("{b!=4, a!=2}") == value("m.mapMap { e -> Colls::entry(e.getKey() + \"!\", e.getValue() * 2) }"))
      assert(Shell.Success("LinkedHashMap {b=2, a=1, z=26} {b=2, a=1}") == eval(
        """    val copy = m.mapMap { e -> e }
          |    copy.put("z", 26)
          |    return copy.getClass().getSimpleName() + " " + copy + " " + m""".stripMargin))
    }

    it("changes the key and value types; a later entry wins a shared key") {
      assert(Shell.Success("b") == eval(
        """    val swapped: Map[Int, String] = new TreeMap[String, Int](m).mapMap((e) -> Colls::entry(e.getValue(), e.getKey()))
          |    return swapped.get(2)""".stripMargin))
      assert(Shell.Success("{k=1}") == value("m.mapMap { e -> Colls::entry(\"k\", e.getValue()) }"))
    }
  }

  describe("a List's sort") {
    it("sort(): a sorted mutable copy in natural order; the receiver is unchanged") {
      assert(Shell.Success("[1, 2, 3] [3, 1, 2]") == value("""xs.sort() + " " + xs"""))
      assert(Shell.Success("ArrayList mutable") == kind("xs.sort()"))
      assert(Shell.Success("ArrayList mutable") == kind("al.sort()"))
      assert(Shell.Success("[a, b, c]") == value("""["b", "a", "c"].sort()"""))
    }

    it("sort() needs Comparable elements: a compile error otherwise") {
      val codes = errorCodes(program(
        """    val objs: List[Object] = [new Object()]
          |    return "" + objs.sort()""".stripMargin))
      assert(codes.contains("E0005"), s"expected E0005 in $codes")
    }

    it("sort(comparator) is java.util.List's own: in place, as a statement") {
      assert(Shell.Success("[3, 2, 1]") == eval(
        """    xs.sort((a, b) -> b - a)
          |    return "" + xs""".stripMargin))
    }

    it("sort(comparator) returns nothing, so using its value is E0000") {
      val codes = errorCodes(program(
        """    val ys = xs.sort((a, b) -> a - b)
          |    return "" + ys""".stripMargin))
      assert(codes.contains("E0000"), s"expected E0000 in $codes")
    }
  }

  describe("what a List call reaches, as before") {
    it("first and last are null on an empty list") {
      assert(Shell.Success("3 2 true") == eval(
        """    val none: List[Int] = []
          |    return "" + xs.first() + " " + xs.last() + " " + (none.first() == null && none.last() == null)""".stripMargin))
    }

    it("take and drop clamp, and return the list itself when nothing is cut") {
      assert(Shell.Success("[] [3, 1] [2] true true") == value(
        """xs.take(-1) + " " + xs.take(2) + " " + xs.drop(2) + " " + (xs.drop(-1) === xs) + " " + (xs.take(xs.size() + 1) === xs)"""))
    }

    it("reverse is unmodifiable") {
      assert(Shell.Success("[2, 1, 3] true") == eval(
        """    val back = xs.reverse()
          |    try {
          |      back.add(4)
          |      return "" + back + " false"
          |    } catch e: UnsupportedOperationException {
          |      return "" + back + " true"
          |    }""".stripMargin))
    }

    it("reduce(init, f) is typed by its start value") {
      assert(Shell.Success("7") == eval(
        """    val total: Int = xs.reduce(0, (acc, x) -> acc + x)
          |    return "" + (total + 1)""".stripMargin))
    }

    it("filter throws NullPointerException when the predicate returns null") {
      assert(Shell.Success("true") == eval(
        """    try {
          |      xs.filter { x -> null }
          |      return "false"
          |    } catch e: NullPointerException {
          |      return "true"
          |    }""".stripMargin))
    }
  }

  describe("a null receiver") {
    it("throws NullPointerException instead of reading as empty") {
      val thrown = intercept[ScriptException] {
        shell.run(
          """class Main {
            |public:
            |  static def main(args: String[]): String {
            |    val queues: HashMap[String, ArrayDeque[Int]] = new HashMap[String, ArrayDeque[Int]]
            |    val q: ArrayDeque[Int] = queues.get("missing") as ArrayDeque[Int]
            |    return "" + q.toList()
            |  }
            |}""".stripMargin, "PreludeIterableNull.on", Array())
      }
      assert(thrown.getCause.isInstanceOf[NullPointerException])
    }
  }

  describe("onion.Iterables") {
    it("is gone: an Iterables:: call does not compile") {
      val codes = errorCodes(program("""    return "" + onion.Iterables::toList(r)"""))
      assert(codes.nonEmpty, "onion.Iterables::toList still compiles")
      assert(getClass.getClassLoader.getResource("onion/Iterables.class") == null, "onion.Iterables is still on the classpath")
    }

    it("is no longer a default static import: a bare foldl, listOf or first does not resolve") {
      assert(errorCodes(program("""    return "" + foldl(xs, 0, (acc: Int, x: Int) -> acc + x)""")).nonEmpty)
      assert(errorCodes(program("""    return "" + listOf(1, 2)""")).nonEmpty)
      assert(errorCodes(program("""    return "" + first(xs)""")).nonEmpty)
    }

    it("has replacements for its two factories") {
      assert(Shell.Success("[3, 1, 4] [5]") == eval(
        """    val made = [3, 1, 4]
          |    val fresh: List[Int] = []
          |    fresh.add(5)
          |    return "" + made + " " + fresh""".stripMargin))
    }
  }

  describe("a program's own extension") {
    it("shadows the prelude's method of the same name") {
      val result = shell.run(
        """extension[T] Iterable[T] {
          |  def exists(p: T -> Boolean): Boolean = false
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String = "" + (1..3).exists { x -> x > 0 }
          |}""".stripMargin, "PreludeIterableShadow.on", Array())
      assert(Shell.Success("false") == result)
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

    it("finds the prelude's Iterable methods and the List's sort by reflection") {
      assert(methodNames(IterableContainer) == Set("toList", "map", "filter", "foldl", "exists", "forAll"))
      assert(methodNames(SortContainer) == Set("sort"))
    }

    for ((path, heading) <- Seq(
      "docs/reference/stdlib.md" -> "## Iterable Methods",
      "docs/ja/reference/stdlib.md" -> "## Iterable のメソッド")) {
      it(s"$path documents every Iterable method as a call on the value, and sort on a list") {
        val doc = section(read(path), heading)
        val missing =
          methodNames(IterableContainer).filterNot(n => doc.contains(s"r.$n(")) ++
            methodNames(SortContainer).filterNot(n => doc.contains(s"xs.$n("))
        assert(missing.isEmpty, s"$path's \"$heading\" section is missing: ${missing.toSeq.sorted.mkString(", ")}")
        assert(!doc.contains("Iterables::"), s"$path's \"$heading\" section still spells a call as Iterables::")
      }
    }
  }
}
