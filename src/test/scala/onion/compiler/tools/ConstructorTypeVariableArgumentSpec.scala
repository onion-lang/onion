package onion.compiler.tools

import onion.tools.Shell

/**
 * #2677: `new C[T](xs)` with `def this(xs: List[T])` inside a generic class read `T` through
 * its bound, so a `List[Number]` (or, with an unbounded `T`, a `List[String]`) passed the
 * constructor's argument check, and a `Double` later sat in a `List[Integer]`
 * (ClassCastException at the first read). A method call `f(xs)` already rejected it (#2676).
 */
class ConstructorTypeVariableArgumentSpec extends AbstractShellSpec {
  private def run(source: String): (Shell.Result, String) = {
    val buf = new java.io.ByteArrayOutputStream()
    val ps = new java.io.PrintStream(buf, true, "UTF-8")
    val (savedOut, savedErr) = (System.out, System.err)
    val result =
      try {
        System.setOut(ps); System.setErr(ps)
        Console.withOut(ps) { Console.withErr(ps) { shell.run(source, "None", Array()) } }
      } finally { System.setOut(savedOut); System.setErr(savedErr) }
    (result, new String(buf.toByteArray, "UTF-8"))
  }

  private val boundedC =
    """class C[T extends Number] {
      |public:
      |  val xs: List[T]
      |  def this(xs: List[T]) { this.xs = xs }
      |}
      |""".stripMargin

