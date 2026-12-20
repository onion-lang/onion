package onion.compiler.tools

import onion.tools.Shell

class NestedTypeSpec extends AbstractShellSpec {
  private def run(source: String, file: String): Shell.Result = shell.run(source.stripMargin, file, Array())

  describe("a type declared in a class body") {
    it("is named Outer.Inner outside and Inner inside") {
      val result = run(
        """
          |class Opts {
          |public:
          |  final class Parsed {
          |    val n: Int
          |  public:
          |    def this(n: Int) { this.n = n }
          |    def count(): Int = n
          |    def twice(): Parsed = new Parsed(n * 2)
          |  }
          |  static def parse(n: Int): Parsed = new Parsed(n)
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val p: Opts.Parsed = Opts::parse(3)
          |    val q = new Opts.Parsed(10)
          |    return p.twice().count() + q.count()
          |  }
          |}
        """, "NestedBasic.on")
      assert(Shell.Success(16) == result)
    }

    it("covers class, record, interface and enum, in any section") {
      val result = run(
        """
          |class Host {
          |  record Pending(name: String, at: Int)
          |public:
          |  interface Visitor { def visit(n: Int): Int }
          |  enum Mode { STRICT, LOOSE }
          |  enum Tint(code: Int) { RED(1), BLUE(2)
          |  public:
          |    def doubled(): Int = code * 2
          |  }
          |  static def first(): Int = new Pending("a", 7).at()
          |  static def mode(): Mode = Mode::LOOSE
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val v: Host.Visitor = (n: Int) -> n + 1
          |    var total: Int = v.visit(Host::first())
          |    if Host::mode() == Host.Mode::LOOSE { total += 10 }
          |    total += Host.Tint::BLUE.doubled() * 100
          |    return total + Host.Mode::values().length * 1000
          |  }
          |}
        """, "NestedKinds.on")
      assert(Shell.Success(2418) == result)
    }

    it("nests to any depth, and an inner type sees the types of every enclosing one") {
      val result = run(
        """
          |class A {
          |public:
          |  record Leaf(n: Int)
          |  class B {
          |  public:
          |    class C {
          |    public:
          |      record Twig(n: Int)
          |      static def leaf(): Leaf = new Leaf(7)
          |      static def twig(): Twig = new Twig(30)
          |      static def up(): B = new B()
          |    }
          |    def five(): Int = 5
          |  }
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val t: A.B.C.Twig = A.B.C::twig()
          |    return A.B.C::leaf().n() + t.n() + A.B.C::up().five()
          |  }
          |}
        """, "NestedDeep.on")
      assert(Shell.Success(42) == result)
    }

    it("joins a sealed hierarchy, checked for exhaustiveness") {
      val result = run(
        """
          |class Res {
          |public:
          |  sealed interface R { }
          |  record Ok(v: Int) conforms R
          |  record Err(m: String) conforms R
          |  static def of(n: Int): R = if n > 0 { new Ok(n) } else { new Err("neg") }
          |}
          |class Test1 {
          |public:
          |  static def score(r: Res.R): Int = select r {
          |    case o is Res.Ok: o.v()
          |    case e is Res.Err: e.m().length()
          |  }
          |  static def main(args: String[]): Int = score(Res::of(40)) + score(Res::of(-1))
          |}
        """, "NestedSealed.on")
      assert(Shell.Success(43) == result)
      val missing = run(
        """
          |class Res {
          |public:
          |  sealed interface R { }
          |  record Ok(v: Int) conforms R
          |  record Err(m: String) conforms R
          |}
          |def score(r: Res.R): Int = select r {
          |  case o is Res.Ok: o.v()
          |}
        """, "NestedSealedMissing.on")
      assert(Shell.Failure(-1) == missing)
    }

    it("puts the cases of a nested case enum beside it") {
      val result = run(
        """
          |class Draw {
          |public:
          |  enum Shape { case Circle(r: Int); case Dot }
          |  static def area(s: Shape): Int = select s {
          |    case c is Circle: c.r() * c.r() * 3
          |    case d is Dot: 0
          |  }
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val s: Draw.Shape = new Draw.Circle(2)
          |    return Draw::area(s) + Draw::area(new Draw.Dot())
          |  }
          |}
        """, "NestedCaseEnum.on")
      assert(Shell.Success(12) == result)
    }

    it("works in a record and an enum body, and for a generic nested type") {
      val result = run(
        """
          |record Box[T](value: T) {
          |public:
          |  record Tag(s: String)
          |  class Pair[A, B](val a: A, val b: B)
          |  def tag(): Tag = new Tag("" + value())
          |}
          |enum Level { LOW, HIGH
          |public:
          |  record Reading(n: Int)
          |  def read(): Reading = new Reading(ordinal() + 1)
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val p: Box.Pair[Int, String] = new Box.Pair[Int, String](4, "xy")
          |    val t: Box.Tag = new Box[Int](123).tag()
          |    return p.a + p.b.length() + t.s().length() + Level::HIGH.read().n() * 10
          |  }
          |}
        """, "NestedHosts.on")
      assert(Shell.Success(29) == result)
    }

    it("is a member class to the JVM: Outer$Inner, declared by Outer") {
      val result = run(
        """
          |class Outer {
          |public:
          |  record Inner(n: Int)
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val k = new Outer.Inner(1).getClass()
          |    var score: Int = 0
          |    if k.getName() == "Outer$Inner" { score += 1 }
          |    if k.getSimpleName() == "Inner" { score += 10 }
          |    if k.getDeclaringClass().getName() == "Outer" { score += 100 }
          |    if new Outer.Inner(5).toString() == "Inner(n=5)" { score += 1000 }
          |    return score
          |  }
          |}
        """, "NestedJvm.on")
      assert(Shell.Success(1111) == result)
    }

    it("leaves an extension's receiver type alone") {
      // An extension lowers to a class named `...$String`; a simple name must not resolve to it
      val result = run(
        """
          |extension String {
          |  def twice(): String = this + this
          |}
          |class Wrap {
          |public:
          |  class Item(val name: String)
          |  static def show(i: Item): String = i.name.twice()
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int = Wrap::show(new Wrap.Item("ab")).length()
          |}
        """, "NestedWithExtension.on")
      assert(Shell.Success(4) == result)
    }

    it("is not in scope by its simple name outside its host") {
      for (use <- Seq("def f(): B = new B()", "val x: B = new B()", "class Z { public: def g(): B = new B() }")) {
        val result = run(
          s"""
            |class A {
            |public:
            |  class B { }
            |}
            |$use
          """, "NestedScope.on")
        assert(Shell.Failure(-1) == result, use)
      }
    }

    it("cannot use a type parameter of its host") {
      val result = run(
        """
          |class A[T] {
          |public:
          |  class B { public: def id(x: T): T = x }
          |}
        """, "NestedTypeParameter.on")
      assert(Shell.Failure(-1) == result)
    }

    it("rejects two nested types of one name") {
      val result = run(
        """
          |class A {
          |public:
          |  class B { }
          |  record B(x: Int)
          |}
        """, "NestedDuplicate.on")
      assert(Shell.Failure(-1) == result)
    }
  }

