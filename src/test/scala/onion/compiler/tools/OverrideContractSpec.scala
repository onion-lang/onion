package onion.compiler.tools

import onion.compiler.CompilerTestApi.*

import java.io.StringReader
import onion.compiler.{CompilerConfig, ContractMode, OnionCompiler, StreamInputSource, WarningLevel}
import org.scalatest.funspec.AnyFunSpec

/** An override's body against the effective contract (RFC #2557, design 4; Liskov and Wing, 1994). */
class OverrideContractSpec extends AnyFunSpec {
  private def w25(src: String): Seq[String] = {
    val config = CompilerConfig(Seq("."), null, "UTF-8", "", 10)
      .withWarningLevel(WarningLevel.On)
      .withContracts(ContractMode.Check)
    val r = new OnionCompiler(config).compileDetailed(Seq(new StreamInputSource(() => new StringReader(src), "O.on")))
    r.diagnostics.warnings.filter(_.category.code == "W0025").map(_.message)
  }

  private def program(subBody: String, subContract: String) =
    s"""class Base {
       |public:
       |  def twice(x: Int): Int
       |    requires x >= 0 && x < 1000
       |    ensures result == x * 2
       |  { return x * 2 }
       |}
       |class Sub extends Base {
       |public:
       |  def twice(x: Int): Int
       |    $subContract
       |  { $subBody }
       |}""".stripMargin

  it("accepts an override that keeps what the base promises") {
    assert(w25(program("return x + x", "requires x >= 0 && x < 1000\n    ensures result == x * 2")).isEmpty)
  }

  it("warns about an override whose body breaks the base's postcondition") {
    val ws = w25(program("return x * 3", "requires x >= 0 && x < 1000\n    ensures result >= 0"))
    assert(ws.size == 1 && ws.head.contains("'twice'"), ws.toString)
  }

  it("says nothing about an override with no contract of its own and a base with none") {
    val src = "class Base {\npublic:\n  def f(x: Int): Int { return x }\n}\nclass Sub extends Base {\npublic:\n  def f(x: Int): Int { return x + 1 }\n}"
    assert(w25(src).isEmpty)
  }

  private def bare(subBody: String) =
    s"""class Base {
       |public:
       |  def twice(x: Int): Int
       |    requires x >= 0 && x < 1000
       |    ensures result == x * 2
       |  { return x * 2 }
       |}
       |class Sub extends Base {
       |public:
       |  def twice(x: Int): Int { $subBody }
       |}""".stripMargin

  it("warns about an override with no contract of its own whose body breaks the base's ensures (#2639)") {
    val ws = w25(bare("return 0 - 1"))
    assert(ws.size == 1 && ws.head.contains("'twice'"), ws.toString)
  }

  it("accepts an override with no contract of its own that keeps the base's ensures (#2639)") {
    assert(w25(bare("return x + x")).isEmpty)
  }

  private val base2753 =
    """class P {
      |public:
      |  def f(k: Int): Int requires k >= 0 && k < 100 ensures result >= 0 { return k }
      |}
      |""".stripMargin

  it("warns about an override two levels down, past a middle class with no contract (#2753)") {
    val src = base2753 +
      "class M extends P {\npublic:\n  override def f(k: Int): Int { return k + 1 }\n}\n" +
      "class C extends M {\npublic:\n  override def f(k: Int): Int { return 0 - 1 }\n}"
    val ws = w25(src)
    assert(ws.size == 1 && ws.head.contains("'f'"), ws.toString)
  }

  it("warns about an override that renames the parameter (#2753)") {
    val src = base2753 + "class C extends P {\npublic:\n  override def f(x: Int): Int { return 0 - 1 }\n}"
    val ws = w25(src)
    assert(ws.size == 1 && ws.head.contains("'f'"), ws.toString)
  }

  it("accepts a renamed parameter when the body keeps the promise (#2753)") {
    val src = base2753 + "class C extends P {\npublic:\n  override def f(x: Int): Int { return x }\n}"
    assert(w25(src).isEmpty)
  }

  private def fieldNamed(field: String, body: String) =
    s"""class P {
       |public:
       |  var $field: Int
       |  def this { $field = 0 - 5 }
       |  def f(k: Int): Int requires k >= 0 ensures result >= 0 { return k }
       |}
       |class C extends P {
       |public:
       |  override def f(x: Int): Int { $body }
       |}""".stripMargin

  it("warns when the body reads a field named like the base's parameter (#3134)") {
    val ws = w25(fieldNamed("k", "return k"))
    assert(ws.size == 1 && ws.head.contains("'f'"), ws.toString)
    assert(w25(fieldNamed("m", "return m")).size == 1)
  }

  it("accepts a renamed parameter that keeps the promise when a field shares the base's name (#3134)") {
    assert(w25(fieldNamed("k", "return x")).isEmpty)
  }

  it("says nothing about a static method, which overrides nothing (#2753)") {
    val src = base2753 + "class C extends P {\npublic:\n  static def f(k: Int): Int { return 0 - 1 }\n}"
    assert(w25(src).isEmpty)
  }
}
