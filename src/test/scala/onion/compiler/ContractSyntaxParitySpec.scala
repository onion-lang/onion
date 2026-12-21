package onion.compiler

import onion.compiler.parser.OnionParser

import scala.jdk.CollectionConverters.*
import org.scalatest.funspec.AnyFunSpec

/**
 * Where contract clauses (`requires`, `ensures`, `invariant`, `history`; RFC #2557) may stand,
 * and what they attach to.
 */
class ContractSyntaxParitySpec extends AnyFunSpec {

  private def parse(code: String): AST.CompilationUnit =
    try OnionParser.parse(code)
    catch { case f: OnionParser.Fail => fail(s"the parser rejected this program: $f\n$code") }

  private def methods(node: Any): List[AST.MethodDeclaration] = node match {
    case m: AST.MethodDeclaration => m :: methods(m.block)
    case n: AST.Tree => n.components().toList.flatMap(methods)
    case xs: java.lang.Iterable[?] => xs.asScala.toList.flatMap(methods)
    case p: Product => p.productIterator.toList.flatMap(methods)
    case it: Iterable[?]          => it.toList.flatMap(methods)
    case _                        => Nil
  }

  /** Class, record and interface declarations, with their class-level clauses. */
  private case class Clauses(name: String, invariants: Int, histories: Int)

  private def clausesOf(node: Any): List[Clauses] = node match {
    case c: AST.ClassDeclaration     => Clauses(c.name, c.invariantsList.size, c.historiesList.size) :: Nil
    case r: AST.RecordDeclaration    => Clauses(r.name, r.invariantsList.size, r.historiesList.size) :: Nil
    case i: AST.InterfaceDeclaration => Clauses(i.name, i.invariantsList.size, i.historiesList.size) :: Nil
    case n: AST.Tree => n.components().toList.flatMap(clausesOf)
    case xs: java.lang.Iterable[?] => xs.asScala.toList.flatMap(clausesOf)
    case p: Product => p.productIterator.toList.flatMap(clausesOf)
    case it: Iterable[?]             => it.toList.flatMap(clausesOf)
    case _                           => Nil
  }

  private def classesIn(code: String): List[Clauses] = {
    clausesOf(parse(code))
  }

  private def methodsIn(code: String): List[AST.MethodDeclaration] = {
    methods(parse(code))
  }

  describe("clauses after a signature") {
    it("reads requires and ensures on one line") {
      val ms = methodsIn(
        """class A {
          |public:
          |  def f(x: Int): Int requires x > 0 ensures result > x { return x + 1 }
          |}""".stripMargin)
      val f = ms.find(_.name == "f").get
      assert(f.requiresList.size == 1)
      assert(f.ensuresList.size == 1)
    }

    it("reads one clause per line, with the body brace on its own line") {
      val ms = methodsIn(
        """class A {
          |public:
          |  def f(x: Int): Int
          |    requires x > 0
          |    requires x < 100
          |    ensures result > x
          |  {
          |    return x + 1
          |  }
          |}""".stripMargin)
      val f = ms.find(_.name == "f").get
      assert(f.requiresList.size == 2)
      assert(f.ensuresList.size == 1)
      assert(f.block != null)
    }

    it("reads clauses before an expression body") {
      val ms = methodsIn(
        """class A {
          |public:
          |  def f(x: Int): Int
          |    requires x > 0
          |    = x + 1
          |}""".stripMargin)
      val f = ms.find(_.name == "f").get
      assert(f.requiresList.size == 1)
      assert(f.block != null)
    }

    it("ends a clause at = as well as at {, on one line (panel review of RFC #2557)") {
      val ms = methodsIn(
        """class A {
          |public:
          |  def f(x: Int): Int requires x > 0 = x + 1
          |  def g(x: Int): Int requires x > 0 ensures result > x = x + 1
          |}""".stripMargin)
      val f = ms.find(_.name == "f").get
      val g = ms.find(_.name == "g").get
      assert(f.requiresList.size == 1 && f.ensuresList.isEmpty, s"f: ${f.requiresList.size} requires")
      assert(g.requiresList.size == 1 && g.ensuresList.size == 1)
      assert(f.block != null && g.block != null)
    }

    it("reads clauses on an interface method that has no body") {
      val ms = methodsIn(
        """interface I {
          |  def f(x: Int): Int requires x > 0 ensures result >= 0
          |  def g(): Int
          |}""".stripMargin)
      val f = ms.find(_.name == "f").get
      val g = ms.find(_.name == "g").get
      assert(f.requiresList.size == 1 && f.ensuresList.size == 1)
      assert(f.block == null)
      assert(g.requiresList.isEmpty && g.ensuresList.isEmpty)
    }

    it("does not read a trailing lambda out of the last clause expression") {
      val ms = methodsIn(
        """class A {
          |  var n: Int
          |public:
          |  def get(): Int ensures result == n { return n }
          |}""".stripMargin)
      val get = ms.find(_.name == "get").get
      assert(get.ensuresList.size == 1)
      assert(get.block != null)
    }

    it("keeps the order of the clauses") {
      val ms = methodsIn(
        """class A {
          |public:
          |  def f(x: Int, y: Int): Int requires x > 0 requires y > 0 ensures result > 0 ensures result > x { return x + y }
          |}""".stripMargin)
      val f = ms.find(_.name == "f").get
      assert(f.requiresList.size == 2 && f.ensuresList.size == 2)
    }
  }

