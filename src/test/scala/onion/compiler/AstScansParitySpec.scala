package onion.compiler

import onion.compiler.parser.JJOnionParser

import java.io.{File, StringReader}
import org.scalatest.funspec.AnyFunSpec
import scala.collection.mutable
import scala.io.Source
import scala.jdk.CollectionConverters._

/**
 * The walks over the untyped AST that typing relies on are written in Onion
 * (`OnionAstScans`, a late source). `ASTWalk` and `CapturedVariableScanner` keep their
 * Scala bodies as the stand-in in the build step that compiles it, so the two must answer
 * the same for every node: a difference would box other variables in the compiler's own
 * late sources than in a user's program. This spec compares them at every node of every
 * Onion source in the repository.
 */
class AstScansParitySpec extends AnyFunSpec {

  private def under(dir: String): Seq[File] = {
    def walk(f: File): Seq[File] =
      if (f.isDirectory) Option(f.listFiles()).getOrElse(Array.empty[File]).toSeq.sortBy(_.getName).flatMap(walk)
      else if (f.getName.endsWith(".on")) Seq(f) else Nil
    walk(new File(dir))
  }

  /** Every node of a tree, declarations included (which `ASTWalk` itself never enters). */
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

  private def same(a: Seq[AnyRef], b: Seq[AnyRef]): Boolean =
    a.length == b.length && a.lazyZip(b).forall(_ eq _)

  describe("the AST walks written in Onion match the Scala stand-in") {
    val scans = AstScans.available
    it("are the walks this build runs") {
      assert(scans != null, "onion.compiler.OnionAstScans is not on the classpath")
    }

    Seq("run", "src/test/run", "src/main/onion", "src/main/onion-late").foreach { dir =>
      val files = under(dir)
      it(s"$dir: finds sources") { assert(files.nonEmpty) }
      files.foreach { f =>
        it(s"${f.getPath}: the same children, closures, returns and captured names at every node") {
          val code = Source.fromFile(f, "UTF-8").mkString
          val parsed =
            try Some(new JJOnionParser(new StringReader(code)).unit())
            catch { case _: onion.compiler.parser.ParseException => None }
          parsed.foreach { unit =>
            nodes(unit).foreach { node =>
              val expected = mutable.ArrayBuffer[AST.Node]()
              ASTWalk.standIn(node)(expected += _)
              val actual = mutable.ArrayBuffer[AST.Node]()
              scans.visitChildren(node, actual += _)
              assert(same(expected.toSeq, actual.toSeq), s"children of ${node.getClass.getSimpleName} at ${node.location}")

              assert(same(CapturedVariableScanner.findClosures(node), scans.closures(node).asScala.toSeq),
                s"closures in ${node.getClass.getSimpleName} at ${node.location}")

              assert(typing.ReturnNodeDetector.standIn(node) == scans.containsReturn(node),
                s"a return in ${node.getClass.getSimpleName} at ${node.location}")

              node match {
                case block: AST.BlockExpression =>
                  val first = block.elements.collectFirst { case d: AST.LocalVariableDeclaration => d.name }.toSet
                  Seq(Set.empty[String], first).foreach { parameters =>
                    assert(CapturedVariableScanner.standIn(block.elements, parameters) ==
                      scans.captured(block.elements.asJava, parameters.asJava).asScala.toSet,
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
