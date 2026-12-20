package onion.compiler.optimization

import onion.compiler.TypedAST
import onion.compiler.toolbox.Boxing

import scala.jdk.CollectionConverters._

/**
 * What the optimizations written in Onion need from Scala: views of Scala collections
 * and the parts of the typed tree that take or give one. It goes when the typed tree
 * itself is written in Onion.
 */
object Glue {
  def seq[A](items: java.util.List[A]): Seq[A] = items.asScala.toList

  def methods(classDef: TypedAST.ClassDefinition): java.util.List[TypedAST.Method] = classDef.methods.asJava

  /**
   * `@TailRecursive` methods that tail-call each other in a cycle. The mutual recursion
   * pass owns these; a lone self-recursive one is an ordinary loop.
   */
  def mutualRecursionMembers(classDef: TypedAST.ClassDefinition): java.util.List[TypedAST.MethodDefinition] = {
    val annotated = classDef.methods.collect {
      case m: TypedAST.MethodDefinition if m.annotations.contains("TailRecursive") => m
    }
    if (annotated.size < 2) java.util.Collections.emptyList()
    else {
      val graph = TailCallGraphAnalysis.buildCallGraph(annotated)
      StronglyConnectedComponents
        .findSCCs(annotated, m => graph.getOrElse(m, Set.empty))
        .filter(_.size > 1)
        .flatten
        .asJava
    }
  }

  /** The highest local slot in the method's frame; -1 when it has no frame, or an empty one. */
  def maxFrameIndex(method: TypedAST.MethodDefinition): Int = {
    val frame = method.getFrame
    if (frame == null || frame.entries.isEmpty) -1 else frame.entries.map(_.index).max
  }

  /** Registers one temp slot per parameter, starting at `offset`, for a tail call's new arguments. */
  def setTcoLoopVars(method: TypedAST.MethodDefinition, offset: Int): Unit =
    method.setTcoLoopVars(method.arguments.indices.map(i => (offset + i, method.arguments(i))))

  def boxedClassName(primitive: TypedAST.BasicType): String = Boxing.boxedClassName(primitive).orNull
}
