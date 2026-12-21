package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext
import onion.compiler.toolbox.Boxing

private[typing] final case class ResolvedMethodTarget(
  term: Term,
  targetType: ObjectType
)

private[compiler] final class MethodTargetTypingSupport(private val bodyContext: TypingBodyContext) {

  private lazy val inOnion: MethodTargetOps = MemberAccesses.targets(new MethodTargetHost(bodyContext))
  private def viaOnion: MethodTargetOps = if (StandIns.forced) null else inOnion

  private def fromOnion(r: Array[AnyRef]): Option[ResolvedMethodTarget] =
    if (r == null) None else Some(ResolvedMethodTarget(r(0).asInstanceOf[Term], r(1).asInstanceOf[ObjectType]))

  def normalizeMethodCallTarget(node: AST.MethodCall, target: Term): Option[ResolvedMethodTarget] = viaOnion match {
    case null => standInNormalizeMethodCallTarget(node, target)
    case onion => fromOnion(onion.normalizeMethodCallTarget(node, target))
  }

  def normalizeSafeMethodCallTarget(node: AST.SafeMethodCall, target: Term): Option[ResolvedMethodTarget] = viaOnion match {
    case null => standInNormalizeSafeMethodCallTarget(node, target)
    case onion => fromOnion(onion.normalizeSafeMethodCallTarget(node, target))
  }

  def standInNormalizeMethodCallTarget(
    node: AST.MethodCall,
    target: Term
  ): Option[ResolvedMethodTarget] =
    target.`type` match {
      // A bare [T] ranges over nullable types, so its values can't be
      // dereferenced until null is excluded (Platform variables from Java
      // classes stay permissive)
      case tv: TypeVariableType if tv.nullability == Nullability.Nullable =>
        bodyContext.report(TYPE_PARAMETER_MAY_BE_NULL, node, tv.displayName)
        None
      case nullable: NullableType =>
        bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName)
        None
      case targetType =>
        resolve(node, node.name, target, targetType, isNullablePrimitive = false)
    }

  /** `?.` accepts a nullable receiver: the call is typed against the inner type. */
  def standInNormalizeSafeMethodCallTarget(
    node: AST.SafeMethodCall,
    target: Term
  ): Option[ResolvedMethodTarget] = {
    val (targetType, isNullablePrimitive) = target.`type` match {
      case nullableType: NullableType => (nullableType.innerType, true)
      case other => (other, false)
    }
    resolve(node, node.name, target, targetType, isNullablePrimitive)
  }

  /** The `bind` the rewriter makes from a bare statement of a `do[M]` block: its closure
   *  parameter is the reserved `AST.DoStatementParameter`. */
  private def isDoStatementBind(node: AST.Node, name: String): Boolean =
    name == "bind" && (node match {
      case AST.MethodCall(_, _, _, List(AST.ClosureExpression(_, _, _, List(arg), _, _)), _) => arg.name == AST.DoStatementParameter
      case _ => false
    })

  /** The `bind`/`map` the rewriter makes from `x <- e` (or the final `map` before `yield`)
   *  of a `do[M]` block (#3124). */
  private def isDoBindStep(node: AST.Node, name: String): Boolean =
    (name == "bind" || name == "map") && (node match {
      case AST.MethodCall(_, _, _, List(c: AST.ClosureExpression), _) => c.isDoStep
      case _ => false
    })

  /** A `do[M]` step whose value is a class that is not an `M` (`x <- [1, 2]` in `do[Option]`):
   *  its `bind`/`map` would be the other monad's, and the block would silently yield a value of
   *  that type (#3415). A type variable, or an `M` that does not resolve, is not judged here. */
  private def isStepOfAnotherMonad(node: AST.Node, name: String, receiver: ObjectType): Boolean =
    (name == "bind" || name == "map") && (node match {
      case AST.MethodCall(_, _, _, List(c: AST.ClosureExpression), _) if c.doMonad != null =>
        (bodyContext.mapper.resolveNode(c.doMonad), receiver) match {
          case (monad: ClassType, recv: ClassType)
              if !monad.isInstanceOf[TypeVariableType] && !recv.isInstanceOf[TypeVariableType] =>
            !conformsByName(recv, erasedName(monad), new java.util.HashSet[String]())
          case _ => false
        }
      case _ => false
    })

  private def erasedName(t: ClassType): String = t match {
    case a: AppliedClassType => a.raw.name
    case c => c.name
  }

  private def conformsByName(t: ClassType, target: String, seen: java.util.Set[String]): Boolean =
    t != null && seen.add(erasedName(t)) && (erasedName(t) == target ||
      conformsByName(t.superClass, target, seen) || t.interfaces.exists(conformsByName(_, target, seen)))

  /** The receiver a method can be looked up on: an object type as is, a primitive boxed, a wildcard through its upper bound. */
  private def resolve(node: AST.Node, name: String, target: Term, targetType: Type, isNullablePrimitive: Boolean): Option[ResolvedMethodTarget] =
    targetType match {
      case objType: ObjectType =>
        if (isStepOfAnotherMonad(node, name, objType)) {
          val hint = if (isDoStatementBind(node, name)) SemanticErrorReporter.DoStatementVoidHint else SemanticErrorReporter.DoBindVoidHint
          bodyContext.report(DO_STEP_NOT_MONAD, node, objType, hint)
          None
        } else Some(ResolvedMethodTarget(target, objType))
      case basicType: BasicType =>
        if (basicType == BasicType.VOID) {
          if (isDoStatementBind(node, name))
            bodyContext.report(DO_STEP_NOT_MONAD, node, basicType, SemanticErrorReporter.DoStatementVoidHint)
          else if (isDoBindStep(node, name))
            bodyContext.report(DO_STEP_NOT_MONAD, node, basicType, SemanticErrorReporter.DoBindVoidHint)
          else
            bodyContext.report(CANNOT_CALL_METHOD_ON_PRIMITIVE, node, basicType, name)
          None
        } else if (isNullablePrimitive) {
          // A nullable primitive (e.g. Int?) is already a boxed value at runtime,
          // so retype the target to the boxed class instead of boxing it again
          // (boxing a NullableType-typed term crashes: "not a boxable type").
          val boxedType = Boxing.boxedType(bodyContext.table, basicType).asInstanceOf[ObjectType]
          Some(ResolvedMethodTarget(new AsInstanceOf(target, boxedType), boxedType))
        } else {
          val boxed = Boxing.boxing(bodyContext.table, target)
          Some(ResolvedMethodTarget(boxed, boxed.`type`.asInstanceOf[ObjectType]))
        }
      case wildcardType: WildcardType =>
        wildcardType.upperBound match {
          case objType: ObjectType =>
            Some(ResolvedMethodTarget(new AsInstanceOf(target, objType), objType))
          case _ =>
            bodyContext.report(INVALID_METHOD_CALL_TARGET, node, target.`type`)
            None
        }
      case _ =>
        bodyContext.report(INVALID_METHOD_CALL_TARGET, node, target.`type`)
        None
    }
}