  describe("a type declared in an interface body") {
    it("is public, nests beside the methods and joins the sealed hierarchy") {
      val result = run(
        """
          |sealed interface Res[T, E] {
          |  record Ok[T, E](value: T) conforms Res[T, E]
          |  def isOk(): Boolean = this is Ok
          |  record Err[T, E](error: E) conforms Res[T, E]
          |  final class Util { public: static def one(): Int = 1 }
          |  interface Visitor { def visit(n: Int): Int }
          |}
          |class Test1 {
          |public:
          |  static def score(r: Res[Int, String]): Int = select r {
          |    case o is Res.Ok: o.value()
          |    case e is Res.Err: e.error().length()
          |  }
          |  static def main(args: String[]): Int {
          |    val a: Res[Int, String] = new Res.Ok[Int, String](30)
          |    val b: Res[Int, String] = new Res.Err[Int, String]("bad")
          |    val v: Res.Visitor = (n: Int) -> n * 100
          |    var total: Int = score(a) + score(b) + v.visit(Res.Util::one())
          |    if a.isOk() && !b.isOk() { total += 1000 }
          |    if a.getClass().getName() == "Res$Ok" { total += 10000 }
          |    return total
          |  }
          |}
        """, "NestedInInterface.on")
      assert(Shell.Success(11133) == result)
    }

    it("works in a trait body as in an interface body") {
      val source =
        """
          |trait Shape {
          |  record Circle(r: Int) conforms Shape { public: def area(): Int = 3 * r * r }
          |  def area(): Int
          |  enum Kind { ROUND, FLAT }
          |  record Sq(s: Int) conforms Shape { public: def area(): Int = s * s }
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val a: Shape = new Shape.Circle(2)
          |    val b: Shape = new Shape.Sq(3)
          |    return a.area() + b.area() + Shape.Kind::FLAT.ordinal() * 100
          |  }
          |}
        """
      assert(Shell.Success(121) == run(source, "NestedInTrait.on"))
      val text = source.stripMargin
      val fast =
        try onion.compiler.parser.OnionParser.parse(text)
        catch { case f: onion.compiler.parser.OnionParser.Fail => fail(s"the handwritten parser rejected the program: $f") }
      assert(fast == new onion.compiler.parser.JJOnionParser(new java.io.StringReader(text)).unit())
    }

    it("sees the interface's other nested types by simple name") {
      val result = run(
        """
          |interface Tree {
          |  record Leaf(n: Int) conforms Tree
          |  record Node(l: Tree, r: Tree) conforms Tree {
          |  public:
          |    static def pair(a: Int, b: Int): Node = new Node(new Leaf(a), new Leaf(b))
          |  }
          |}
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val n = Tree.Node::pair(4, 5)
          |    return (n.l() as Tree.Leaf).n() * 10 + (n.r() as Tree.Leaf).n()
          |  }
          |}
        """, "NestedInInterfaceSiblings.on")
      assert(Shell.Success(45) == result)
    }
  }

  describe("a nested type in a private section") {
    val host =
      """
        |class Outer {
        |  class Hidden { public: def v(): Int = 1 }
        |private:
        |  record Secret(n: Int)
        |public:
        |  class Open {
        |  public:
        |    def peek(): Int = new Hidden().v() + new Secret(2).n()
        |  }
        |  static def make(): Hidden = new Hidden()
        |}
      """

    it("is usable anywhere inside the outermost type") {
      val result = run(host +
        """
          |class Test1 {
          |public:
          |  static def main(args: String[]): Int {
          |    val h = Outer::make()
          |    return new Outer.Open().peek() + h.v() * 10
          |  }
          |}
        """, "NestedPrivateInside.on")
      assert(Shell.Success(13) == result)
    }

    it("cannot be named outside it") {
      for (use <- Seq("val bad: Outer.Hidden = Outer::make()", "val bad = new Outer.Secret(1)", "def f(xs: List[Outer.Secret]): Int = 0")) {
        val result = run(host + use, "NestedPrivateOutside.on")
        assert(Shell.Failure(-1) == result, use)
      }
    }
  }
}
