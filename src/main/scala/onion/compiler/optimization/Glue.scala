package onion.compiler.optimization

import onion.compiler.{AST, CompileWarning, Location, TermWalk, TypedAST, WarningCategory}
import onion.compiler.toolbox.Message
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

  /** The highest local slot in the method's frame; -1 when it has no frame, or an empty one. */
  def maxFrameIndex(method: TypedAST.MethodDefinition): Int = {
    val frame = method.getFrame
    if (frame == null || frame.entries.isEmpty) -1 else frame.entries.map(_.index).max
  }

  /** Registers one temp slot per parameter, starting at `offset`, for a tail call's new arguments. */
  def setTcoLoopVars(method: TypedAST.MethodDefinition, offset: Int): Unit =
    method.setTcoLoopVars(method.arguments.indices.map(i => (offset + i, method.arguments(i))))

  def boxedClassName(primitive: TypedAST.BasicType): String = Boxing.boxedClassName(primitive).orNull

  /** `body` and every statement and term beneath it (closures not entered), in walk order. */
  def nodes(body: TypedAST.StatementBlock): java.util.List[AnyRef] = {
    val all = new java.util.ArrayList[AnyRef]()
    TermWalk.existsIn(body) { node => all.add(node); false }
    all
  }

  def message(key: String, arguments: java.util.List[AnyRef]): String = Message(key, arguments.asScala.toArray[Any])

  /** A W0016: a `@TailRecursive` method that stays recursive. */
  def warning(sourceFile: String, location: Location, message: String): CompileWarning =
    CompileWarning(sourceFile, location, WarningCategory.IneffectiveTailRecursive, message)

  def addMethod(classDef: TypedAST.ClassDefinition, method: TypedAST.MethodDefinition): Unit = classDef.methods_.add(method)

  /** The private static method a mutual-recursion group is merged into: the group's parameters, then the state. */
  def stateMachineMethod(classDef: TypedAST.ClassDefinition, name: String, paramTypes: Array[TypedAST.Type],
                         returnType: TypedAST.Type, body: TypedAST.StatementBlock): TypedAST.MethodDefinition =
    new TypedAST.MethodDefinition(
      location = null,
      modifier = AST.M_PRIVATE | AST.M_STATIC,
      classType = classDef,
      name = name,
      arguments = paramTypes :+ TypedAST.BasicType.INT,
      returnType = returnType,
      block = body,
      typeParameters = Array(),
      throwsTypes = Array(),
      vararg = false,
      annotations = scala.collection.immutable.Set.empty
    )

  /** `state == id`, the state being the local at `stateIndex`. */
  def stateIs(stateIndex: Int, id: Int): TypedAST.Term =
    new TypedAST.BinaryTerm(null, TypedAST.BinaryTerm.Kind.EQUAL, TypedAST.BasicType.BOOLEAN,
      new TypedAST.RefLocal(null, 0, stateIndex, TypedAST.BasicType.INT), new TypedAST.IntValue(null, id))
}
