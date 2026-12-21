package onion.compiler.contracts

import onion.compiler.AST
import onion.compiler.parser.OnionParser
import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters.*

/** Proving a history for one method with the bit-vector solver (RFC #2557, design 7.3). */
class HistoryProverSpec extends AnyFunSpec {
  private def external = new java.util.HashMap[String, java.util.Map[String, ContractClauses]]()
  private def prove(body: String, invariant: String = "", requires: String = "", op: String = ">=",
                    history: String = "n >= old(n)", params: String = "k: Int"): ProofResult = {
    val inv = if (invariant.isEmpty) "" else s"  invariant $invariant\n"
    val src =
      s"""class C {
         |  history $history
         |$inv  var n: Int
         |public:
         |  def f($params): void $requires { $body }
         |}""".stripMargin
    val cls = OnionParser.parse(src).toplevelsList.asScala.collectFirst { case c: AST.ClassDeclaration => c }.get
    val m = (Option(cls.defaultSectionOrNull).toSeq ++ cls.sectionsList.asScala).flatMap(_.membersList.asScala).collectFirst { case m: AST.MethodDeclaration => m }.get
    new OnionContracts().prove(m, "n", op, Set("n").asJava, cls.invariantsList,
      new java.util.HashMap[String, AST.MethodDeclaration](), external)
  }

  it("keeps unsupported checks separate from proofs and counterexamples") {
    assert(Set(ProofKind.Proved, ProofKind.Unsupported, ProofKind.Counterexample).size == 3)
    assert(prove("println(123)").kind == ProofKind.Unsupported)
    assert(prove("n = 0").kind == ProofKind.Counterexample)
    assert(prove("n = n").kind == ProofKind.Proved)
  }

  // #2602: a proof must hold for every run, or there is no proof.
  it("refuses a parameter named like the field: this.n = n is not a no-op") {
    assert(prove("this.n = n", invariant = "n >= 0 && n < 1000", params = "n: Int").kind == ProofKind.Unsupported)
  }

  it("refuses a return that ends only an if branch: the rest of the body is skipped on that path") {
    val outcome = prove("if k > 0 { n = n - k\n return }\n    n = n + k", invariant = "n >= 0 && n < 1000",
      requires = "requires k >= 0 && k < 1000")
    assert(outcome.kind != ProofKind.Proved)
  }

  it("does not take one branch's return value for the method's result") {
    val src =
      """class C {
        |public:
        |  var n: Int
        |  def f(k: Int): Int ensures result == 2 { if k > 0 { return 1 } else { return 2 } }
        |}""".stripMargin
    val cls = OnionParser.parse(src).toplevelsList.asScala.collectFirst { case c: AST.ClassDeclaration => c }.get
    val m = (Option(cls.defaultSectionOrNull).toSeq ++ cls.sectionsList.asScala).flatMap(_.membersList.asScala).collectFirst { case m: AST.MethodDeclaration => m }.get
    assert(new OnionContracts().proveEnsures(m, m.ensuresList, List.empty[AST.Expression].asJava, Set("n").asJava,
      new java.util.HashMap[String, AST.MethodDeclaration](), external, new java.util.HashMap[String, String]()).kind != ProofKind.Proved)
  }

  it("proves n = n + k when k is known to be non-negative and the sum cannot overflow") {
    assert(prove("n = n + k", invariant = "n >= 0 && n < 1000", requires = "requires k >= 0 && k < 1000").kind == ProofKind.Proved)
  }

  it("finds the overflow counterexample for n = n + 1 with no bound on n") {
    val result = prove("n = n + 1")
    assert(result.kind == ProofKind.Counterexample)
    assert(result.before.get("n").intValue == Int.MaxValue)
  }

  it("proves n = n + 1 once an invariant keeps n below the maximum") {
    assert(prove("n = n + 1", invariant = "n < 1000000").kind == ProofKind.Proved)
  }

  it("finds the counterexample for n = 0 against n >= old(n)") {
    val result = prove("n = 0")
    assert(result.kind == ProofKind.Counterexample)
    assert(result.before.get("n").intValue > 0)
  }

  it("proves a branch: if k > 0 then raise n else leave it") {
    assert(prove("if k > 0 { n = n + 1 }", invariant = "n < 1000").kind == ProofKind.Proved)
  }

  it("proves n == old(n) for a method that does not write n") {
    assert(prove("", op = "==", history = "n == old(n)").kind == ProofKind.Proved)
  }

  it("says Unsupported for what it does not model (a call), never a guess") {
    assert(prove("println(\"x\")").kind == ProofKind.Unsupported)
  }

  it("models an Int local: val d = k * 2; n = n + d") {
    assert(prove("val d = k * 2\n    n = n + d", invariant = "n >= 0 && n < 1000", requires = "requires k >= 0 && k < 100").kind == ProofKind.Proved)
  }

  it("models a trailing return") {
    assert(prove("n = n + 1\n    return", invariant = "n < 1000").kind == ProofKind.Proved)
  }

  it("refuses a local that shadows a field") {
    assert(prove("val n = 5\n    n = 6").kind == ProofKind.Unsupported)
  }

  private def proveWithHelper(helper: String, body: String, invariant: String = "n >= 0 && n < 1000", fRequires: String = ""): ProofResult = {
    val src =
      s"""class C {
         |  invariant $invariant
         |  history n >= old(n)
         |public:
         |  var n: Int
         |$helper
         |  def f(k: Int): void $fRequires { $body }
         |}""".stripMargin
    val cls = OnionParser.parse(src).toplevelsList.asScala.collectFirst { case c: AST.ClassDeclaration => c }.get
    val methods = (Option(cls.defaultSectionOrNull).toSeq ++ cls.sectionsList.asScala).flatMap(_.membersList.asScala).collect { case m: AST.MethodDeclaration => m }
    new OnionContracts().prove(methods.find(_.name == "f").get, "n", ">=", Set("n").asJava,
      cls.invariantsList, methods.map(m => m.name -> m).toMap.asJava, external)
  }

  it("uses a pure callee's contract: n = n + step(k) is proved once k satisfies step's requires") {
    val helper = "  def step(x: Int): Int\n    requires x >= 0 && x < 100\n    ensures result >= 0 && result < 100\n  { return x }"
    assert(proveWithHelper(helper, "n = n + step(k)", fRequires = "requires k >= 0 && k < 100").kind == ProofKind.Proved)
  }

  it("finds the counterexample when the callee's contract allows a negative result") {
    val helper = "  def step(x: Int): Int\n    requires x >= 0 && x < 100\n    ensures result > -100 && result < 100\n  { return x }"
    assert(proveWithHelper(helper, "n = n + step(k)", fRequires = "requires k >= 0 && k < 100")
      .kind == ProofKind.Counterexample)
  }

  it("does not use a callee that states no contract (Unsupported, never a guess)") {
    val helper = "  def step(x: Int): Int { return x }"
    assert(proveWithHelper(helper, "n = n + step(k)").kind == ProofKind.Unsupported)
  }

  it("refuses the call when the callee's requires can fail at the call site") {
    val helper = "  def step(x: Int): Int\n    requires x >= 0\n    ensures result >= 0\n  { return x }"
    // k is unconstrained, so step's requires (x >= 0) is not established: the call is not understood
    assert(proveWithHelper(helper, "n = n + step(k)").kind == ProofKind.Unsupported)
  }
}