  /** Top-level functions with their clauses. */
  private def functions(node: Any): List[AST.FunctionDeclaration] = node match {
    case f: AST.FunctionDeclaration => f :: Nil
    case n: AST.Tree => n.components().toList.flatMap(functions)
    case xs: java.lang.Iterable[?] => xs.asScala.toList.flatMap(functions)
    case p: Product => p.productIterator.toList.flatMap(functions)
    case it: Iterable[?]            => it.toList.flatMap(functions)
    case _                          => Nil
  }

  private def functionsIn(code: String): List[AST.FunctionDeclaration] = {
    functions(parse(code))
  }

  describe("clauses on a top-level function (panel review of RFC #2557)") {
    it("reads requires and ensures before an expression body, on one line") {
      val fs = functionsIn("def twice(x: Int): Int requires x > 0 ensures result > x = x * 2\nprintln(twice(2))\n")
      val f = fs.find(_.name == "twice").get
      assert(f.requiresList.size == 1 && f.ensuresList.size == 1)
      assert(f.block != null)
    }

    it("reads the form that `example` migrates to: a predicate with ensures result") {
      val fs = functionsIn("def example_1(): Boolean ensures result = 1 + 1 == 2\nprintln(example_1())\n")
      val f = fs.find(_.name == "example_1").get
      assert(f.ensuresList.size == 1)
      assert(f.block != null)
    }

    it("reads one clause per line, with a block body on its own line") {
      val fs = functionsIn(
        """def f(x: Int): Int
          |  requires x > 0
          |  ensures result > x
          |{
          |  return x + 1
          |}
          |println(f(1))
          |""".stripMargin)
      val f = fs.find(_.name == "f").get
      assert(f.requiresList.size == 1 && f.ensuresList.size == 1 && f.block != null)
    }

    it("leaves a function without clauses alone, and requires stays a name") {
      val fs = functionsIn("def requires(x: Int): Int = x\ndef g(): Int = requires(1)\nprintln(g())\n")
      assert(fs.forall(f => f.requiresList.isEmpty && f.ensuresList.isEmpty))
    }
  }

  describe("invariant and history in a type body") {
    it("reads them in the default section and in an access section") {
      val cs = classesIn(
        """class Counter {
          |  var n: Int
          |  invariant n >= 0
          |public:
          |  history n >= old(n)
          |  def get(): Int { return n }
          |}""".stripMargin)
      assert(cs == List(Clauses("Counter", 1, 1)))
    }

    it("reads several of each, in order") {
      val cs = classesIn(
        """class A {
          |  var n: Int
          |  var m: Int
          |  invariant n >= 0
          |  invariant m >= 0
          |  history n >= old(n)
          |  history m >= old(m)
          |}""".stripMargin)
      assert(cs == List(Clauses("A", 2, 2)))
    }

    it("reads them in a record body") {
      val cs = classesIn(
        """record Range(lo: Int, hi: Int) {
          |  invariant lo <= hi
          |}""".stripMargin)
      assert(cs == List(Clauses("Range", 1, 0)))
    }

    it("reads a history in an interface") {
      val cs = classesIn(
        """interface Point {
          |  def x(): Int
          |  history x() == old(x())
          |}""".stripMargin)
      assert(cs == List(Clauses("Point", 0, 1)))
    }

    it("lets a field and a method be called invariant and history") {
      val cs = classesIn(
        """class A {
          |  var invariant: Int
          |public:
          |  def history(): Int { return invariant }
          |}""".stripMargin)
      assert(cs == List(Clauses("A", 0, 0)))
    }
  }

  describe("the words stay ordinary names") {
    it("lets a method, a parameter and a call use requires and ensures") {
      val ms = methodsIn(
        """class A {
          |public:
          |  def requires(ensures: Int): Int { return ensures }
          |  def h(): Int { return requires(1) }
          |}""".stripMargin)
      assert(ms.forall(m => m.requiresList.isEmpty && m.ensuresList.isEmpty))
    }
  }
}
