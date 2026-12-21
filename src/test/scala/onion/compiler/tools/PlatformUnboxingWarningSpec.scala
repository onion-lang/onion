package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{CompilerConfig, OnionCompiler, StreamInputSource, WarningLevel}
import org.scalatest.funspec.AnyFunSpec

import java.io.StringReader

/**
 * Tests for W0015 (issue #318): a boxed platform value (e.g. Json::getInt's
 * Integer, null when the key is missing) implicitly unboxed to a non-null
 * primitive warns, since the unboxing throws a raw NullPointerException at
 * runtime rather than surfacing the absence.
 */
class PlatformUnboxingWarningSpec extends AnyFunSpec {

  private def compileWarnings(source: String, level: WarningLevel = WarningLevel.On) = {
    val config = CompilerConfig(Seq("."), null, "UTF-8", "", 10).withWarningLevel(level)
    new OnionCompiler(config)
      .compileDetailed(Seq(new StreamInputSource(() => new StringReader(source), "W.on")))
  }

  describe("W0015 platform unboxing") {
    it("warns when Json::getInt (boxed Integer) is assigned to a non-null Int") {
      val result = compileWarnings(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val obj = Json::parse("{}")
          |    val n: Int = Json::getInt(obj, "missing")
          |    return n
          |  }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("does not warn when the boxed value is the left operand of ?: with a non-null fallback") {
      val result = compileWarnings(
        """
          |def g(x: Int?): Int = x ?: 0
          |def f(s: String?): Int = s?.length ?: -1
          |println(g(null))
          |println(f("abc"))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("does not warn when directly calling a FunctionN value whose return type is a non-nullable primitive") {
      // f's static type is onion.Function1[Integer, Integer] (Int boxed, not
      // Int?): every implementation must autobox a genuine Int on return, so
      // the result of calling it can never actually be null, unlike
      // Colls::fold's truly generic, call-site-bound type variable R.
      val result = compileWarnings(
        """
          |val f: Int -> Int = (x) -> x * 2
          |val r: Int = f(3)
          |val isEven: Int -> Boolean = (x) -> x % 2 == 0
          |val b: Boolean = isEven(4)
          |def apply2(g: (Int, Int) -> Int, y: Int): Int = g(y, y)
          |println(r)
          |println(b)
          |println(apply2((x, y) -> x + y, 5))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("does not warn when an Onion-typed List[Int]/Option[Int]/Result[Int, E] yields its non-null Int (#3071)") {
      val result = compileWarnings(
        """
          |import { onion.Option; onion.Result; }
          |val xs: List[Int] = [1, 2]
          |val d: Int = xs[0]
          |val o: Option[Int] = Option::some(1)
          |val c: Int = o.get()
          |val r: Result[Int, String] = Result::ok(20)
          |val a: Int = r.getOrElse(0)
          |println(d + c + a)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns for a Map lookup and for a nullable type argument (#3071)") {
      val result = compileWarnings(
        """
          |val m: Map[String, Int] = ["a": 1]
          |val v: Int = m["a"]
          |val ys: List[Int?] = [1, null]
          |val w: Int = ys[0]!!
          |println(v + w)
          |""".stripMargin)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length >= 1, s"expected W0015 for the Map lookup, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("still warns for a Java read that returns null to mean nothing is there (#3071)") {
      // Only the allowlisted reads (List.get, Iterator.next, Map.Entry, Option,
      // Result) are non-null by their type argument; these return null by
      // contract, so their type variable stays a platform type.
      val cases = Seq(
        "val q: ArrayDeque[Int] = new ArrayDeque[Int]()\nval x: Int = q.poll()",
        "val q: Deque[Int] = new ArrayDeque[Int]()\nval x: Int = q.peekFirst()",
        "val t: TreeSet[Int] = new TreeSet[Int]()\nval x: Int = t.floor(5)",
        "val a: AtomicReference[Int] = new AtomicReference[Int]()\nval x: Int = a.get()",
        "val l: ThreadLocal[Int] = new ThreadLocal[Int]()\nval x: Int = l.get()",
        "val d: Dictionary[String, Int] = new Hashtable[String, Int]()\nval x: Int = d.get(\"a\")"
      )
      cases.foreach { body =>
        val result = compileWarnings(
          s"import { java.util.*; java.util.concurrent.atomic.AtomicReference; }\n$body\nprintln(x)\n")
        assert(!result.hasErrors, s"unexpected errors for: $body")
        val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
        assert(w15.length == 1, s"expected 1 W0015 for: $body, got: ${result.diagnostics.warnings.map(_.message)}")
      }
    }

    it("does not warn for Iterator.next or a Map entry's value with a non-null type argument (#3071)") {
      val result = compileWarnings(
        """
          |import { java.util.*; }
          |val xs: List[Int] = [1, 2]
          |val it: Iterator[Int] = xs.iterator()
          |val a: Int = it.next()
          |val m: Map[String, Int] = ["a": 1]
          |val e: Map.Entry[String, Int] = m.entrySet().iterator().next()
          |val b: Int = e.getValue()
          |val al: ArrayList[Int] = new ArrayList[Int]()
          |al.add(3)
          |val c: Int = al.get(0)
          |println(a + b + c)
          |""".stripMargin)
      assert(!result.hasErrors, s"${result.diagnostics}")
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("does not warn for the defaulted accessor (already primitive)") {
      val result = compileWarnings(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val obj = Json::parse("{}")
          |    val n: Int = Json::getIntOr(obj, "missing", 0)
          |    return n
          |  }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      assert(result.diagnostics.warnings.filter(_.category.code == "W0015").isEmpty)
    }

    it("does not warn for sum/max/min of a list or range Onion made (#3633)") {
      val result = compileWarnings(
        """
          |val t: Int = [1, 2, 3].sum()
          |val xs = [1, 2, 3]
          |val m: Int = xs.max()
          |val n: Int = xs.min()
          |val d: Double = [1.5, 2.5].sum()
          |val r: Int = (1..10).sum()
          |println(t + m + n + d + r)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns for max of a Java-made list, which may hold null (#3633)") {
      val result = compileWarnings(
        """
          |import { java.util.Arrays }
          |val ys: List[Int] = Arrays::asList(3, 1)
          |val a: Int = ys.max()
          |println(a)
          |""".stripMargin)
      assert(!result.hasErrors)
      assert(result.diagnostics.warnings.exists(_.category.code == "W0015"))
    }

    it("does not warn for List::fold's accumulator when every argument is a non-null Int (#3209)") {
      // onion.Colls::fold<T, R> returns the type variable R, but R is seeded by
      // the literal `0`, so the running total is never null.
      val result = compileWarnings(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val xs: List[Int] = [1, 2, 3]
          |    val total: Int = xs.fold(0) { a, b -> a + b }
          |    return total
          |  }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("does not warn for List::reduce's 3-arg accumulator seeded by a non-null Int (#3209)") {
      val result = compileWarnings(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val xs: List[Int] = [1, 2, 3]
          |    val total: Int = xs.reduce(0, (acc, x) -> acc + x)
          |    return total
          |  }
          |}
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("does not warn when Lock.withLock's lambda returns a non-null primitive (#3512)") {
      val result = compileWarnings(
        """
          |val lock = Concurrent::lock()
          |val n: Int = lock.withLock { 42 }
          |val m: Int = lock.withLock { if n > 1 { n + 1 } else { 0 } }
          |println(n + m)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when Lock.withLock's lambda returns a platform value (#3512)") {
      val result = compileWarnings(
        """
          |val lock = Concurrent::lock()
          |val m: java.util.Map[String, Integer] = new java.util.HashMap[String, Integer]()
          |val n: Int = lock.withLock { m.get("missing") }
          |println(n)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("does not warn when Timing::measure's lambda returns a non-null primitive (#3570)") {
      val result = compileWarnings(
        """
          |def f(n: Int): Int = n + 1
          |val b: Int = Timing::measure { 42 }
          |val d: Int = Timing::measure("x") { f(1) }
          |println(b + d)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when Timing::measure's lambda returns a platform value (#3570)") {
      val result = compileWarnings(
        """
          |val m: java.util.Map[String, Integer] = new java.util.HashMap[String, Integer]()
          |val n: Int = Timing::measure("x") { m.get("missing") }
          |println(n)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("does not warn when Timing::measure nests another exempt call (#3587)") {
      val result = compileWarnings(
        """
          |val c: Int = Timing::measure { Timing::measure { 3 } }
          |println(c)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when the nested call's lambda returns a platform value (#3587)") {
      val result = compileWarnings(
        """
          |val m: java.util.Map[String, Integer] = new java.util.HashMap[String, Integer]()
          |val n: Int = Timing::measure { Timing::measure { m.get("missing") } }
          |println(n)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("does not warn when an if expression's branches are a function call and a primitive (#3515)") {
      val result = compileWarnings(
        """
          |def m(f: Int -> Int, n: Int, b: Boolean): Int = if b { f(n) } else { n }
          |def k(f: Int -> Int, n: Int, b: Boolean): Int {
          |  val r: Int = if b { f(n) } else if n > 3 { n + 1 } else { 0 }
          |  return r
          |}
          |println(m((x) -> x * 7, 2, true) + k((x) -> x, 1, false))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when an if expression's branch is a platform value (#3515)") {
      val result = compileWarnings(
        """
          |val m: java.util.Map[String, Integer] = new java.util.HashMap[String, Integer]()
          |def pick(b: Boolean, mm: java.util.Map[String, Integer]): Int = if b { mm.get("missing") } else { 0 }
          |println(pick(false, m))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("does not warn when a select's arms or a multi-statement branch are non-null (#3515)") {
      val result = compileWarnings(
        """
          |def s(f: Int -> Int, n: Int): Int = select n {
          |  case 1: f(n)
          |  else: n
          |}
          |def t(f: Int -> Int, n: Int, b: Boolean): Int = if b { val q = 1; f(n + q) } else { n }
          |def u(f: Int -> Int, n: Int): Int = select n {
          |  case 1:
          |    val q = 2
          |    f(q)
          |  case 2: n
          |  else: 0
          |}
          |println(s((x) -> x, 1) + t((x) -> x, 2, true) + u((x) -> x, 1))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("does not warn when a guarded select arm is a function call (#3539)") {
      val result = compileWarnings(
        """
          |def g(f: Int -> Int, n: Int): Int = select n {
          |  case k when k > 2: f(k)
          |  else: n
          |}
          |def h(f: Int -> Int, o: Object): Int = select o {
          |  case s is String when s.length() > 1: f(s.length())
          |  else: 0
          |}
          |println(g((x) -> x * 7, 3) + h((x) -> x, "ab"))
          |""".stripMargin)
      assert(!result.hasErrors, result.diagnostics.toString)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when a guarded select arm is a platform value (#3539)") {
      val result = compileWarnings(
        """
          |def g(mm: java.util.Map[String, Integer], n: Int): Int = select n {
          |  case k when k > 2: mm.get("a")
          |  else: n
          |}
          |println(g(new java.util.HashMap[String, Integer](), 1))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("still warns when a select arm or a block's last value is a platform value (#3515)") {
      val result = compileWarnings(
        """
          |def s(mm: java.util.Map[String, Integer], n: Int): Int = select n {
          |  case 1: mm.get("a")
          |  else: n
          |}
          |def t(mm: java.util.Map[String, Integer], b: Boolean): Int = if b { val q = 1; mm.get("a") } else { 0 }
          |println(s(new java.util.HashMap[String, Integer](), 2) + t(new java.util.HashMap[String, Integer](), false))
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 2, s"expected 2 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("names the source file even when it is the very first warning of the compilation (#2238)") {
      val result = compileWarnings(
        """
          |val obj = Json::parse("{}")
          |val n: Int = Json::getInt(obj, "missing")
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 1, s"expected 1 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
      assert(w15.head.sourceFile == "W.on", s"expected sourceFile 'W.on', got '${w15.head.sourceFile}'")
    }

    it("does not warn when fold starts from a non-null primitive and the lambda returns one (#3209)") {
      val result = compileWarnings(
        """
          |val xs: List[Int] = [1, 2, 3]
          |val total: Int = xs.fold(0) { acc, x -> acc + x }
          |val avg: Double = [1.5, 2.5].fold(0.0) { acc, x -> acc + x }
          |val big: Long = xs.fold(0L) { acc, x -> acc + x }
          |println(total)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when a fold lambda can return null (#3209)") {
      val result = compileWarnings(
        """
          |val xs: List[Int] = [1, 2, 3]
          |val a: Int = xs.fold(0) { acc, x -> null }
          |println(a)
          |""".stripMargin)
      assert(!result.hasErrors)
      val codes = result.diagnostics.warnings.map(_.category.code)
      assert(codes.contains("W0012"), s"expected W0012 for the null return, got $codes")
    }

    it("does not warn when the fold lambda returns its accumulator or a branch of it (#3209)") {
      val result = compileWarnings(
        """
          |val xs: List[String] = ["a", "b"]
          |val n: Int = xs.fold(0) { acc, k -> if k == "a" { acc } else { acc + 1 } }
          |val m: Int = xs.foldl(0, (acc, k) -> acc + k.length())
          |println(n + m)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns when the fold lambda returns a platform value that can be null (#3209 block)") {
      val result = compileWarnings(
        """
          |import { java.util.* }
          |val m: Map[String, Int] = ["a": 1]
          |val xs: List[String] = ["a", "zz"]
          |val t: Int = xs.fold(0) { acc, k -> m.get(k) }
          |val r: Int = xs.reduce(0) { acc, k -> m.get(k) }
          |val j: Int = xs.foldl(0, (acc, k) -> Json::getInt(Json::parse("{}"), "zz"))
          |println(t + r + j)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 3, s"expected 3 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("still warns for a generic static whose result can come from a container (#3209 block)") {
      val result = compileWarnings(
        """
          |import { java.util.* }
          |val v: Int = Colls::getOrDefault(Json::parse("{\"a\": null}") as Map[String, Int], "a", 0)
          |val w: Int = Objects::requireNonNullElse(7, 5)
          |println(v + w)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 2, s"expected 2 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("fails compilation under warnings-as-errors") {
      val result = compileWarnings(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    val obj = Json::parse("{}")
          |    val n: Int = Json::getInt(obj, "missing")
          |    return n
          |  }
          |}
          |""".stripMargin,
        WarningLevel.Error)
      assert(result.hasErrors)
    }

    it("does not warn for a local holding an element of a List[Int] (#3610)") {
      val result = compileWarnings(
        """
          |def f(n: Int): Int = n
          |val xs = [1, 2]
          |foreach s in xs { println(f(s)) }
          |foreach t in 1..3 { println(f(t)) }
          |val n = xs[0]
          |println(f(n))
          |val m: Int = n
          |println(m)
          |""".stripMargin)
      assert(!result.hasErrors)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }

    it("still warns for a local holding a platform value or a reassigned one (#3610)") {
      val result = compileWarnings(
        """
          |def f(n: Int): Int = n
          |val map: java.util.Map[String, Integer] = new java.util.HashMap[String, Integer]()
          |val a = map.get("missing")
          |println(f(a))
          |var b = [1][0]
          |b = map.get("x")
          |println(f(b))
          |""".stripMargin)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 2, s"expected 2 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }
  
    it("still warns for an element of a list a Java call made (RFC #3612)") {
      val result = compileWarnings(
        """
          |import { java.util.Arrays }
          |def f(n: Int): Int = n
          |val l = Arrays::asList(new Integer[2])
          |foreach t in l { println(f(t)) }
          |val v = l[0]
          |println(f(v))
          |""".stripMargin)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 2, s"expected 2 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("still warns for an element of a user method's result or a field (RFC #3612)") {
      val result = compileWarnings(
        """
          |import { java.util.* }
          |def f(n: Int): Int = n
          |def g(): List[Integer] = Arrays::asList(new Integer[2])
          |def mk(): List[Int] { val m = new HashMap[String, Int](); val l = new ArrayList[Int](); l.add(m.get("x")); return l }
          |class Holder { public: var xs: List[Int] = Arrays::asList(new Integer[1]) as List[Int] }
          |foreach t in g() { println(f(t)) }
          |foreach s in mk() { println(f(s)) }
          |foreach u in new Holder().xs { println(f(u)) }
          |""".stripMargin)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.length == 3, s"expected 3 W0015, got: ${result.diagnostics.warnings.map(_.message)}")
    }

    it("does not warn for elements of a range, a literal kept in a val, or an onion.* result (RFC #3612)") {
      val result = compileWarnings(
        """
          |def f(n: Int): Int = n
          |val ys = [1, 2].map { x -> x * 2 }
          |foreach a in ys { println(f(a)) }
          |val r = 1..3
          |foreach c in r { println(f(c)) }
          |val o = Option::some(1).get()
          |println(f(o))
          |""".stripMargin)
      assert(!result.hasErrors, result.diagnostics.toString)
      val w15 = result.diagnostics.warnings.filter(_.category.code == "W0015")
      assert(w15.isEmpty, s"unexpected W0015: ${w15.map(_.message)}")
    }
}
}
