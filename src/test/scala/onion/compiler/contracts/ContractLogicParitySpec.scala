package onion.compiler.contracts

import onion.compiler.AST
import onion.compiler.parser.{JJOnionParser, OnionParser}

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.collection.mutable
import scala.io.Source
import scala.jdk.CollectionConverters.*

/**
 * The contract logic is written in Onion (`OnionContracts`, a late source). `ExpressionText`,
 * `ContractText`, `EffectiveContract` and `HistoryProver` keep their Scala bodies as the stand-in
 * in the build step that compiles it, so both must answer alike: the same clause text, the same
 * effective contract, and the same proof or counterexample (the solver's variables are numbered in
 * the same order, so even the counterexample's values agree).
 */
class ContractLogicParitySpec extends AnyFunSpec {
  private val logic = ContractLogic.available

  private def under(dir: String): Seq[File] = {
    def walk(f: File): Seq[File] =
      if (f.isDirectory) Option(f.listFiles()).getOrElse(Array.empty[File]).toSeq.sortBy(_.getName).flatMap(walk)
      else if (f.getName.endsWith(".on")) Seq(f) else Nil
    walk(new File(dir))
  }

  private def nodes(root: Any): Seq[AST.Node] = {
    val out = mutable.ArrayBuffer[AST.Node]()
    def visit(x: Any): Unit = x match {
      case n: AST.Node => out += n; n.asInstanceOf[Product].productIterator.foreach(visit)
      case xs: Iterable[?] => xs.foreach(visit)
      case p: Product => p.productIterator.foreach(visit)
      case _ => ()
    }
    visit(root)
    out.toSeq
  }

  private def answered(o: ProofResult): HistoryProver.Outcome = o.toOutcome

  private def methodsOf(cls: AST.ClassDeclaration): Seq[AST.MethodDeclaration] =
    (cls.defaultSection.toSeq ++ cls.sections).flatMap(_.members).collect { case m: AST.MethodDeclaration => m }

  private def intFieldsOf(cls: AST.ClassDeclaration): Set[String] =
    (cls.defaultSection.toSeq ++ cls.sections).flatMap(_.members).collect {
      case f: AST.FieldDeclaration if f.typeRef != null && f.typeRef.desc == AST.PrimitiveType(AST.KInt) => f.name
    }.toSet

  /** Both provers on every method of `cls`: each Int field's history both ways, and the method's own `ensures`. */
  private def compareClass(cls: AST.ClassDeclaration): Unit = {
    val intFields = intFieldsOf(cls)
    val methods = methodsOf(cls)
    val callees = methods.map(m => m.name -> m).toMap
    methods.foreach { m =>
      for (field <- intFields.toSeq.sorted; op <- Seq(">=", "<=", "==")) {
        val inOnion = answered(logic.prove(m, field, op, intFields.asJava, cls.invariants.asJava, callees.asJava,
          new java.util.HashMap[String, java.util.Map[String, HistoryProver.Callee]]()))
        val inScala = HistoryProver.standInProve(m, field, op, intFields, cls.invariants, callees, Map.empty)
        assert(inOnion == inScala, s"${cls.name}.${m.name}: history $field $op old($field)")
      }
      if (m.ensures.nonEmpty) {
        val inOnion = answered(logic.proveEnsures(m, m.ensures.asJava, cls.invariants.asJava, intFields.asJava, callees.asJava,
          new java.util.HashMap[String, java.util.Map[String, HistoryProver.Callee]](), new java.util.HashMap[String, String]()))
        val inScala = HistoryProver.standInProveEnsures(m, m.ensures, cls.invariants, intFields, callees, Map.empty, Map.empty)
        assert(inOnion == inScala, s"${cls.name}.${m.name}: ensures")
      }
    }
  }

  describe("the contract logic written in Onion matches the Scala stand-in") {
    it("is the logic this build runs") {
      assert(logic != null, "onion.compiler.contracts.OnionContracts is not on the classpath")
    }

    Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late").foreach { dir =>
      under(dir).foreach { f =>
        it(s"${f.getPath}: the same clause text, stored text and proofs") {
          val code = Source.fromFile(f, "UTF-8").mkString
          val parsed =
            try Some(new JJOnionParser(new StringReader(code)).unit())
            catch { case _: _root_.onion.compiler.parser.ParseException => None }
          parsed.foreach { unit =>
            val all = nodes(unit)
            all.foreach {
              case e: AST.Expression =>
                val text = ExpressionText.standIn(e)
                assert(logic.text(e) == text, s"the text of $e")
                if (!text.contains("...")) assert(Option(logic.write(e)) == ContractText.standInWrite(e), s"the stored text of $e")
              case _ =>
            }
            all.foreach {
              case cls: AST.ClassDeclaration if intFieldsOf(cls).nonEmpty => compareClass(cls)
              case _ =>
            }
          }
        }
      }
    }

    // Bodies and contracts the prover understands, and some it refuses, in every combination.
    val bodies = Seq("n = n + k", "n = n - k", "n = n + 1", "n += k", "n -= 1", "n *= 2", "n++", "n--",
      "if k > 0 { n = n + k } else { n = n - 1 }", "val t = n + k\n    n = t", "this.n = n + k * 2",
      "n = -n", "if k > n { n = k }", "n = twice(k)", "n = n + twice(k)", "m = n\n    n = n + 1", "return")
    val invariants = Seq("", "n >= 0 && n < 1000", "n < 1000000", "n >= 0 || m > 0")
    val requires = Seq("", "requires k >= 0 && k < 1000", "requires k > 0", "requires !(k < 0)")
    for (body <- bodies; inv <- invariants; req <- requires) {
      it(s"proves alike: { $body } invariant [$inv] $req") {
        val invLine = if (inv.isEmpty) "" else s"  invariant $inv\n"
        val src =
          s"""class C {
             |$invLine  var n: Int
             |  var m: Int
             |public:
             |  def twice(x: Int): Int requires x >= 0 && x < 100000 ensures result == x * 2 { return x * 2 }
             |  def f(k: Int): void $req { $body }
             |  def g(k: Int): Int $req ensures result >= k { return k + 1 }
             |}""".stripMargin
        val cls = OnionParser.parse(src).toplevels.collectFirst { case c: AST.ClassDeclaration => c }.get
        compareClass(cls)
      }
    }

    it("builds the same effective contract of an override") {
      def exprs(texts: String*): List[AST.Expression] = texts.toList.map(t => ContractText.standInRead(t).get)
      val cases = Seq(
        (exprs("x > 0"), exprs("result > 0"), exprs("x >= 0"), exprs("result >= 0")),
        (Nil, exprs("result > 0"), exprs("x >= 0"), Nil),
        (exprs("x > 0", "x < 10"), Nil, Nil, exprs("result == x")),
        (Nil, Nil, Nil, Nil))
      cases.foreach { case (supR, supE, subR, subE) =>
        val both = logic.effective(supR.asJava, supE.asJava, subR.asJava, subE.asJava)
        val inScala = EffectiveContract.standIn(EffectiveContract.Clauses(supR, supE), EffectiveContract.Clauses(subR, subE))
        assert(EffectiveContract.Effective(Option(both(0)), Option(both(1))) == inScala)
      }
    }

    it("reads a stored clause back alike, and refuses what does not parse") {
      Seq("n >= old(n)", "xs.size() > i", "Math::max(a, b) == c", "!(a && b)", "-x + 1", "\"s\" == t", "x ===", "")
        .foreach(t => assert(Option(logic.read(t)) == ContractText.standInRead(t), t))
    }
  }
}
