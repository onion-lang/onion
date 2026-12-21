package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*
import ArgumentHelpers.isClosureWithUntypedParams

private[compiler] final class StaticMethodCallSupport(
  typing: Typing,
  calls: MethodCallTyping
) {
  private val overloadSupport = new CallOverloadSupport(typing, calls)
  private val part: StaticCalls = MethodCallParts.staticCalls(new MethodCallHost(calls, null, null))
  private def onion: StaticCalls = if (part == null || StandIns.forced) null else part

  private def classTypeOf(typeNode: AST.TypeNode): Option[ClassType] =
    typing.mapFrom(typeNode) match {
      case Some(ct: ClassType) => Some(ct)
      case Some(other) =>
        typing.report(INCOMPATIBLE_TYPE, typeNode, typing.rootClass, other)
        None
      case None => None
    }

  def typeStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term] =
    if (onion != null) Option(onion.typeStaticMemberSelection(node)) else standInStaticMemberSelection(node)

  private def standInStaticMemberSelection(node: AST.StaticMemberSelection): Option[Term] =
    classTypeOf(node.typeRef).flatMap { typeRef =>
      val field = MemberAccess.findField(typeRef, node.name)
      if (field != null) {
        Some(new RefStaticField(typeRef, field))
      } else {
        // `Box::value` where `value` is `static def value: Int = ...`: a zero-arg
        // static method accessed in property style (no parens), mirroring the
        // instance `obj.method` fallback in MemberSelectionResolutionSupport.
        zeroArgStaticMethod(typeRef, node.name) match {
          case Some(method) =>
            if (ensureStaticMethodAccessible(node, method)) Some(new CallStatic(typeRef, method, Array.empty))
            else None
          case None =>
            typing.report(FIELD_NOT_FOUND, node, typeRef, node.name)
            None
        }
      }
    }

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

  private def zeroArgStaticMethod(typeRef: ClassType, name: String): Option[Method] = {
    val candidates = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(typeRef, name, candidates, calls.isStaticMethod)
    candidates.asScala.find(_.arguments.isEmpty)
  }

  def typeStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type = null): Option[Term] =
    if (onion != null) Option(onion.typeStaticMethodCall(node, context, expected)) else standInStaticMethodCall(node, context, expected)

  private def standInStaticMethodCall(node: AST.StaticMethodCall, context: LocalContext, expected: Type): Option[Term] = {
    // `::` is for static members. `s::m()` where `s` is a local variable is almost always an
    // instance call written Java/Kotlin-style with the wrong operator; point at `.` instead of the
    // generic "type s not found" (E0003). But `::` explicitly means "static member of a TYPE", so a
    // real type of that name must win even when a like-named local is in scope — probe type
    // resolution with reporting suppressed and only emit E0071 when the name is NOT a type.
    node.typeRef.desc match {
      case AST.ReferenceType(name, false) if context.lookupOpt(name).isDefined =>
        val resolvesToType = typing.withSuppressedReporting(typing.mapFrom(node.typeRef).isDefined)
        if (!resolvesToType) {
          typing.report(STATIC_CALL_ON_INSTANCE, node.typeRef, name)
          return None
        }
      case _ =>
    }
    val typeRefOpt = classTypeOf(node.typeRef)
    if (typeRefOpt.isEmpty) return None
    val typeRef = typeRefOpt.get

    if (ArgumentHelpers.hasNamedArguments(node.args)) {
      return typeStaticMethodCallWithNamedArgs(node, typeRef, context, expected)
    }

    // Closures with untyped parameters cannot be typed before the target
    // parameter type is known: resolve the method from the other arguments
    // first, then type the closures against the selected parameter types.
    val untypedClosureIndices = node.args.zipWithIndex.collect {
      case (arg, i) if ArgumentHelpers.isClosureWithUntypedParams(arg) => i
    }.toSet
    if (untypedClosureIndices.nonEmpty) {
      return typeStaticCallWithBidirectionalInference(node, typeRef, context, expected, untypedClosureIndices)
    }

    val parameters0 = calls.typedTerms(node.args.toArray, context)
    if (parameters0 == null) {
      None
    } else {
      // Both the explicit-type-argument and the inferred cases go through the
      // boxing-aware applicable-method collection; buildResolvedCall applies
      // node.typeArgs. (A strict findMethod here would reject a primitive
      // argument against a type-variable parameter, e.g. Util::identity[Int](99).)
      val candidates = new JTreeSet[Method](new MethodComparator)
      calls.collectMethodsMatching(typeRef, node.name, candidates, calls.isStaticMethod)
      if (candidates.isEmpty) {
        calls.reportMethodNotFound(node, typeRef, node.name, calls.types(parameters0), calledStatically = true)
        return None
      }

      val applicable0 = overloadSupport.collectStaticApplicables(
        typeRef,
        candidates.asScala,
        node,
        parameters0,
        expected
      )

      // When no candidate applies, an argument that is a generic call may have
      // left its type parameters unbound (-> Object). Re-type such arguments
      // against the single candidate's parameter types so the expected type
      // pins them, then retry the applicability check (issue #232).
      // Java resolves among the accessible overloads only: a private `f(String)` must not hide a
      // public `f(Object)` from a caller outside the class (#2981). When none is accessible the
      // E0013 below stays.
      def accessibleFirst(all: List[ApplicableMethod]): List[ApplicableMethod] = {
        val accessible = all.filter(a => MemberAccess.isMemberAccessible(a.method, typing.currentDefinition))
        if (accessible.nonEmpty) accessible else all
      }
      val (parameters, applicable) = {
        val first =
        if (applicable0.isEmpty)
          calls.retypeArgumentsForExpected(typeRef, node.name, node.args, parameters0, context, calls.isStaticMethod, typeRef) match {
            case Some(newParams) =>
              val reapplicable = overloadSupport.collectStaticApplicables(typeRef, candidates.asScala, node, newParams, expected)
              if (reapplicable.nonEmpty) (newParams, reapplicable) else (parameters0, applicable0)
            case None => (parameters0, applicable0)
          }
        else if (accessibleFirst(applicable0).length == 1 && calls.hasMalleableArgs(node.args)) {
          // `s(List[String])` / `s(Object)` with `Collections::emptyList()`: only `s(Object)`
          // applies until the factory is pinned from the slot, as Java does (#3307, as #2841).
          val only = accessibleFirst(applicable0).head.method
          calls.retypeArgumentsForOverloads(typeRef, node.name, node.args, parameters0, context, calls.isStaticMethod, typeRef,
            (ps, c) => (c ne only) && {
              val r = accessibleFirst(overloadSupport.collectStaticApplicables(typeRef, candidates.asScala, node, ps, expected))
              overloadSupport.selectMostSpecificApplicable(r, argTypes = calls.types(ps)) match {
                case CandidateSelection.Selected(sel) => sel.method eq c
                case _ => false
              }
            }) match {
            case Some(newParams) =>
              (newParams, overloadSupport.collectStaticApplicables(typeRef, candidates.asScala, node, newParams, expected))
            case None => (parameters0, applicable0)
          }
        }
        else (parameters0, applicable0)
        // `unmodifiableList(emptyList())` into a `List[String]`: the target pins T = String before
        // the nested factory has a type argument, so its `List[Object]` fits no candidate. Resolve
        // without the target; the call then gives the factory its type argument from the slot (#3307).
        if (first._2.isEmpty && expected != null && node.args.exists(calls.isNestedGenericCall))
          (first._1, overloadSupport.collectStaticApplicables(typeRef, candidates.asScala, node, first._1, null))
        else first
      }

      def finalizeSelection(selected: ApplicableMethod): Option[Term] = {
        if (!ensureStaticMethodAccessible(node, selected.method)) return None
        val classSubst = TypeSubstitution.classSubstitution(typeRef)
        calls.buildResolvedCall(node, selected.method, parameters, node.typeArgs, classSubst, expected, context)(
          expectedArgs => calls.prepareCallParams(node, node.args, selected.method, parameters, expectedArgs),
          finalParams => new CallStatic(typeRef, selected.method, finalParams)
        )
      }

      if (applicable.isEmpty) {
        val closureIndices = node.args.zipWithIndex.collect {
          case (expr, i) if expr.isInstanceOf[AST.ClosureExpression] => i
        }.toSet
        if (closureIndices.nonEmpty) {
          return typeStaticCallWithBidirectionalInference(node, typeRef, context, expected, closureIndices)
        }
        calls.reportMethodNotFound(node, typeRef, node.name, calls.types(parameters), calledStatically = true)
        None
      } else {
        overloadSupport.selectMostSpecificApplicable(accessibleFirst(applicable), argTypes = calls.types(parameters)) match {
          case CandidateSelection.Selected(selected) =>
            finalizeSelection(selected)
          case CandidateSelection.Ambiguous(first, second) =>
            calls.reportAmbiguousMethod(node, first.method, second.method, node.name, calls.types(parameters))
            None
          case CandidateSelection.NoMatch =>
            calls.reportMethodNotFound(node, typeRef, node.name, calls.types(parameters), calledStatically = true)
            None
        }
      }
    }
  }

  private def typeStaticCallWithBidirectionalInference(
    node: AST.StaticMethodCall,
    typeRef: ClassType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Term] =
    typeStaticCallWithBidirectionalInferenceCore(
      node, node.name, node.args, node.typeArgs, typeRef, context, expected, untypedClosureIndices
    )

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
    if (onion != null)
      Option(onion.typeStaticCallWithBidirectionalInferenceCore(node, name, argList, typeArgs, typeRef, context, expected, untypedClosureIndices, typedArgs))
    else standInBidirectionalCore(node, name, argList, typeArgs, typeRef, context, expected, untypedClosureIndices, typedArgs)

  private def standInBidirectionalCore(
    node: AST.Node,
    name: String,
    argList: List[AST.Expression],
    typeArgs: List[AST.TypeNode],
    typeRef: ClassType,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int],
    typedArgs: Array[Term]
  ): Option[Term] = {
    val args = argList

    // A caller that already typed the other arguments (a static-imported call choosing its class,
    // #2667) passes them in, so they are not typed, and their errors not reported, twice.
    val preliminaryParams =
      if (typedArgs != null) typedArgs
      else calls.typePreliminaryParams(args, context, untypedClosureIndices) match {
        case Some(params) => params
        case None => return None
      }

    val candidates = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(typeRef, name, candidates, calls.isStaticMethod)
    if (candidates.isEmpty) {
      calls.reportMethodNotFound(node, typeRef, name, Array[Type](), calledStatically = true)
      return None
    }

    val nonClosureTypes = preliminaryParams.zipWithIndex.collect {
      case (term, i) if term != null => (i, term.`type`)
    }.toMap

    val applicableMethods = overloadSupport.collectPartialInstanceApplicables(
      typeRef,
      candidates.asScala,
      node,
      preliminaryParams,
      expected
    )
    if (applicableMethods.isEmpty) {
      calls.reportMethodNotFound(node, typeRef, name, nonClosureTypes.values.toArray, calledStatically = true)
      return None
    }

    val disambiguated = overloadSupport.disambiguateClosureOverloads(
      applicableMethods,
      untypedClosureIndices,
      calls.closureSamMatcher(args, context)
    )

    // Only when the parameters leave a tie: a function type then beats a SAM interface.
    val closureArities = untypedClosureIndices.toSeq.flatMap { i =>
      if (i >= args.length) None
      else args(i) match {
        case c: AST.ClosureExpression => Some(i -> c.args.length)
        case b: AST.BlockExpression => b.elements match {
          case List(c: AST.ClosureExpression) => Some(i -> c.args.length)
          case _ => None
        }
        case _ => None
      }
    }.toMap
    val selection = overloadSupport.selectMostSpecificApplicable(disambiguated, nonClosureTypes.keys.toSeq.sorted) match {
      case CandidateSelection.Ambiguous(_, _) =>
        overloadSupport.selectMostSpecificApplicable(
          overloadSupport.preferDirectLambdaSlots(disambiguated, closureArities),
          nonClosureTypes.keys.toSeq.sorted
        )
      case other => other
    }
    val method = selection match {
      case CandidateSelection.Selected(selected) => selected.method
      case CandidateSelection.Ambiguous(first, second) =>
        calls.reportAmbiguousMethod(node, first.method, second.method, name,
          preliminaryParams.map(t => if (t == null) null else t.`type`))
        return None
      case CandidateSelection.NoMatch =>
        calls.reportMethodNotFound(node, typeRef, name, nonClosureTypes.values.toArray, calledStatically = true)
        return None
    }
    if (!ensureStaticMethodAccessible(node, method)) return None

    val classSubst = TypeSubstitution.classSubstitution(typeRef)
    // Keep the resolved (non-closure) arguments at their original positions —
    // closure slots stay null — so they unify against the correct formal
    // parameters. Collapsing them shifted a determining argument that follows a
    // closure onto the wrong formal, leaving its type variable unbound (#256).
    // A lambda like `() -> Option::none()` takes its result type from the call's target
    // type, not the other way round (#3067).
    val positionalKnownParams =
      if (typeArgs.nonEmpty) preliminaryParams
      else calls.retypeTargetTypedClosures(node, method, args, preliminaryParams, classSubst, context, expected)
    // With explicit type arguments (Future::async[String](...)), the closure's
    // expected parameter type is pinned by those arguments rather than inferred
    // from the other call arguments. Feeding them in here lets a throw-only
    // closure body be typed against Function0[String] instead of being widened
    // to Function0[Object] (issue #233).
    val explicitMethodSubst: Option[scala.collection.immutable.Map[String, Type]] =
      if (typeArgs.isEmpty) None
      else GenericMethodTypeArguments.explicit(typing, node, method, typeArgs, classSubst) match {
        case some @ Some(_) => some
        // Explicit type arguments were supplied but are invalid (arity/bound
        // mismatch); `explicit` has already reported the error, so abort.
        case None => return None
      }
    val preliminaryMethodSubst = explicitMethodSubst.getOrElse(
      GenericMethodTypeArguments.inferWithoutDefaults(
        typing, node, method, positionalKnownParams, classSubst, expected
      )
    )
    val preliminaryExpectedArgs = method.arguments.map { argType =>
      TypeSubstitution.substituteType(argType, classSubst, preliminaryMethodSubst, defaultToBound = false)
    }

    val finalParams = new Array[Term](args.length)
    var hasError = false
    for (i <- args.indices) {
      if (untypedClosureIndices.contains(i)) {
        val expectedType = if (i < preliminaryExpectedArgs.length) preliminaryExpectedArgs(i) else null
        calls.typed(args(i), context, expectedType) match {
          case Some(term) => finalParams(i) = term
          case None =>
            hasError = true
        }
      } else {
        finalParams(i) = positionalKnownParams(i)
      }
    }
    if (hasError) return None

    val finalMethodSubst = explicitMethodSubst.getOrElse(
      GenericMethodTypeArguments.infer(typing, node, method, finalParams, classSubst, expected))
    val finalExpectedArgs = TypeSubst.paramArgs(method, classSubst, finalMethodSubst)

    for {
      prepared <- calls.prepareCallParams(node, argList, method, finalParams, finalExpectedArgs)
      // An untyped lambda took this path and skipped the `[T: Trait]` dictionaries, so the
      // instance was null at run time (#3228).
      finalProcessedParams <- calls.injectDictionaries(node, method, prepared, classSubst, finalMethodSubst, context)
    } yield {
      val call = new CallStatic(typeRef, method, finalProcessedParams)
      val castType = TypeSubst.result(method.returnType, classSubst, finalMethodSubst)
      TypeSubst.withCast(call, castType)
    }
  }

  private def typeStaticMethodCallWithNamedArgs(
    node: AST.StaticMethodCall,
    typeRef: ClassType,
    context: LocalContext,
    expected: Type
  ): Option[Term] = {
    val candidates = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(typeRef, node.name, candidates, calls.isStaticMethod)
    if (candidates.isEmpty) {
      calls.reportMethodNotFound(node, typeRef, node.name, Array[Type](), calledStatically = true)
      return None
    }

    val pretyped = new java.util.IdentityHashMap[AST.Expression, Term]()
    val selection = overloadSupport.selectNamedArgumentMethod(candidates, node.args, context, _ => TypeSubstitution.classSubstitution(typeRef), pretyped) match {
      case Some(found) => found
      case None => return None
    }
    selection match {
      case CandidateSelection.NoMatch =>
        ArgumentHelpers.findUnknownNamedArg(candidates.asScala, node.args) match {
          case Some(named) =>
            typing.report(UNKNOWN_PARAMETER_NAME, named, named.name,
              ArgumentHelpers.parameterNameCandidates(candidates.asScala))
          case None => calls.reportMethodNotFound(node, typeRef, node.name, Array[Type](), calledStatically = true)
        }
        None
      case CandidateSelection.Ambiguous(first, second) =>
        calls.reportAmbiguousMethod(node, first, second, node.name)
        None
      case CandidateSelection.Selected(method) =>
        if (!ensureStaticMethodAccessible(node, method)) return None
        val classSubst = TypeSubstitution.classSubstitution(typeRef)
        calls.processNamedArguments(node, node.args, method, context, pretyped).flatMap { params =>
          calls.buildResolvedCall(node, method, params, node.typeArgs, classSubst, expected, context)(
            expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, method)
              .map(ArgumentHelpers.evaluateInWrittenOrder(node.args, method.argumentsWithDefaults.toSeq.map(_.name), _, context)),
            finalParams => new CallStatic(typeRef, method, finalParams)
          )
        }
    }
  }

  /** A resolved static method must be accessible from the current class; a private
    * one used via `C::m()` from another class was previously compiled and threw
    * IllegalAccessError at runtime (mirrors instance-method and constructor access). */
  private def ensureStaticMethodAccessible(node: AST.Node, method: Method): Boolean =
    if (MemberAccess.isMemberAccessible(method, typing.currentDefinition)) true
    else {
      typing.report(SemanticError.METHOD_NOT_ACCESSIBLE, node, method.affiliation, method.name, method.arguments, typing.currentDefinition)
      false
    }
}
