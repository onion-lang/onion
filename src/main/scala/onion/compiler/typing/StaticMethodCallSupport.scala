package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

private[compiler] final class StaticMethodCallSupport(
  typing: Typing,
  calls: MethodCallTyping
) {
  private val onion: StaticCalls = MethodCallParts.staticCalls(new MethodCallHost(calls, null, null))

  private def classTypeOf(typeNode: AST.TypeNode): Option[ClassType] =
    typing.mapFrom(typeNode) match {
      case Some(ct: ClassType) => Some(ct)
      case Some(other) =>
        typing.report(INCOMPATIBLE_TYPE, typeNode, typing.rootClass, other)
        None
      case None => None
    }

  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term] =
    Option(onion.typeStaticMemberSelection(node))

  /** `Type::class`: a `Class[Type]` (a generic class is its raw type, as in Java's `List.class`). */
  def typeClassLiteral(node: AST.ClassLiteral): Option[Term] =
    classTypeOf(node.typeRef).map { target =>
      val raw = target match {
        case applied: AppliedClassType => applied.raw
        case other => other
      }
      val classClass = typing.loadRequired("java.lang.Class")
      new ClassLiteral(node.location, raw, AppliedClassType(classClass, List(raw)))
    }

  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    Option(onion.typeStaticMethodCall(node, context, expected))

  /**
   * Static bidirectional inference over the raw call fields, decoupled from the
   * concrete AST node type. Shared by the qualified `C::m(...)` path
   * (AST.StaticMethodCall) and the unqualified `m(...)` path when it resolves to
   * a top-level function, which lives as a static method on the synthetic
   * top-level class (AST.UnqualifiedMethodCall) — issue #232.
   */
  def typeStaticCallWithBidirectionalInferenceCore(
    node: AST.Node,
    name: String,
    argList: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    typeRef: ClassType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int],
    typedArgs: Array[Term] = null
  ): Option[Term] =
    Option(onion.typeStaticCallWithBidirectionalInferenceCore(node, name, argList, typeArgs, typeRef, context, expected, untypedClosureIndices, typedArgs))
}
