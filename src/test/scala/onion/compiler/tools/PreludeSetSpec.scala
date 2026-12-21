package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, CompilationOutcome}
import onion.compiler.exceptions.ScriptException
import onion.tools.Shell

import java.io.StringReader
import java.lang.reflect.Modifier

/**
 * A `Set`'s methods are written in Onion, in the prelude
 * (`src/main/onion/onion/prelude/Prelude.on`, `extension[T] Set[T]`). They replaced the
 * Java class `onion.Sets`, which is gone.
 *
 * The prelude's container is registered ahead of `onion.Colls`, which
 * still declares `union`/`intersection`/`difference`/`toList`/`map` for a `Set`: the cases
 * below that look at a result's mutability or class pin what those calls returned before.
 */
class PreludeSetSpec extends AbstractShellSpec {
  private val Container = "onion.prelude.Extension$Set_T"

  private def newConfig: CompilerConfig = CompilerConfig(Seq("."), null, "UTF-8", "", 10)

  private def errorCodes(code: String): Seq[String] =
    new OnionCompiler(newConfig).compile(Seq(new StreamInputSource(() => new StringReader(code), "Test.on"))) match {
      case CompileFailed(errors) => errors.flatMap(_.errorCode)
      case _ => Seq()
    }

  private val Setup =
    """    val a: Set[Int] = new LinkedHashSet[Int]([1, 2, 3, 4])
      |    val b: Set[Int] = new LinkedHashSet[Int]([3, 4, 5, 6])
      |""".stripMargin

  /** Runs `body` as the body of a `main` that returns a String; `a` and `b` are in scope. */
  private def program(body: String): String =
    s"""class Main {
       |public:
       |  static def main(args: String[]): String {
       |$Setup
       |$body
       |  }
       |}""".stripMargin

  private def eval(body: String): Shell.Result = shell.run(program(body), "PreludeSet.on", Array())

  /** True if adding to the value of `expr` throws UnsupportedOperationException. */
  private def rejectsAdd(expr: String, element: String = "99"): String =
    s"""    try {
       |      $expr.add($element)
       |      return "mutable"
       |    } catch e: UnsupportedOperationException {
       |      return "unmodifiable"
       |    }""".stripMargin

  describe("set algebra") {
    it("union: every element of either set, the receiver's first") {
      assert(Shell.Success("[1, 2, 3, 4, 5, 6]") == eval("""return "" + a.union(b)"""))
    }

    it("union returns an unmodifiable set") {
      assert(Shell.Success("unmodifiable") == eval(rejectsAdd("a.union(b)")))
    }

    it("intersection: the elements in both, unmodifiable") {
      assert(Shell.Success("[3, 4]") == eval("""return "" + a.intersection(b)"""))
      assert(Shell.Success("unmodifiable") == eval(rejectsAdd("a.intersection(b)")))
    }

    it("difference: the receiver's elements that are not in the argument, unmodifiable") {
      assert(Shell.Success("[1, 2]") == eval("""return "" + a.difference(b)"""))
      assert(Shell.Success("unmodifiable") == eval(rejectsAdd("a.difference(b)")))
    }

    it("symmetricDifference: the elements in exactly one set, in a mutable set") {
      assert(Shell.Success("[1, 2, 5, 6]") == eval("""return "" + a.symmetricDifference(b)"""))
      assert(Shell.Success("mutable") == eval(rejectsAdd("a.symmetricDifference(b)")))
    }

    it("isSubsetOf") {
      assert(Shell.Success("true false true") == eval(
        """    val empty: Set[Int] = new HashSet[Int]()
          |    return "" + [1, 2].toSet.isSubsetOf(a) + " " + a.isSubsetOf(b) + " " + empty.isSubsetOf(a)""".stripMargin))
    }

    it("isSupersetOf") {
      assert(Shell.Success("true false true") == eval(
        """    val empty: Set[Int] = new HashSet[Int]()
          |    return "" + a.isSupersetOf([2, 3].toSet) + " " + a.isSupersetOf(b) + " " + a.isSupersetOf(empty)""".stripMargin))
    }

    it("isDisjoint") {
      assert(Shell.Success("true false true") == eval(
        """    val empty: Set[Int] = new HashSet[Int]()
          |    return "" + a.isDisjoint([9, 10].toSet) + " " + a.isDisjoint(b) + " " + a.isDisjoint(empty)""".stripMargin))
    }

    it("toList: an unmodifiable list in iteration order, typed by the element type") {
      assert(Shell.Success("[1, 2, 3, 4]5") == eval(
        """    val xs: List[Int] = a.toList
          |    return "" + xs + (xs[3] + 1)""".stripMargin))
      assert(Shell.Success("unmodifiable") == eval(rejectsAdd("a.toList()")))
    }
  }

