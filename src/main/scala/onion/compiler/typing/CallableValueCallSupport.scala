package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

private[compiler] final class CallableValueCallSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping
) {
  private def hasCallMethod(tp: Type): Boolean = tp match {
    case objType: ObjectType => objType.methods("call").nonEmpty
    case _ => false
  }

  /** The Onion code (`OnionCallableValues.on`); `-Donion.callables=scala` forces the stand-in below. */
  private val inOnion: CallableValues = CallableValues.create(new CallableHost(bodyContext, calls))
  private def onion: CallableValues = if (inOnion == null || StandIns.forced) null else inOnion

  def resolveCallableValue(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): MethodFallbackLookup[Term] =
    if (onion != null) onion.resolve(node, params, context, expected).asInstanceOf[MethodFallbackLookup[Term]]
    else standInResolveCallableValue(node, params, context, expected)

  private def standInResolveCallableValue(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): MethodFallbackLookup[Term] = {
    if (node.typeArgs.nonEmpty) return MethodFallbackLookup.NotFound

    def callOnTarget(target: Term, targetType: ObjectType): MethodFallbackLookup[Term] = {
      if (targetType.methods("call").isEmpty) return MethodFallbackLookup.NotFound
      val callNode = new AST.MethodCall(node.location, new AST.Id(node.location, node.name), "call", node.args, Nil)
      calls.typeMethodCallOnObject(callNode, target, targetType, params, context, expected) match {
        case Some(term) => MethodFallbackLookup.Found(term)
        case None => MethodFallbackLookup.Error
      }
    }

    // A nullable local/field whose inner type is a genuinely callable value
    // (e.g. `f: Function1[A, B]?`) is dereferenced by `f(x)` exactly like the
    // equivalent explicit `f.call(x)`, which already reports NULLABLE_MEMBER_ACCESS
    // via MethodTargetTypingSupport.normalizeMethodCallTarget -- mirror that here
    // instead of silently falling through to a misleading "method not found".
    def reportNullable(nullable: NullableType): MethodFallbackLookup[Term] = {
      bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName)
      MethodFallbackLookup.Error
    }

    val local = context.lookup(node.name)
    if (local != null) {
      context.recordUsage(node.name)
      // A null check narrows `g: (A -> B)?` for `g(x)` as it does for `g.call(x)` (#3493).
      val effective = context.getEffectiveType(node.name)
      effective match
        case targetType: ObjectType =>
          val ref: Term = if (effective != local.tp) new AsInstanceOf(new RefLocal(local), targetType) else new RefLocal(local)
          return callOnTarget(ref, targetType)
        case nullable: NullableType if hasCallMethod(nullable.innerType) => return reportNullable(nullable)
        case _ => return MethodFallbackLookup.NotFound
    }

    locally {
      val owner = bodyContext.definition
      val field = MemberAccess.findField(owner, node.name)
      if (field != null && MemberAccess.isMemberAccessible(field, owner) &&
          (!context.isStatic || (field.modifier & AST.M_STATIC) != 0)) {
        val fieldTerm: Term =
          if ((field.modifier & AST.M_STATIC) != 0) new RefStaticField(node.location, owner, field)
          else new RefField(if (context.isClosure) new OuterThis(owner) else new This(owner), field)
        // A top-level `var` lives as a static field of the top-level class and is
        // flow-narrowed by a null check, as a bare `v` or `v.call(x)` is (#3493).
        val topLevelVarNarrowing =
          if ((field.modifier & AST.M_STATIC) != 0 && bodyContext.topLevelClass.contains(field.affiliation))
            context.getFlowNarrowing(node.name)
          else None
        context.getFieldNarrowing(node.name).orElse(topLevelVarNarrowing).getOrElse(field.`type`) match
          case targetType: ObjectType =>
            val ref: Term = if (targetType != field.`type`) new AsInstanceOf(fieldTerm, targetType) else fieldTerm
            return callOnTarget(ref, targetType)
          case nullable: NullableType if hasCallMethod(nullable.innerType) => return reportNullable(nullable)
          case _ =>
      }
    }

    MethodFallbackLookup.NotFound
  }
}
