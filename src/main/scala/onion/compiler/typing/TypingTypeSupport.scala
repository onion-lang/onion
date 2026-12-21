package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

import collection.mutable.{Buffer, Set => MutableSet}
import scala.jdk.CollectionConverters.*

/**
 * Reading written types and declaring type parameters. Written in Onion
 * (`OnionTypeNodes.on`, through [[TypeNodeHost]]).
 */
final class TypingTypeSupport(private val typing: Typing) {
  private val typeNodes: TypeNodeResolution = TypeNodeResolution.create(new TypeNodeHost(typing))
  private def inOnion: TypeNodeResolution = typeNodes

  def typesOf(arguments: List[AST.Argument]): Option[List[Type]] =
    Option(inOnion.typesOf(arguments.asJava)).map(_.toList)

  def mapFrom(typeNode: AST.TypeNode): Option[Type] = mapFrom(typeNode, typing.mapper_)

  /** Resolves a type node; reports CLASS_NOT_FOUND itself, so callers only handle absence. */
  def mapFrom(typeNode: AST.TypeNode, mapper: NameResolver): Option[Type] =
    mapFrom(typeNode, mapper, banRaw = false)

  def mapFromExtensionReceiver(typeNode: AST.TypeNode): Option[Type] =
    mapFromExtensionReceiver(typeNode, typing.mapper_)

  /**
   * Resolves an `extension` block's receiver type, same as `mapFrom`, but with a
   * dedicated hint for the common mistake of writing `extension List[T] { ... }`
   * as if `T` were a fresh type parameter (mirroring `class Box[T]`/`record R[T]`
   * syntax). `extension_decl` (grammar/JJOnionParser.jj) has no leading `[T]`
   * parameter list of its own, so `T` resolves as an ordinary (here,
   * unresolvable) type reference, and the receiver as a whole then fails with
   * only the generic "type List[T] is not found. Check spelling or add an
   * import." -- actively misleading, since `List` plainly exists. When the
   * receiver is exactly that shape (a parameterized type over an otherwise-known
   * generic class, with an unresolvable bare type argument), reports
   * CLASS_NOT_FOUND with an extra hint naming the two real options: a raw
   * `extension List { ... }` (every instantiation, erasure-based) or a concrete
   * `extension List[Int] { ... }` (one specific instantiation).
   *
   * Shared by `TypingOutlinePass` and `DeclarationBodySupport`, which both
   * independently resolve the same receiver type, so both reports carry the hint.
   */
  def mapFromExtensionReceiver(typeNode: AST.TypeNode, mapper: NameResolver): Option[Type] =
    Option(inOnion.mapFromExtensionReceiver(typeNode, mapper))

  def mapFrom(typeNode: AST.TypeNode, mapper: NameResolver, banRaw: Boolean): Option[Type] =
    Option(inOnion.mapFrom(typeNode, mapper, banRaw))

  /**
   * Walks a source type descriptor and reports RAW_TYPE_NOT_ALLOWED for every
   * bare reference to a generic type. A reference wrapped in a
   * `ParameterizedType` (its component) is applied and thus fine; its arguments
   * are still checked recursively. Type variables and already-applied types are
   * not raw.
   */
  private def reportRawTypes(node: AST.TypeNode, desc: AST.TypeDescriptor, mapper: NameResolver): Unit =
    desc match {
      case ref: AST.ReferenceType =>
        mapper.map(ref) match {
          case ct: ClassType
            if !ct.isInstanceOf[TypedAST.TypeVariableType]
              && !ct.isInstanceOf[TypedAST.AppliedClassType]
              && ct.typeParameters.nonEmpty =>
            typing.report(RAW_TYPE_NOT_ALLOWED, node, ref.name)
          case _ =>
        }
      case AST.ParameterizedType(_, params) =>
        params.foreach(reportRawTypes(node, _, mapper))
      case AST.ArrayType(component) =>
        reportRawTypes(node, component, mapper)
      case AST.NullableType(inner) =>
        reportRawTypes(node, inner, mapper)
      case AST.FunctionType(params, result) =>
        params.foreach(reportRawTypes(node, _, mapper))
        reportRawTypes(node, result, mapper)
      case AST.WildcardType(upper, lower) =>
        upper.foreach(reportRawTypes(node, _, mapper))
        lower.foreach(reportRawTypes(node, _, mapper))
      case _ =>
    }

  inline def openTypeParams[A](scope: TypeParamScope)(inline block: A): A = {
    val prev = typing.typeParams_
    // Most openings add nothing (a method without type parameters inside a class without
    // them); `++` then returns the same scope, and there is nothing to switch.
    if (scope eq prev) block
    else {
      typing.setTypeParams(scope)
      try block
      finally typing.setTypeParams(prev)
    }
  }

  def createTypeParams(nodes: List[AST.TypeParameter]): Seq[TypeParam] =
    inOnion.createTypeParams(nodes.asJava).asScala.toSeq

  /** Bound check for type arguments inferred from `new C(args)` (#2539); explicit ones are checked where the type is read. */
  def checkInferredTypeArgumentBounds(typeNode: AST.TypeNode, applied: TypedAST.AppliedClassType): Unit =
    inOnion.checkInferredTypeArgumentBounds(typeNode, applied)

}