  describe("functional operations") {
    it("map: the distinct results in first-seen order, in a mutable LinkedHashSet") {
      assert(Shell.Success("[10, 20, 30, 40][1, 0]java.util.LinkedHashSet") == eval(
        """    val halves: Set[Int] = a.map { x -> x % 2 }
          |    return "" + a.map((x: Int) -> x * 10) + halves + halves.getClass().getName()""".stripMargin))
    }

    it("map changes the element type") {
      assert(Shell.Success("N1N2N3N4") == eval(
        """    val names: Set[String] = a.map { x -> "n" + x }
          |    var out = ""
          |    foreach n in names { out = out + n.toUpperCase() }
          |    return out""".stripMargin))
    }

    it("filter: the accepted elements, in a mutable LinkedHashSet") {
      assert(Shell.Success("[3, 4]java.util.LinkedHashSet") == eval(
        """    val big: Set[Int] = a.filter { x -> x > 2 }
          |    return "" + big + big.getClass().getName()""".stripMargin))
    }

    it("filter and map chain") {
      assert(Shell.Success("[4, 6, 8]") == eval("""return "" + a.filter { x -> x > 1 }.map { x -> x * 2 }"""))
    }

    it("count") {
      assert(Shell.Success("2") == eval("""return "" + a.count { x -> x % 2 == 0 }"""))
    }

    it("any") {
      assert(Shell.Success("true false") == eval("""return "" + a.any { x -> x > 3 } + " " + a.any { x -> x > 4 }"""))
    }

    it("all, which is true for an empty set") {
      assert(Shell.Success("true false true") == eval(
        """    val empty: Set[Int] = new HashSet[Int]()
          |    return "" + a.all { x -> x > 0 } + " " + a.all { x -> x > 1 } + " " + empty.all { x -> false }""".stripMargin))
    }

    it("find: the first accepted element, or null") {
      assert(Shell.Success("3 null") == eval("""return "" + a.find { x -> x > 2 } + " " + a.find { x -> x > 9 }"""))
    }

    it("find: the result is nullable, so using it unchecked is E0070 (#3353)") {
      val codes = errorCodes(
        """val names: Set[String] = new java.util.HashSet[String](["ann", "bob"])
          |val f = names.find { n -> n.startsWith("z") }
          |println(f.length())""".stripMargin)
      assert(codes.contains("E0070"), s"got $codes")
    }

    it("find: a nullable result still works with ?:") {
      assert(Shell.Success("bob none") == eval(
        """    val names: Set[String] = new LinkedHashSet[String](["ann", "bob"])
          |    return (names.find { n -> n.startsWith("b") } ?: "none") + " " + (names.find { n -> n.startsWith("z") } ?: "none")""".stripMargin))
    }
  }

  describe("the JDK's own methods are not replaced") {
    it("containsAll is java.util.Set's") {
      assert(Shell.Success("true false") == eval("""return "" + a.containsAll([2, 3].toSet) + " " + a.containsAll(b)"""))
    }

    it("forEach is java.lang.Iterable's") {
      assert(Shell.Success("10") == eval(
        """    var total = 0
          |    a.forEach((x: Int) -> { total = total + x })
          |    return "" + total""".stripMargin))
    }
  }

  describe("a null receiver") {
    it("throws NullPointerException instead of reading as an empty set") {
      val thrown = intercept[ScriptException] {
        shell.run(
          """class Main {
            |public:
            |  static def main(args: String[]): String {
            |    val sets: HashMap[String, Set[Int]] = new HashMap[String, Set[Int]]
            |    val a: Set[Int] = sets.get("missing") as Set[Int]
            |    return "" + a.filter { x -> x > 1 }
            |  }
            |}""".stripMargin, "PreludeSetNull.on", Array())
      }
      assert(thrown.getCause.isInstanceOf[NullPointerException])
    }
  }

  describe("onion.Sets") {
    it("is gone: a Sets:: call does not compile") {
      val codes = errorCodes(
        """class Main {
          |public:
          |  static def main(args: String[]): Int = onion.Sets::of(1, 2).size()
          |}""".stripMargin)
      assert(codes.nonEmpty, "onion.Sets::of still compiles")
      assert(getClass.getClassLoader.getResource("onion/Sets.class") == null, "onion.Sets is still on the classpath")
    }

    it("has replacements for its three factories") {
      assert(Shell.Success("[1, 2, 3] 0 [1, 2, 3]") == eval(
        """    val made: Set[Int] = new TreeSet[Int](Set::of(3, 1, 2))
          |    val fresh: Set[Int] = new HashSet[Int]()
          |    return "" + made + " " + fresh.size + " " + [1, 1, 2, 3].toSet""".stripMargin))
    }
  }

  describe("a program's own extension") {
    it("shadows the prelude's method of the same name") {
      val result = shell.run(
        """extension[T] Set[T] {
          |  def union(other: Set[T]): Set[T] = other
          |}
          |class Main {
          |public:
          |  static def main(args: String[]): String = "" + [1].toSet.union([2].toSet)
          |}""".stripMargin, "PreludeSetShadow.on", Array())
      assert(Shell.Success("[2]") == result)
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

    lazy val methodNames: Set[String] =
      Class.forName(Container).getMethods
        .filter(m => Modifier.isStatic(m.getModifiers) && m.getDeclaringClass.getName == Container)
        .map(_.getName).toSet

    it("finds the prelude's Set methods by reflection") {
      assert(methodNames.contains("union") && methodNames.contains("find"), s"found only $methodNames")
    }

    for ((path, heading) <- Seq(
      "docs/reference/stdlib.md" -> "## Set Methods",
      "docs/ja/reference/stdlib.md" -> "## Set のメソッド")) {
      it(s"$path documents every Set method as a call on the set") {
        val doc = section(read(path), heading)
        val missing = (methodNames ++ Set("containsAll", "forEach")).filterNot(n => doc.contains(s"a.$n("))
        assert(missing.isEmpty, s"$path's \"$heading\" section is missing: ${missing.toSeq.sorted.mkString(", ")}")
      }
    }
  }
}
