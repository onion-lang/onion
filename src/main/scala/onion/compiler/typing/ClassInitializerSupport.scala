package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import scala.collection.mutable.Buffer
import scala.jdk.CollectionConverters.*

/** Field initializers. Written in Onion (`OnionTopLevel.on`, through [[ClassInitializers]]). */
private[compiler] final class ClassInitializerSupport(
  typing: Typing,
  typed: (AST.Expression, LocalContext, Type) => Option[Term],
  processAssignable: (AST.Node, Type, Term) => Term
) {
  def collectFieldInitializer(
    node: AST.FieldDeclaration,
    definition: ClassDefinition,
    instanceInitializers: Buffer[ActionStatement],
    staticInitializers: Buffer[ActionStatement]
  ): Unit =
    typing.kernelNodeOf[FieldDefinition](node).foreach { field =>
      collectInitializer(node.modifiers, node.init, field, definition, instanceInitializers, staticInitializers)
    }

  def collectDelegatedFieldInitializer(
    node: AST.DelegatedFieldDeclaration,
    definition: ClassDefinition,
    instanceInitializers: Buffer[ActionStatement],
    staticInitializers: Buffer[ActionStatement]
  ): Unit =
    typing.kernelNodeOf[FieldDefinition](node).foreach { field =>
      collectInitializer(node.modifiers, node.init, field, definition, instanceInitializers, staticInitializers)
    }

  private def host = new ClassInitializerHost(typed, processAssignable)

  def injectInstanceInitializers(classDef: ClassDefinition, initializers: Seq[ActionStatement]): Unit = {
    TopLevelParts.classInitializersInOnion.injectInstanceInitializers(host, classDef, new java.util.ArrayList(initializers.asJava))
  }

  private def collectInitializer(
    modifiers: Int,
    init: AST.Expression,
    field: FieldDefinition,
    definition: ClassDefinition,
    instanceInitializers: Buffer[ActionStatement],
    staticInitializers: Buffer[ActionStatement]
  ): Unit = {
    TopLevelParts.classInitializersInOnion.collectInitializer(host, modifiers, init, field, definition, instanceInitializers.asJava, staticInitializers.asJava)
  }

}
