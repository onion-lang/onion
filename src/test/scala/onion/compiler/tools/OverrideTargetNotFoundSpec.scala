package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import onion.compiler.{OnionCompiler, CompilerConfig, StreamInputSource, CompilationOutcome}
import java.io.StringReader

/**
 * E0068 (OVERRIDE_TARGET_NOT_FOUND) is reported when a method marked `override`
 * does not override any base-class or interface method, but had no regression
 * coverage at all before this spec.
 */
class OverrideTargetNotFoundSpec extends AbstractShellSpec {
  private def errors(src: String): Seq[(Option[String], String)] = {
    val config = new CompilerConfig(List("."), null, "UTF-8", "", 10)
    new OnionCompiler(config).compile(Seq(new StreamInputSource(() => new StringReader(src), "test.on"))) match {
      case CompileFailed(errs) => errs.map(e => (e.errorCode, e.message))
      case _ => Seq.empty
    }
  }

  describe("a method marked override with no base target") {
    it("reports E0068 when the base class declares no method of that name") {
      val results = errors(
        """
          |class Base {
          |public:
          |  def helper(): Int { return 1; }
          |}
          |class Sub extends Base {
          |public:
          |  override def notInBase(): Int { return 2; }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    return new Sub().notInBase();
          |  }
          |}
          |""".stripMargin
      )
      assert(results.map(_._1).contains(Some("E0068")))
    }

    it("reports E0068 when there is no explicit supertype at all") {
      val results = errors(
        """
          |class Standalone {
          |public:
          |  override def phantom(): Int { return 3; }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    return new Standalone().phantom();
          |  }
          |}
          |""".stripMargin
      )
      assert(results.map(_._1).contains(Some("E0068")))
    }

    it("does not report E0068 when correctly overriding a base class method") {
      val results = errors(
        """
          |class Base {
          |public:
          |  def greet(): String { return "base"; }
          |}
          |class Sub extends Base {
          |public:
          |  override def greet(): String { return "sub"; }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    return new Sub().greet().length();
          |  }
          |}
          |""".stripMargin
      )
      assert(!results.map(_._1).contains(Some("E0068")))
    }

    it("does not report E0068 when correctly implementing an interface method") {
      val results = errors(
        """
          |interface Greeter {
          |  def greet(): String;
          |}
          |class G conforms Greeter {
          |public:
          |  override def greet(): String { return "hi"; }
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): Int {
          |    return (new G() as Greeter).greet().length();
          |  }
          |}
          |""".stripMargin
      )
      assert(!results.map(_._1).contains(Some("E0068")))
    }

    it("suggests the closest base-class method name for a near-miss typo") {
      // Assert on the error code and the suggested identifier only (both
      // locale-independent) rather than the localized "did you mean" wording.
      val buf = new java.io.ByteArrayOutputStream()
      val ps = new java.io.PrintStream(buf, true, "UTF-8")
      val (o, e) = (System.out, System.err)
      val r =
        try {
          System.setOut(ps); System.setErr(ps)
          Console.withOut(ps) { Console.withErr(ps) {
            shell.run(
              """
                |class Base {
                |public:
                |  def greet(): String { return "base"; }
                |}
                |class Sub extends Base {
                |public:
                |  override def great(): String { return "sub"; }
                |}
                |class Test {
                |public:
                |  static def main(args: String[]): Int {
                |    return new Sub().great().length();
                |  }
                |}
                |""".stripMargin,
              "None",
              Array()
            )
          } }
        } finally { System.setOut(o); System.setErr(e) }
      val out = new String(buf.toByteArray, "UTF-8")
      assert(r.isInstanceOf[onion.tools.Shell.Failure], s"expected a compile failure, got $r\n$out")
      assert(out.contains("E0068"), s"expected E0068 in diagnostics, got:\n$out")
      assert(out.contains("greet"), s"expected suggestion 'greet' in diagnostics, got:\n$out")
    }
  }

