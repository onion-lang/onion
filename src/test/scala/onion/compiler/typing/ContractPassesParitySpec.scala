package onion.compiler.typing

import onion.compiler.AST
import org.scalatest.funspec.AnyFunSpec
import scala.collection.mutable
import scala.util.Random

/**
 * Typing's contract passes are written in Onion (`OnionContractPasses`, a late source); the
 * Scala passes keep their bodies as the stand-in. The whole suite under
 * `-Donion.standins=check` compares what they report; this spec covers the shapes the suite
 * seldom writes: random history clauses, and random default-argument jobs with cycles,
 * same-named overloads and chains of held-back defaults.
 */
class ContractPassesParitySpec extends AnyFunSpec {
  private val inOnion = ContractPasses.inOnion

  private def expression(random: Random, depth: Int): AST.Expression = {
    val names = Seq("n", "m")
    def field(): AST.Expression = random.nextInt(3) match {
      case 0 => AST.Id(null, names(random.nextInt(2)))
      case 1 => AST.UnqualifiedFieldReference(null, names(random.nextInt(2)))
      case _ => AST.MemberSelection(null, AST.CurrentInstance(null), names(random.nextInt(2)))
    }
    def side(): AST.Expression = random.nextInt(6) match {
      case 0 | 1 => field()
      case 2 => AST.UnqualifiedMethodCall(null, "old", List(field()))
      case 3 => AST.Addition(null, AST.UnqualifiedMethodCall(null, "old", List(field())), AST.IntegerLiteral(null, random.nextInt(5) - 2))
      case 4 => AST.Subtraction(null, AST.UnqualifiedMethodCall(null, "old", List(field())), AST.IntegerLiteral(null, random.nextInt(5) - 2))
      case _ => AST.IntegerLiteral(null, random.nextInt(3))
    }
    if (depth > 0 && random.nextInt(3) == 0) AST.LogicalAnd(null, expression(random, depth - 1), expression(random, depth - 1))
    else {
      val (l, r) = (side(), side())
      random.nextInt(7) match {
        case 0 => AST.GreaterOrEqual(null, l, r)
        case 1 => AST.LessOrEqual(null, l, r)
        case 2 => AST.Equal(null, l, r)
        case 3 => AST.GreaterThan(null, l, r)
        case 4 => AST.LessThan(null, l, r)
        case 5 => AST.NotEqual(null, l, r)
        case _ => AST.Addition(null, l, r)
      }
    }
  }

  describe("history shapes") {
    it("classify and list the plain relations as the stand-in does") {
      assert(inOnion != null, "the Onion contract passes are not on the classpath")
      val random = new Random(2557)
      for (_ <- 1 to 20000) {
        val e = expression(random, 3)
        val expected = HistoryPreorder.standInClassify(e) match {
          case HistoryPreorder.Unknown         => null
          case HistoryPreorder.Preorder        => ""
          case HistoryPreorder.NotPreorder(r)  => r
        }
        assert(inOnion.classifyHistory(e) == expected, s"classify $e")
        val pairs = HistoryPreorder.standInSimpleRelations(e).flatMap { case (f, op) => Seq(f, op) }
        assert(inOnion.simpleRelations(e).toSeq == pairs, s"relations of $e")
      }
    }
  }

  describe("the order defaults are typed in") {
    it("holds back, marks and runs the jobs as the stand-in does") {
      assert(inOnion != null, "the Onion contract passes are not on the classpath")
      val random = new Random(2653)
      val functions = Seq("a", "b", "c", "d", "e")
      val globals = Seq("x", "y")
      for (_ <- 1 to 5000) {
        val count = 1 + random.nextInt(8)
        def jobs(events: mutable.Buffer[String]): Seq[(Int, DefaultScheduling.Job)] =
          (0 until count).map { i =>
            val r = new Random(i * 7919L + count)
            val mentions = (functions ++ globals).filter(_ => r.nextInt(4) == 0).toSet
            val name = functions(r.nextInt(functions.size))
            i -> DefaultScheduling.Job(name, mentions, mentions & globals.toSet,
              (roots, via) => events += s"hold $i ${roots.mkString(",")} / ${via.mkString(",")}",
              () => events += s"run $i")
          }
        val seed = random.nextLong()
        def shuffled(events: mutable.Buffer[String]) = { val r = new Random(seed); r.shuffle(jobs(events)) }
        val byOnion = mutable.Buffer[String]()
        val byScala = mutable.Buffer[String]()
        DefaultScheduling.run(shuffled(byOnion))(u => byOnion += s"enter $u")
        DefaultScheduling.standInRun(shuffled(byScala))(u => byScala += s"enter $u")
        assert(byOnion == byScala)
      }
    }
  }
}
