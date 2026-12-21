package onion.compiler.effects

import org.scalatest.funspec.AnyFunSpec
import scala.jdk.CollectionConverters._

/**
 * Drift guard for the effect walker (issue #356).
 *
 * `EffectInference`'s Collector enumerates typed-AST nodes by hand — this compiler has
 * no generic traversal — so a node added to `TypedAST.on` without a matching walker
 * arm would silently drop the effects under it. This spec scans the source of
 * `TypedAST.on` for every concrete `Term`/`ActionStatement` subclass and fails when
 * one is missing from `EffectInference.handledNodes`.
 */
class EffectWalkerCompletenessSpec extends AnyFunSpec {

  private def declaredNodes: Set[String] = {
    val src = java.nio.file.Files.readAllLines(
      java.nio.file.Path.of("src/main/onion/onion/compiler/TypedAST.on")).asScala.mkString("\n")
    // The parameter list may span lines and contain one level of nested parens
    // (tuple types like `Array[(ClosureLocalBinding, Term)]` in `Try`).
    val decl = """(?s)class\s+([A-Za-z0-9_]+)\s*\((?:[^()]|\([^()]*\))*\)\s*extends\s+(?:TypedAST\.)?(Term|ActionStatement)\(""".r
    decl.findAllMatchIn(src).map(_.group(1)).toSet
  }

  it("the walker handles every Term/ActionStatement node TypedAST declares") {
    val declared = declaredNodes
    assert(declared.nonEmpty, "source scan found no nodes — the regex has rotted")
    val missing = declared -- EffectInference.handledNodes.asScala
    assert(missing.isEmpty,
      s"TypedAST nodes with no walker arm (add them to EffectInference and handledNodes): ${missing.toSeq.sorted.mkString(", ")}")
  }

  it("handledNodes lists no node that TypedAST no longer declares") {
    val declared = declaredNodes
    val stale = EffectInference.handledNodes.asScala.toSet -- declared
    assert(stale.isEmpty,
      s"handledNodes entries with no TypedAST declaration (remove them): ${stale.toSeq.sorted.mkString(", ")}")
  }

  it("the walk written in Onion has an arm for every node handledNodes lists") {
    val src = java.nio.file.Files.readString(
      java.nio.file.Path.of("src/main/onion-late/onion/compiler/effects/OnionEffectWalk.on"))
    val arms = """is TypedAST\.([A-Za-z0-9_]+):""".r.findAllMatchIn(src).map(_.group(1)).toSet
    val missing = EffectInference.handledNodes.asScala.toSet -- arms
    assert(missing.isEmpty,
      s"nodes with no arm in OnionEffectWalk.on (add them there too): ${missing.toSeq.sorted.mkString(", ")}")
  }
}