  describe("an override that matches a generic contract only through boxing (#2681)") {
    it("reports E0068 when a sibling overload is the exact implementation") {
      val results = errors(
        """
          |interface G[T] { def n(x: T): JInteger }
          |class C conforms G[JInteger] {
          |public:
          |  def this {}
          |  override def n(x: Int): JInteger = 1
          |  def n(x: JInteger): JInteger = 2
          |}
          |""".stripMargin
      )
      assert(results.map(_._1).contains(Some("E0068")))
    }

    it("still accepts the boxed override next to an unmarked primitive overload") {
      val results = errors(
        """
          |interface G[T] { def n(x: T): JInteger }
          |class C conforms G[JInteger] {
          |public:
          |  def this {}
          |  def n(x: Int): JInteger = 1
          |  override def n(x: JInteger): JInteger = 2
          |}
          |""".stripMargin
      )
      assert(!results.map(_._1).contains(Some("E0068")))
    }

    it("accepts a boxed override when the sibling matches a different base overload (#2921)") {
      val results = errors(
        """
          |interface G[T] { def n(x: T): String; def n(x: String): String }
          |class C conforms G[JInteger] {
          |public:
          |  def this {}
          |  override def n(x: Int): String = "int"
          |  override def n(x: String): String = "str"
          |}
          |""".stripMargin
      )
      assert(results.isEmpty, s"expected no errors, got: $results")
    }

    it("accepts a boxed override when the other overload comes from a second interface (#2921)") {
      val results = errors(
        """
          |interface A[T] { def n(x: T): String }
          |interface B { def n(x: String): String }
          |class C conforms A[JInteger], B {
          |public:
          |  def this {}
          |  override def n(x: Int): String = "int"
          |  override def n(x: String): String = "str"
          |}
          |""".stripMargin
      )
      assert(results.isEmpty, s"expected no errors, got: $results")
    }

    it("accepts a boxed override of a generic abstract class next to another overload (#2921)") {
      val results = errors(
        """
          |abstract class Base[T] {
          |public:
          |  def this {}
          |  abstract def n(x: T): String
          |  abstract def n(x: String): String
          |}
          |class C extends Base[JLong] {
          |public:
          |  def this {}
          |  override def n(x: Long): String = "long"
          |  override def n(x: String): String = "str"
          |}
          |""".stripMargin
      )
      assert(results.isEmpty, s"expected no errors, got: $results")
    }

    it("still reports E0068 when the sibling exactly matches the same base overload (#2921)") {
      val results = errors(
        """
          |interface G[T] { def n(x: T): String; def n(x: String): String }
          |class C conforms G[JInteger] {
          |public:
          |  def this {}
          |  override def n(x: Int): String = "int"
          |  def n(x: JInteger): String = "boxed"
          |  override def n(x: String): String = "str"
          |}
          |""".stripMargin
      )
      assert(results.map(_._1).contains(Some("E0068")), s"got: $results")
    }
  }
  describe("an override of a non-generic base method that differs by `?` or by boxing (#2896)") {
    // RFC #3291: an override takes the base's parameter types exactly. `k: Int?` for an
    // inherited `k: Int` (or the reverse), like `k: JInteger` for `k: Int`, is another
    // method, so `override` on it is E0068, as in Java.
    def program(baseParam: String, subParam: String, ret: String) = {
      def body(who: String) = ret match
        case "void" => s"""who = "$who""""
        case "Int" => s"""who = "$who"; return 1"""
        case _ => s"""who = "$who"; return "$who""""
      s"""
         |class Base {
         |public:
         |  var who: String
         |  def this { who = "" }
         |  def f(k: $baseParam): $ret { ${body("Base")} }
         |}
         |class Up extends Base {
         |public:
         |  def this {}
         |  override def f(k: $subParam): $ret { ${body("Up")} }
         |}
         |""".stripMargin
    }

    // Calls `f` through the base type and returns who ran.
    def whoRuns(baseParam: String, subParam: String, ret: String): onion.tools.Shell.Result =
      shell.run(
        program(baseParam, subParam, ret) +
          """class Test {
            |public:
            |  static def main(args: String[]): String { val b: Base = new Up(); b.f(3); return b.who }
            |}
            |""".stripMargin,
        "BridgedOverride.on", Array())

    it("reports E0068, naming `f(Int): void`, for `override def f(k: Int?): void` over `f(k: Int): void`") {
      val results = errors(program("Int", "Int?", "void"))
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(_.contains("f(Int): void")), s"got: $results")
    }

    // Row 10 (panel block 7 on #3051): a bridge from `f(Int?)` to `f(Int): void` would unbox,
    // so a `null` through the base threw. It is E0068, whose hint names `f(Int?): void`.
    it("reports E0068 for `override def f(k: Int): void` over `f(k: Int?)`") {
      assert(whoRuns("Int?", "Int", "void") == onion.tools.Shell.Failure(-1))
    }

    // #3053: the same with a reference return, which used to compile and then throw on `null`.
    it("reports E0068 for `override def f(k: Int): String` over `f(k: Int?)`") {
      assert(whoRuns("Int?", "Int", "String") == onion.tools.Shell.Failure(-1))
    }