  describe("a constructor slot typed by a class type variable") {
    it("rejects a List[Number] for List[T] (T extends Number) at compile time") {
      val src = boundedC +
        """class D[T extends Number] {
          |public:
          |  def this {}
          |  def go(xs: List[Number]): C[T] = new C[T](xs)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val c: C[Integer] = new D[Integer]().go([1.5])
          |    val i: Integer = c.xs[0]
          |    return "ran " + i
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(!out.contains("ClassCastException") && !out.contains("cannot be cast"), out)
    }

    it("rejects a List[String] for List[T] with an unbounded T") {
      val src =
        """class Box[T] {
          |public:
          |  val xs: List[T]
          |  def this(xs: List[T], d: Int) { this.xs = xs }
          |}
          |class G[T] {
          |public:
          |  def this {}
          |  def go(xs: List[String]): Box[T] = new Box[T](xs, 1)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val b: Box[Integer] = new G[Integer]().go(["a"])
          |    val i: Integer = b.xs[0]
          |    return "ran " + i
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
    }

    it("takes the Object overload when only it fits, as Java does") {
      val src =
        """class C[T extends Number] {
          |public:
          |  var which: String = ""
          |  def this(xs: List[T]) { which = "list" }
          |  def this(o: Object) { which = "obj" }
          |}
          |class D[T extends Number] {
          |public:
          |  def this {}
          |  def go(xs: List[Number]): String = new C[T](xs).which
          |  def same(xs: List[T]): String = new C[T](xs).which
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val d = new D[Integer]()
          |    return d.go([1.5]) + "," + d.same([1])
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("obj,list"), out)
    }

    it("rejects a List[Number] passed by name (`xs = xs`)") {
      val src = boundedC +
        """class D[T extends Number] {
          |public:
          |  def this {}
          |  def go(xs: List[Number]): C[T] = new C[T](xs = xs)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val c: C[Integer] = new D[Integer]().go([1.5])
          |    val i: Integer = c.xs[0]
          |    return "ran " + i
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }

    it("rejects a List[Number] for a constructor that fills a default parameter") {
      val src =
        """class C[T extends Number] {
          |public:
          |  val xs: List[T]
          |  def this(xs: List[T], d: Int = 1) { this.xs = xs }
          |}
          |class D[T extends Number] {
          |public:
          |  def this {}
          |  def go(xs: List[Number]): C[T] = new C[T](xs)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val c: C[Integer] = new D[Integer]().go([1.5])
          |    val i: Integer = c.xs[0]
          |    return "ran " + i
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }

    it("still accepts a List[T] by name and through a default parameter") {
      val src =
        """class C[T extends Number] {
          |public:
          |  val xs: List[T]
          |  val d: Int
          |  def this(xs: List[T], d: Int = 1) { this.xs = xs; this.d = d }
          |}
          |class D[T extends Number] {
          |public:
          |  def this {}
          |  def named(xs: List[T]): C[T] = new C[T](xs = xs)
          |  def dflt(xs: List[T]): C[T] = new C[T](xs)
          |  def empty(): C[T] = new C[T](xs = [], d = 5)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val d = new D[Integer]()
          |    val a = d.named([7])
          |    val b = d.dflt([8, 9])
          |    val e = d.empty()
          |    return "" + a.xs[0] + a.d + b.xs.size + b.d + e.xs.size + e.d
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("712105"), out)
    }

    it("still accepts a List[T], an ArrayList[T] and concrete type arguments") {
      val src = "import { java.util.ArrayList }\n" + boundedC +
        """class D[T extends Number] {
          |public:
          |  def this {}
          |  def same(xs: List[T]): C[T] = new C[T](xs)
          |  def sub(xs: ArrayList[T]): C[T] = new C[T](xs)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val a = new D[Integer]().same([1, 2])
          |    val al = new ArrayList[Integer]()
          |    al.add(3)
          |    val b = new D[Integer]().sub(al)
          |    val c = new C[Integer]([4])
          |    return "" + a.xs.size + b.xs[0] + c.xs[0]
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("234"), out)
    }
  }

  // #2840: a primitive was left alone by the slot check, so `new Box[T](i)` with `i: Int`
  // boxed to an Integer into a `T` slot, and a `Box[String]` held it.
  describe("a primitive argument into a constructor slot typed by a class type variable") {
    val box =
      """class Box[T] {
        |public:
        |  val v: T?
        |  def this(v: T?) { this.v = v }
        |}
        |class Bare[T] {
        |public:
        |  val v: T
        |  def this(v: T) { this.v = v }
        |}
        |""".stripMargin

    it("rejects an Int into a bare T slot at compile time") {
      val src = box +
        """class G[T] {
          |public:
          |  def this {}
          |  def wrapInt(i: Int): Bare[T] = new Bare[T](i)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val s: String = new G[String]().wrapInt(3).v
          |    return "ran " + s
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(!out.contains("ClassCastException") && !out.contains("cannot be cast"), out)
    }

    it("rejects a Double literal into a T? slot at compile time") {
      val src = box +
        """class G[T] {
          |public:
          |  def this {}
          |  def wrap(): Box[T] = new Box[T](1.5)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val s: String? = new G[String]().wrap().v
          |    return "ran " + s
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(!out.contains("ClassCastException") && !out.contains("cannot be cast"), out)
    }

    it("still boxes a primitive into a concrete or inferred type argument") {
      val src = box +
        """class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val a = new Bare[Integer](3)
          |    val b = new Bare(4)
          |    val c: Box[Integer] = new Box[Integer](5)
          |    val d = new Box[Object](6)
          |    return "" + a.v + b.v + c.v + d.v
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("3456"), out)
    }

    val doors =
      """class Dflt[T] {
        |public:
        |  val v: T
        |  def this(v: T, d: Int = 1) { this.v = v }
        |}
        |class Va[T] {
        |public:
        |  val n: Int
        |  def this(vs: T...) { this.n = vs.length }
        |}
        |""".stripMargin

    Seq(
      "by name" -> "def make(i: Int): Dflt[T] = new Dflt[T](v = i)",
      "through a default parameter" -> "def make(i: Int): Dflt[T] = new Dflt[T](i)",
      "into a T... vararg" -> "def make(i: Int): Va[T] = new Va[T](i, i)"
    ).foreach { case (door, method) =>
      it(s"rejects an Int into a T slot $door") {
        val src = doors +
          s"""class G[T] {
             |public:
             |  def this {}
             |  $method
             |}
             |class Test {
             |public:
             |  static def main(args: String[]): String {
             |    val g = new G[String]().make(3)
             |    return "ran"
             |  }
             |}
             |""".stripMargin
        val (result, out) = run(src)
        assert(result == Shell.Failure(-1), out)
      }
    }

    it("still accepts a T by name, through a default and into a vararg, and an Int by name into Dflt[Integer]") {
      val src = doors +
        """class G[T] {
          |public:
          |  def this {}
          |  def a(t: T): Dflt[T] = new Dflt[T](v = t)
          |  def b(t: T): Dflt[T] = new Dflt[T](t)
          |  def c(t: T): Va[T] = new Va[T](t, t)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val g = new G[String]()
          |    val r = new Dflt[Integer](v = 7)
          |    val w = new Va[Integer](1, 2, 3)
          |    return g.a("x").v + g.b("y").v + g.c("z").n + r.v + w.n
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("xy273"), out)
    }
  }

  describe("a superclass constructor slot typed by a type variable (#2840)") {
    def failing(name: String, parent: String, sub: String): Unit =
      it(name) {
        val src = parent + sub +
          """class Test {
            |public:
            |  static def main(args: String[]): String { return "ran" }
            |}
            |""".stripMargin
        val (result, out) = run(src)
        assert(result == Shell.Failure(-1), out)
        assert(out.contains("E0021"), out)
      }

    failing("rejects a List[Number] for extends C[T](ys) with T extends Number", boundedC,
      """class S[T extends Number](ys: List[Number]) extends C[T](ys)
        |""".stripMargin)

    failing("rejects a primitive for extends Box[T](i) with an unbounded T",
      """class Box[T] {
        |public:
        |  val v: T
        |  def this(v: T) { this.v = v }
        |}
        |""".stripMargin,
      """class S[T](i: Int) extends Box[T](i)
        |""".stripMargin)

    it("still accepts the parent's own T and concrete type arguments") {
      val src =
        """class Box[T] {
          |public:
          |  val v: T
          |  def this(v: T) { this.v = v }
          |}
          |class Same[T](t: T) extends Box[T](t)
          |class IntBox(i: Int) extends Box[Int](i)
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + new Same[String]("a").v + new IntBox(7).v
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("a7"), out)
    }
 
    it("accepts a zero-argument generic call as a super argument, as new does") {
      val src =
        """import { java.util.* }
          |class C[T] {
          |public:
          |  val xs: List[T]
          |  def this(xs: List[T]) { this.xs = xs }
          |}
          |class E1[T] extends C[T](Collections::emptyList())
          |class E2[T] extends C[T](List::of())
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + new E1[String]().xs + new E2[Int]().xs
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("[][]"), out)
    }

    it("accepts a generic call as a super argument when the parent has another constructor of that arity") {
      val src =
        """import { java.util.* }
          |class C[T] {
          |public:
          |  val xs: List[T]
          |  def this(xs: List[T]) { this.xs = xs }
          |  def this(n: Int) { this.xs = new ArrayList[T]() }
          |}
          |class E[T] extends C[T](Collections::emptyList())
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + new E[String]().xs + new C[String](3).xs
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("[][]"), out)
    }

    it("still rejects a List[Number] into a List[T] slot when the parent has another constructor of that arity") {
      val src =
        """import { java.util.* }
          |class C[T] {
          |public:
          |  val xs: List[T]
          |  def this(xs: List[T]) { this.xs = xs }
          |  def this(n: Int) { this.xs = new ArrayList[T]() }
          |}
          |class E[T] extends C[T](new ArrayList[Number]())
          |class Test {
          |public:
          |  static def main(args: String[]): String { return "ran" }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }

    it("keeps a JDK collection parent's Collection<? extends E> constructor reachable from extends") {
      val src =
        """import { java.util.* }
          |class N1[T] extends ArrayList[T](List::of())
          |class N2[T] extends ArrayList[T](Collections::emptyList())
          |class H[T] extends HashSet[T](Collections::emptySet())
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + new N1[String]() + new N2[String]() + new H[String]()
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("[][][]"), out)
    }

