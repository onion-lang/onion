package onion.compiler

import onion.compiler.parser.JJOnionParser

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.collection.mutable
import scala.io.Source
import scala.jdk.CollectionConverters._

/**
 * The walks over the untyped AST that typing relies on are written in Onion
 * (`OnionAstScans`, a late source); the Scala stand-in is gone. This spec runs them at
 * every node of every Onion source in the repository and checks what can be checked
 * without a second implementation: each walk answers, the children and closures it
 * reports lie inside the node, and a second run answers the same.
 */
class AstScansParitySpec extends AnyFunSpec {

  private def under(dir: String): Seq[File] = {
    def walk(f: File): Seq[File] =
      if (f.isDirectory) Option(f.listFiles()).getOrElse(Array.empty[File]).toSeq.sortBy(_.getName).flatMap(walk)
      else if (f.getName.endsWith(".on")) Seq(f) else Nil
    walk(new File(dir))
  }

  /** Every node of a tree, declarations included (which the executable child visitor never enters). */
  private def nodes(root: Any): Seq[AST.Node] = {
    val out = mutable.ArrayBuffer[AST.Node]()
    def visit(x: Any): Unit = x match {
      case n: AST.Node => out += n; n.components().foreach(visit)
      case n: AST.Tree => n.components().foreach(visit)
      case xs: java.lang.Iterable[?] => xs.forEach(x => visit(x))
      case xs: Iterable[?] => xs.foreach(visit)
      case p: Product => p.productIterator.foreach(visit)
      case _ => ()
    }
    visit(root)
    out.toSeq
  }

  private def same(a: Seq[AnyRef], b: Seq[AnyRef]): Boolean =
    a.length == b.length && a.lazyZip(b).forall(_ eq _)

  describe("the AST walks written in Onion") {
    val scans = new OnionAstScans()

    Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late").foreach { dir =>
      val files = under(dir)
      it(s"$dir: finds sources") { assert(files.nonEmpty) }
      files.foreach { f =>
        it(s"${f.getPath}: children, closures, returns and captured names answer at every node") {
          val code = Source.fromFile(f, "UTF-8").mkString
          val parsed =
            try Some(new JJOnionParser(new StringReader(code)).unit())
            catch { case _: onion.compiler.parser.ParseException => None }
          parsed.foreach { unit =>
            nodes(unit).foreach { node =>
              val inside = nodes(node).drop(1)
              def within(xs: Seq[AnyRef]) = xs.forall(x => inside.exists(_ eq x))
              val first = mutable.ArrayBuffer[AST.Node]()
              scans.visitChildren(node, first += _)
              val second = mutable.ArrayBuffer[AST.Node]()
              scans.visitChildren(node, second += _)
              assert(same(first.toSeq, second.toSeq), s"children of ${node.getClass.getSimpleName} at ${node.location}")
              assert(within(first.toSeq), s"children of ${node.getClass.getSimpleName} at ${node.location} lie inside it")

              val closures = scans.closures(node).asScala.toSeq
              assert(closures.forall(_.isInstanceOf[AST.ClosureExpression]) && within(closures.filterNot(_ eq node)),
                s"closures in ${node.getClass.getSimpleName} at ${node.location}")

              val hasReturn = scans.containsReturn(node)
              assert(!hasReturn || node.isInstanceOf[AST.ReturnExpression] || inside.exists(_.isInstanceOf[AST.ReturnExpression]),
                s"a return in ${node.getClass.getSimpleName} at ${node.location}")

              node match {
                case block: AST.BlockExpression =>
                  val firstName = block.elementsList.asScala.toList.collectFirst { case d: AST.LocalVariableDeclaration => d.name }.toSet
                  Seq(Set.empty[String], firstName).foreach { parameters =>
                    val once = scans.captured(block.elementsList, parameters.asJava).asScala.toSet
                    assert(once == scans.captured(block.elementsList, parameters.asJava).asScala.toSet,
                      s"captured names in the block at ${block.location}")
                  }
                case _ => ()
              }
            }
          }
        }
      }
    }
  }
}