    it("reports E0068, naming `f(Int): String`, for `override def f(k: Int?): String` over `f(k: Int): String`") {
      val results = errors(program("Int", "Int?", "String"))
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(_.contains("f(Int): String")), s"got: $results")
    }

    it("reports E0068, naming `f(Int): Int`, for `override def f(k: Int?): Int` over `f(k: Int): Int`") {
      val results = errors(program("Int", "Int?", "Int"))
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(_.contains("f(Int): Int")), s"got: $results")
    }

    // The base declares both `f(k: Int)` and `f(k: Int?)`; `Up` overrides only the second.
    // No `?` bridge may take over the first (panel block on #3051 at eef87b7).
    def bothOverloads(ret: String): onion.tools.Shell.Result = {
      def body(who: String) = if ret == "void" then s"""who = who + "$who;"""" else s"""who = who + "$who;"; return "$who""""
      shell.run(
        s"""
           |class Base {
           |public:
           |  var who: String
           |  def this { who = "" }
           |  def f(k: Int): $ret { ${body("Base.f(Int)")} }
           |  def f(k: Int?): $ret { ${body("Base.f(Int?)")} }
           |}
           |class Up extends Base {
           |public:
           |  def this {}
           |  override def f(k: Int?): $ret { ${body("Up.f(Int?)")} }
           |}
           |class Test {
           |public:
           |  static def main(args: String[]): String {
           |    val b: Base = new Up(); b.f(3); val j: Int? = 4; b.f(j); return b.who
           |  }
           |}
           |""".stripMargin,
        "BothOverloads.on", Array())
    }

    it("leaves an inherited `f(k: Int)` alone when only `f(k: Int?)` is overridden (void)") {
      assert(bothOverloads("void") == onion.tools.Shell.Success("Base.f(Int);Up.f(Int?);"))
    }

    it("leaves an inherited `f(k: Int)` alone when only `f(k: Int?)` is overridden (String)") {
      assert(bothOverloads("String") == onion.tools.Shell.Success("Base.f(Int);Up.f(Int?);"))
    }

    // An exact inherited slot that is only abstract (`I.f(Int)` beside `J.f(Int?)`): the
    // `f(Int?)` override implements `J.f` only, and no `?` bridge fills `I.f(Int)`, so the
    // class is E0037 (RFC #3291; panel block on #3051 at 2bcde1e bridged it).
    def abstractExactSlot(second: String, ret: String): Seq[Option[String]] = {
      val (secondDecl, conformsClause) = second match
        case "interface" => (s"interface J { def f(k: Int?): $ret }", "conforms I, J")
        case _ => (s"abstract class J { public: def this {} abstract def f(k: Int?): $ret }", "extends J conforms I")
      val body = if ret == "void" then "who = \"C\"" else "who = \"C\"; return \"C\""
      errors(
        s"""
           |interface I { def f(k: Int): $ret }
           |$secondDecl
           |class C $conformsClause {
           |public:
           |  var who: String
           |  def this { who = "" }
           |  override def f(k: Int?): $ret { $body }
           |}
           |class Test {
           |public:
           |  static def main(args: String[]): String { val c = new C(); val i: I = c; i.f(1); return c.who }
           |}
           |""".stripMargin).map(_._1)
    }

    it("reports E0037: `override def f(k: Int?)` leaves an abstract interface `f(k: Int)` beside `J.f(k: Int?)` (String)") {
      val codes = abstractExactSlot("interface", "String")
      assert(codes.contains(Some("E0037")) && !codes.contains(Some("E0068")), s"got: $codes")
    }

    it("reports E0037: `override def f(k: Int?)` leaves an abstract interface `f(k: Int)` beside `J.f(k: Int?)` (void)") {
      val codes = abstractExactSlot("interface", "void")
      assert(codes.contains(Some("E0037")) && !codes.contains(Some("E0068")), s"got: $codes")
    }

    it("reports E0037: `override def f(k: Int?)` leaves an abstract interface `f(k: Int)` beside an abstract class's `f(k: Int?)`") {
      val codes = abstractExactSlot("abstract", "String")
      assert(codes.contains(Some("E0037")) && !codes.contains(Some("E0068")), s"got: $codes")
    }

    // The class's own slot `f(Int?)` is inherited with a body, but `I.f(Int)` is still
    // abstract and no `?` bridge fills it, so the class is E0037 (RFC #3291; panel block
    // on #3051 at 17ebd20 bridged it).
    def concreteOwnAbstractTarget(provider: String): Seq[Option[String]] = {
      val (decls, header) = provider match
        case "class" =>
          ("""interface I { def f(k: Int): String }
             |class Base {
             |public:
             |  def this {}
             |  def f(k: Int?): String = "Base"
             |}""".stripMargin, "extends Base conforms I")
        case "default" =>
          ("""interface I { def f(k: Int): String }
             |interface J { def f(k: Int?): String = "J" }""".stripMargin, "conforms I, J")
        case _ =>
          ("""interface J { def f(k: Int?): String = "J" }
             |abstract class A {
             |public:
             |  def this {}
             |  abstract def f(k: Int): String
             |}""".stripMargin, "extends A conforms J")
      val call = if provider == "abstract" then "val a: A = new D(); return a.f(1)" else "val i: I = new D(); return i.f(1)"
      errors(
        s"""
           |$decls
           |class D $header {
           |public:
           |  def this {}
           |  override def f(k: Int?): String = "D"
           |}
           |class Test {
           |public:
           |  static def main(args: String[]): String { $call }
           |}
           |""".stripMargin).map(_._1)
    }

    it("reports E0037 for an abstract `I.f(k: Int)` when `f(k: Int?)` is inherited from a class") {
      val codes = concreteOwnAbstractTarget("class")
      assert(codes.contains(Some("E0037")) && !codes.contains(Some("E0068")), s"got: $codes")
    }

    it("reports E0037 for an abstract `I.f(k: Int)` when `f(k: Int?)` is an interface default") {
      val codes = concreteOwnAbstractTarget("default")
      assert(codes.contains(Some("E0037")) && !codes.contains(Some("E0068")), s"got: $codes")
    }

    it("reports E0037 for an abstract class's `f(k: Int)` when `f(k: Int?)` is an interface default") {
      val codes = concreteOwnAbstractTarget("abstract")
      assert(codes.contains(Some("E0037")) && !codes.contains(Some("E0068")), s"got: $codes")
    }

    // A chain of `?`-different methods: with RFC #3291 `override` on either link is E0068.
    def chain(aParam: String, bParam: String, cParam: String): onion.tools.Shell.Result =
      shell.run(
        s"""
           |class A { public: def this {} def f(x: $aParam): String = "A" }
           |class B extends A { public: def this {} override def f(x: $bParam): String = "B" }
           |class C extends B { public: def this {} override def f(x: $cParam): String = "C" }
           |class Test {
           |public:
           |  static def main(args: String[]): String {
           |    val c = new C(); val a: A = c; val b: B = c
           |    val n: Int? = 2
           |    return a.f(1) + b.f(1) + c.f(1) + b.f(n) + c.f(n)
           |  }
           |}
           |""".stripMargin,
        "BridgeChain.on", Array())

    it("reports E0068 for a chain `f(Int)`, `f(Int?)`, `f(Int)`: the middle method widens `Int`") {
      assert(chain("Int", "Int?", "Int") == onion.tools.Shell.Failure(-1))
    }

    // #3267: `C.f(Int)` must not take over `B.f(Int?)`: a `null` through `B` would reach the
    // unboxing `C.f(Int)` and throw. With an unmarked `B.f(Int?)` (an overload), `C` overrides
    // `A.f(Int)` only, and a `null` through `B` runs `B.f`.
    it("lets a null through `B` reach an unmarked `B.f(Int?)` in a chain `f(Int)`, `f(Int?)`, `override f(Int)`") {
      val r = shell.run(
        """class A { public: def this {} def f(k: Int): String = "A" }
          |class B extends A { public: def this {} def f(k: Int?): String = "B" }
          |class C extends B { public: def this {} override def f(k: Int): String = "C" }
          |def main(args: String[]): Int {
          |  val b: B = new C()
          |  return b.f(null).length()
          |}""".stripMargin, "None", Array())
      assert(r == onion.tools.Shell.Success(1))
    }

    // #3053: the middle `override def f(x: Int)` over `f(x: Int?)` would unbox a `null`.
    it("reports E0068 for a chain `f(Int?)`, `f(Int)`, `f(Int?)`: the middle method narrows `Int?`") {
      assert(chain("Int?", "Int", "Int?") == onion.tools.Shell.Failure(-1))
    }

    // RFC #3291: differing only by `?` is another method, `override` or not, so an unmarked
    // `dec(k: Int?)` is an overload: an `Int` argument picks the base's exact `dec(Int)`
    // through `Up` and through `Base` alike (W0030 says so at compile time).
    def unmarked(baseParam: String, subParam: String, ret: String): onion.tools.Shell.Result = {
      def body(who: String) = if ret == "void" then s"""{ who = who + "$who" }""" else s"""{ who = who + "$who"; return "$who" }"""
      shell.run(
        s"""
           |class Base { public: var who: String; def this { who = "" } def dec(k: $baseParam): $ret ${body("Base")} }
           |class Up extends Base { public: def this {} def dec(k: $subParam): $ret ${body("Up")} }
           |class Test {
           |public:
           |  static def main(args: String[]): String {
           |    val u = new Up(); val b: Base = u
           |    u.dec(3); b.dec(3)
           |    return u.who
           |  }
           |}
           |""".stripMargin,
        "UnmarkedOverride.on", Array())
    }

    it("runs the base's `f(k: Int)` for an unmarked `f(k: Int?): void` overload, through either type") {
      assert(unmarked("Int", "Int?", "void") == onion.tools.Shell.Success("BaseBase"))
    }

    it("runs the base's `f(k: Int)` for an unmarked `f(k: Int?): String` overload, through either type") {
      assert(unmarked("Int", "Int?", "String") == onion.tools.Shell.Success("BaseBase"))
    }

    // #3053: a bridge would unbox, so a `null` through the base threw; it stays an overload.
    it("keeps an unmarked `f(k: Int): String` an overload beside a concrete base `f(k: Int?)`") {
      assert(unmarked("Int?", "Int", "String") == onion.tools.Shell.Success("UpBase"))
    }

    it("runs the interface default `handle(code: Int)` beside an unmarked `handle(code: Int?)` overload") {
      val result = shell.run(
        """
          |interface H { def handle(code: Int): String = "default" }
          |class Mine conforms H { public: def this {} def handle(code: Int?): String = "Mine" }
          |class Test {
          |public:
          |  static def main(args: String[]): String { val h: H = new Mine(); return h.handle(1) }
          |}
          |""".stripMargin,
        "UnmarkedDefault.on", Array())
      assert(result == onion.tools.Shell.Success("default"))
    }

    // A `?` bridge over a final method made the JVM reject the class (panel block 6 on #3051).
    // With RFC #3291 there is no `?` override at all: `override` is E0068, not E0039.
    it("reports E0068, not E0039, for `override def f(k: Int?)` over a final `f(k: Int)`") {
      val results = errors(
        """
          |class A { public: def this {} final def f(k: Int): void { println("A") } }
          |class B extends A { public: def this {} override def f(k: Int?): void { println("B") } }
          |""".stripMargin)
      assert(results.map(_._1).contains(Some("E0068")) && !results.map(_._1).contains(Some("E0039")), s"got: $results")
    }

    it("compiles an unmarked `f(k: Int?): String` beside a final `f(k: Int): String` as an overload") {
      val results = errors(
        """
          |class A { public: def this {} final def f(k: Int): String = "A" }
          |class B extends A { public: def this {} def f(k: Int?): String = "B" }
          |""".stripMargin)
      assert(results.isEmpty, s"got: $results")
    }

    // Row 10: an own `f(Int)` beside an inherited final `f(Int?): void` is an overload, not
    // an override, so E0039 must not fire (panel block 9 on #3051).
    it("runs an own `f(k: Int)` beside an inherited final `f(k: Int?): void` as an overload") {
      val result = shell.run(
        """
          |class A {
          |protected:
          |  var log: String
          |public:
          |  def this { log = "" }
          |  final def f(k: Int?): void { log = log + "A" }
          |  def seen: String = log
          |}
          |class B extends A { public: def this {} def f(k: Int): void { log = log + "B" } }
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val b = new B()
          |    b.f(1)
          |    val a: A = b
          |    a.f(null)
          |    return b.seen
          |  }
          |}
          |""".stripMargin,
        "FinalRow10.on", Array())
      assert(result == onion.tools.Shell.Success("BA"), s"got: $result")
    }

    it("reports E0068, not E0039, for `override def setDaemon(on: Boolean?)` over the final JDK `Thread.setDaemon`") {
      val results = errors(
        """
          |class T extends Thread { public: def this {} override def setDaemon(on: Boolean?): void {} }
          |""".stripMargin)
      assert(results.map(_._1).contains(Some("E0068")) && !results.map(_._1).contains(Some("E0039")), s"got: $results")
    }

    // The hint shows the base signature at the subclass's type arguments: following it
    // must compile, so a type variable never appears in it (panel block 6 on #3051).
    it("substitutes a generic base's return type in the E0068 hint") {
      val results = errors(
        """
          |class Box[T] { public: def this {} def put(x: T): T = x }
          |class SBox extends Box[String] { public: def this {} override def put(x: Int): String = "s" }
          |""".stripMargin)
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(m => m.contains("put(String): String") && !m.contains(": T")), s"got: $results")
    }

    it("substitutes a Java generic base's return type in the E0068 hint") {
      val results = errors(
        """
          |import { java.util.AbstractList }
          |class L extends AbstractList[String] {
          |public:
          |  def this {}
          |  def size(): Int = 0
          |  override def get(i: Long): String = ""
          |}
          |""".stripMargin)
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(m => m.contains("get(Int): String") && !m.contains(": E")), s"got: $results")
    }

    it("reports E0068 for `override def f(k: JInteger)` over `f(k: Int)`") {
      val results = errors(program("Int", "JInteger", "void"))
      assert(results.map(_._1).contains(Some("E0068")), s"got: $results")
    }

    it("names the base signature in E0068 when only the types differ") {
      val results = errors(program("Int", "JInteger", "void"))
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(m => m.contains("f(JInteger)") && m.contains("f(Int): void")), s"got: $results")
    }

    it("reports E0068 for a boxed override of a primitive Java method") {
      val results = errors(
        """
          |import { java.io.ByteArrayOutputStream }
          |class L extends ByteArrayOutputStream {
          |public:
          |  def this {}
          |  override def write(b: JInteger): void {}
          |}
          |""".stripMargin)
      assert(results.map(_._1).contains(Some("E0068")), s"got: $results")
    }
  }

  // Panel block 7 on #3051 at d19ac02. Rows 10 and 11 of #2896's table.
  describe("an own `f(Int)` beside an inherited `f(Int?)`, and `super` beside a `?` overload") {
    // Row 11: `super.f(x)` in `C` reached `B.f(Int?)`, which filled `A.f(Int)`'s slot with a
    // bridge. Calling the slot ran the bridge, which dispatched back into `C`: a stack overflow.
    // With RFC #3291 `B.f(Int?)` is an overload (no bridge), so `super.f(x)` with an `Int`
    // runs `A.f(Int)` exactly once.
    def superThroughBridge(ret: String): onion.tools.Shell.Result = {
      def tail(call: String) = if ret == "void" then call else s"return $call"
      def leaf(who: String) = if ret == "void" then s"""who = who + "$who"""" else s"""who = who + "$who"; return "$who""""
      shell.run(
        s"""
           |class A { public: var who: String; def this { who = "" } def f(x: Int): $ret { ${leaf("A")} } }
           |class B extends A { public: def this {} def f(x: Int?): $ret { who = who + "B"; ${tail("super.f(1)")} } }
           |class C extends B { public: def this {} override def f(x: Int): $ret { who = who + "C"; ${tail("super.f(x)")} } }
           |class Test {
           |public:
           |  static def main(args: String[]): String { val a: A = new C(); a.f(1); return a.who }
           |}
           |""".stripMargin,
        "SuperBridge.on", Array())
    }

    it("runs `A.f(Int)` for `super.f(x)` beside an unmarked `B.f(Int?)` overload (void)") {
      assert(superThroughBridge("void") == onion.tools.Shell.Success("CA"))
    }

    it("runs `A.f(Int)` for `super.f(x)` beside an unmarked `B.f(Int?)` overload (String)") {
      assert(superThroughBridge("String") == onion.tools.Shell.Success("CA"))
    }

    // Row 10: a bridge from `f(Int?)` to an own `f(Int)` would unbox, and a `null` through
    // the base type threw. With a `void` or primitive return the two stay overloads, as before.
    it("keeps an unmarked `f(k: Int): void` an overload beside a concrete base `f(k: Int?)`") {
      val result = shell.run(
        """
          |class Base { public: var who: String; def this { who = "" } def dec(k: Int?): void { who = who + "Base" } }
          |class Up extends Base { public: def this {} def dec(k: Int): void { who = who + "Up" } }
          |class Test {
          |public:
          |  static def main(args: String[]): String { val u = new Up(); val b: Base = u; u.dec(3); b.dec(3); return u.who }
          |}
          |""".stripMargin,
        "UnmarkedUnbox.on", Array())
      assert(result == onion.tools.Shell.Success("UpBase"))
    }

    it("passes a `null` through the base to the base's `f(k: Int?)`") {
      val result = shell.run(
        """
          |class Base { public: var who: String; def this { who = "" } def f(k: Int?): void { who = "Base" } }
          |class Up extends Base { public: def this {} def f(k: Int): void { who = "Up" } }
          |class Test {
          |public:
          |  static def main(args: String[]): String { val b: Base = new Up(); val j: Int? = null; b.f(j); return b.who }
          |}
          |""".stripMargin,
        "NullThroughBase.on", Array())
      assert(result == onion.tools.Shell.Success("Base"))
    }

    it("reports E0068, naming `f(Int?): void`, for `override def f(k: Int): void` over `f(k: Int?)`") {
      val results = errors(
        """
          |class Base { public: def this {} def f(k: Int?): void {} }
          |class Up extends Base { public: def this {} override def f(k: Int): void {} }
          |""".stripMargin)
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(_.contains("f(Int?): void")), s"got: $results")
    }

    // #3053: it compiled, and a `null` through the base then threw inside the bridge.
    it("reports E0068, naming `f(Int?): String`, for `override def f(k: Int): String` over `f(k: Int?)`") {
      val results = errors(
        """
          |class Base { public: def this {} def f(k: Int?): String = "Base" }
          |class Up extends Base { public: def this {} override def f(k: Int): String = "Up" }
          |""".stripMargin)
      val e0068 = results.filter(_._1.contains("E0068")).map(_._2)
      assert(e0068.exists(_.contains("f(Int?): String")), s"got: $results")
    }

    it("passes a `null` through the base to `f(k: Int?): String` beside an unmarked `f(k: Int): String`") {
      val result = shell.run(
        """
          |class Base { public: def this {} def f(k: Int?): String = "Base" }
          |class Up extends Base { public: def this {} def f(k: Int): String = "Up" }
          |class Test {
          |public:
          |  static def main(args: String[]): String { val b: Base = new Up(); val j: Int? = null; return b.f(j) }
          |}
          |""".stripMargin,
        "NullThroughBaseString.on", Array())
      assert(result == onion.tools.Shell.Success("Base"))
    }

    // An unmarked method that differs from a base method only by `?` looks like an override
    // but is an overload: a call through the base runs the base method. W0029 is retired
    // into W0030 (RFC #3291).
    it("warns W0030 for an unmarked `dec(k: Int?)` beside a concrete `dec(k: Int)`") {
      val ws = w30(
        """
          |class Base { public: def this {} def dec(k: Int): void {} }
          |class Up extends Base { public: def this {} def dec(k: Int?): void {} }
          |""".stripMargin)
      assert(ws.length == 1 && ws.head.contains("dec(Int)") && ws.head.contains("Base"), s"got: $ws")
    }

    it("does not warn W0030 for an exact signature or an unrelated parameter type") {
      val exact = w30(
        """
          |class Base { public: def this {} def dec(k: Int): void {} }
          |class Up extends Base { public: def this {} def dec(k: Int): void {} }
          |""".stripMargin)
      val unrelated = w30(
        """
          |class Base { public: def this {} def dec(k: Int): void {} }
          |class Up extends Base { public: def this {} def dec(k: String): void {} }
          |""".stripMargin)
      assert(exact.isEmpty && unrelated.isEmpty, s"got: $exact / $unrelated")
    }

    // Panel block on #3227 at 43e4b8f: an unmarked `dec(k: Int): String` beside a concrete
    // `dec(k: Int?): String` overrode before #3053 and is an overload now, so `b.dec(1)`
    // through the base went from `Up` to `Base` with no warning left to say so: W0030.
    def w30(src: String): Seq[String] = {
      val config = onion.compiler.CompilerConfig(Seq("."), null, "UTF-8", "", 10)
        .withWarningLevel(onion.compiler.WarningLevel.On)
      new OnionCompiler(config).compileDetailed(Seq(new StreamInputSource(() => new StringReader(src), "W30.on")))
        .diagnostics.warnings.filter(_.category.code == "W0030").map(_.message)
    }

    it("warns W0030 for an unmarked `dec(k: Int)` beside a concrete `dec(k: Int?)`, for every return type") {
      for ret <- Seq("String", "void", "Int") do
        val body = ret match
          case "String" => "= \"x\""
          case "Int" => "= 1"
          case _ => "{}"
        val ws = w30(
          s"""
             |class Base { public: def this {} def dec(k: Int?): $ret $body }
             |class Up extends Base { public: def this {} def dec(k: Int): $ret $body }
             |""".stripMargin)
        assert(ws.length == 1 && ws.head.contains("dec(Int?)") && ws.head.contains("Base"), s"$ret: got: $ws")
    }

    it("runs the base method for `b.dec(1)` through the base, as W0030 says") {
      val result = shell.run(
        """
          |class Base { public: def this {} def dec(k: Int?): String = "Base" }
          |class Up extends Base { public: def this {} def dec(k: Int): String = "Up" }
          |class Test {
          |public:
          |  static def main(args: String[]): String { val b: Base = new Up(); val u: Up = new Up(); return b.dec(1) + u.dec(1) + b.dec(null) }
          |}
          |""".stripMargin,
        "W30Runs.on", Array())
      assert(result == onion.tools.Shell.Success("BaseUpBase"))
    }

    it("does not warn W0030 for an exact override, beside an own `f(k: Int?)`, or over a final base") {
      val overrides = w30(
        """
          |class Base { public: def this {} def f(k: Int?): String = "Base" }
          |class Up extends Base { public: def this {} def f(k: Int?): String = "Up" }
          |""".stripMargin)
      val sibling = w30(
        """
          |class Base { public: def this {} def f(k: Int?): String = "Base" }
          |class Up extends Base { public: def this {} def f(k: Int?): String = "Up?" def f(k: Int): String = "Up" }
          |""".stripMargin)
      val finalBase = w30(
        """
          |class Base { public: def this {} final def f(k: Int?): String = "Base" }
          |class Up extends Base { public: def this {} def f(k: Int): String = "Up" }
          |""".stripMargin)
      assert(overrides.isEmpty && sibling.isEmpty && finalBase.isEmpty,
        s"got: $overrides / $sibling / $finalBase")
    }

    // RFC #3291: the reverse direction and boxing warn too.
    it("warns W0030 for an unmarked `f(k: Int?)` or `f(k: JInteger)` beside a concrete `f(k: Int)`") {
      for p <- Seq("Int?", "JInteger") do
        val ws = w30(
          s"""
             |class Base { public: def this {} def f(k: Int): String = "Base" }
             |class Up extends Base { public: def this {} def f(k: $p): String = "Up" }
             |""".stripMargin)
        assert(ws.length == 1 && ws.head.contains("f(Int)") && ws.head.contains("Base"), s"$p: got: $ws")
    }

    it("maps `--Wno W0029` to W0030") {
      val config = onion.compiler.CompilerConfig(Seq("."), null, "UTF-8", "", 10)
        .withWarningLevel(onion.compiler.WarningLevel.On)
        .withSuppressedWarnings(Option(onion.compiler.WarningCategory.fromStringOrNull("W0029")).toSet)
      val ws = new OnionCompiler(config).compileDetailed(Seq(new StreamInputSource(() => new StringReader(
        """
          |class Base { public: def this {} def f(k: Int): String = "Base" }
          |class Up extends Base { public: def this {} def f(k: Int?): String = "Up" }
          |""".stripMargin), "W29.on"))).diagnostics.warnings.map(_.category.code)
      assert(!ws.contains("W0030"), s"got: $ws")
    }

    // Panel block 8 on #3051 at a2d2e98.
    it("does not warn W0030 when the class also declares the base's exact `f(k: Int)`") {
      val ws = w30(
        """
          |class Base { public: def this {} def f(k: Int): void {} }
          |class Up extends Base {
          |public:
          |  def this {}
          |  def f(k: Int): void {}
          |  def f(k: Int?): void {}
          |}
          |""".stripMargin)
      assert(ws.isEmpty, s"got: $ws")
    }

    it("keeps a `null` through an unmarked middle `f(k: Int?)` away from a subclass's `f(k: Int): void`") {
      val result = shell.run(
        """
          |class Base { public: var who: String = ""; def this {} def f(k: Int): void { who = who + "Base" } }
          |class Mid extends Base { public: def this {} def f(k: Int?): void { who = who + "Mid" } }
          |class Sub extends Mid { public: def this {} override def f(k: Int): void { who = who + "Sub" } }
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val s = new Sub(); val m: Mid = s; val b: Base = s
          |    val n5: Int? = 5; val n: Int? = null
          |    m.f(n5); b.f(3); m.f(n)
          |    return s.who
          |  }
          |}
          |""".stripMargin,
        "NullThroughMid.on", Array())
      assert(result == onion.tools.Shell.Success("MidSubMid"))
    }

    it("fills an omitted argument of `super.f(x)` with the resolved `A.f(Int)`'s default beside an unmarked `B.f(Int?)`") {
      val result = shell.run(
        """
          |class A { public: def this {} def f(x: Int, y: Int = 5): String = "A" + x + "," + y }
          |class B extends A { public: def this {} def f(x: Int?, y: Int = 6): String = "B" + x + "," + y }
          |class C extends B {
          |public:
          |  def this {}
          |  override def f(x: Int, y: Int = 7): String = "C" + super.f(x) + "|" + super.f(x, 9)
          |}
          |class Test {
          |public:
          |  static def main(args: String[]): String = new C().f(1)
          |}
          |""".stripMargin,
        "SuperDefaultThroughBridge.on", Array())
      assert(result == onion.tools.Shell.Success("CA1,5|A1,9"))
    }
  }
}