    it("still rejects a List[Number] argument written as a generic call result") {
      val src =
        """import { java.util.* }
          |class C[T extends Number] {
          |public:
          |  val xs: List[T]
          |  def this(xs: List[T]) { this.xs = xs }
          |}
          |class S[T extends Number](ys: List[Number]) extends C[T](ys)
          |class Test {
          |public:
          |  static def main(args: String[]): String { return "ran" }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }
    it("accepts a lambda super argument into a slot that mentions T, as new does (#3003 panel)") {
      val src =
        """import { java.util.* }
          |class Lazy[T] {
          |public:
          |  val f: () -> T
          |  def this(f: () -> T) { this.f = f }
          |}
          |class Empty[T] extends Lazy[T?](() -> null)
          |class Lst[T] extends Lazy[List[T]](() -> [])
          |class Mp[T] extends Lazy[Map[String, T]](() -> [:])
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + new Empty[String]().f.call() + new Lst[String]().f.call() + new Mp[Int]().f.call()
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("null[]{}"), out)
    }

    it("keeps main's choice when two parent constructors would fit a retyped argument (#3003 panel)") {
      val src =
        """import { java.util.* }
          |class C[T] {
          |public:
          |  val xs: Collection[T]
          |  def this(xs: List[T]) { this.xs = xs }
          |  def this(xs: Collection[T]) { this.xs = xs }
          |}
          |class E[T] extends C[T](Collections::emptyList())
          |class Test {
          |public:
          |  static def main(args: String[]): String { return "OUT " + new E[String]().xs }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("OUT []"), out)
    }

    it("still rejects a List[Number] into a List[T] slot when a second constructor takes Collection[T]") {
      val src =
        """import { java.util.* }
          |class C[T extends Number] {
          |public:
          |  val xs: Collection[T]
          |  def this(xs: List[T]) { this.xs = xs }
          |  def this(xs: Collection[T]) { this.xs = xs }
          |}
          |class S[T extends Number](ys: List[Number]) extends C[T](ys)
          |class Test {
          |public:
          |  static def main(args: String[]): String { return "ran" }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }
  }

  // #3016: a slot made concrete by the parent's type arguments (`extends C[Integer](..)`)
  // was matched by erasure only, so a List[Double] reached a List[Integer] field and threw
  // a ClassCastException at the first read. `new C[Integer]([1.5])` was already E0021.
  describe("a superclass constructor slot made concrete by the parent's type arguments (#3016)") {
    val listC =
      """import { java.util.* }
        |class C[T] {
        |public:
        |  val xs: List[T]
        |  def this(xs: List[T]) { this.xs = xs }
        |}
        |""".stripMargin

    it("rejects a List[Double] literal for List[Integer] at compile time") {
      val src = listC +
        """class S extends C[Integer]([1.5])
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val n: Integer = new S().xs[0]
          |    return "ran " + n
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
      assert(!out.contains("cannot be cast"), out)
    }

    it("rejects a List[Number] variable for List[String]") {
      val src = listC +
        """class S(ys: List[Number]) extends C[String](ys)
          |class Test {
          |public:
          |  static def main(args: String[]): String { return "ran" }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }

    it("still accepts arguments that fit the concrete slot") {
      val src = listC +
        """class A extends C[Integer]([1, 2])
          |class B extends C[Number]([1.5])
          |class E extends C[String](Collections::emptyList())
          |class F extends C[String]([])
          |class G extends C[Integer?]([3, null])
          |class H(ys: List[String]) extends C[String](ys)
          |class J extends ArrayList[String](List::of("j"))
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    return "" + new A().xs + new B().xs + new E().xs + new F().xs + new G().xs + new H(["h"]).xs + new J()
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("[1, 2][1.5][][][3, null][h][j]"), out)
    }
  }

  // #3171: a Java wildcard slot (`ArrayList(Collection<? extends E>)`) was matched by erasure
  // only, so `extends ArrayList[String](List::of(1, 2))` compiled and threw a
  // ClassCastException at the first read. `new ArrayList[String](List::of(1, 2))` was E0021.
  describe("a Java wildcard slot of a superclass constructor (#3171)") {
    def rejected(header: String): Unit = {
      val src =
        s"""import { java.util.* }
           |$header
           |class Test {
           |public:
           |  static def main(args: String[]): String = "ran"
           |}
           |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
    }

    it("rejects a List[Int] for ArrayList[String]") {
      val src =
        """import { java.util.* }
          |class S extends ArrayList[String](List::of(1, 2)) {
          |public:
          |  def first(): String = get(0)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String = new S().first()
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Failure(-1), out)
      assert(out.contains("E0021"), out)
      assert(!out.contains("cannot be cast"), out)
    }

    it("rejects a List[Object] variable, a Map of the wrong value type, a nested factory and an Int literal") {
      rejected("val zs: List[Object] = [\"q\"]\nclass B extends ArrayList[String](zs) {}")
      rejected("class B extends HashMap[String, Int](Map::of(\"a\", \"b\")) {}")
      rejected("class B extends ArrayList[String](Collections::unmodifiableList(List::of(1))) {}")
      rejected("class B extends ArrayList[String]([1, 2]) {}")
    }

    it("still accepts empty factories, empty and matching literals, and matching variables") {
      val src =
        """import { java.util.* }
          |class A1 extends ArrayList[String](List::of()) {}
          |class A2 extends ArrayList[String](Collections::emptyList()) {}
          |class A3 extends ArrayList[String]([]) {}
          |class A4 extends ArrayList[String](["x"]) {}
          |class A5 extends ArrayList[Number](List::of(1, 2)) {}
          |class A6(ys: List[String]) extends ArrayList[String](ys) {}
          |class A7 extends HashMap[String, Int](Map::of("a", 1)) {}
          |class A8[T] extends ArrayList[T](List::of()) {}
          |class A9 extends TreeSet[String](List::of("b", "a")) {}
          |class Test {
          |public:
          |  static def main(args: String[]): String =
          |    "" + new A1().size() + new A2().size() + new A3().size() + new A4().size() +
          |      new A5().size() + new A6(["q"]).size() + new A7().get("a") + new A8[String]().size() +
          |      new A9().first()
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("00012110a"), out)
    }

    it("lets a list literal take its element type from a Collection or Iterable target") {
      val src =
        """import { java.util.* }
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val it: Iterable[Object] = ["a"]
          |    val c: Collection[Int?] = [1, null]
          |    val e: Iterable[String] = []
          |    return "" + it.iterator().next() + c.size() + e.iterator().hasNext()
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("a2false"), out)
    }

    it("lets `new ArrayList[String]([])` take an empty literal like `extends` does (#3312)") {
      val src =
        """import { java.util.* }
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val a = new ArrayList[String]([])
          |    val b = new ArrayList[String](["x", "y"])
          |    val m = new HashMap[String, Int]([:])
          |    return "" + a.size() + b.size() + m.size()
          |  }
          |}
          |""".stripMargin
      val (result, out) = run(src)
      assert(result == Shell.Success("020"), out)
    }
  }
}
