package onion.compiler.typing

import ArgumentHelpers.{untypedClosureIndicesOf}

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

/** The Onion implementation of unqualified calls (`OnionUnqualifiedCalls.on`); `null` answers "no term". */
trait UnqualifiedCalls {
  def typeUnqualifiedMethodCall(node: AST.UnqualifiedMethodCall, context: LocalContext, expected: Type): Term
}

object UnqualifiedCalls {
  private val chosen: Class[?] =
    if (System.getProperty("onion.unqualified", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionUnqualifiedCalls")
      catch { case _: ClassNotFoundException => null }
  def create(host: UnqualifiedHost): UnqualifiedCalls =
    if (chosen == null) null
    else chosen.getConstructor(classOf[UnqualifiedHost]).newInstance(host).asInstanceOf[UnqualifiedCalls]
}

private[compiler] final class UnqualifiedMethodCallSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping,
  fallback: MethodCallFallbackSupport,
  staticCalls: StaticMethodCallSupport
) {
  private val unqualifiedInOnion: UnqualifiedCalls =
    UnqualifiedCalls.create(new UnqualifiedHost(bodyContext, calls, fallback, staticCalls))
  private def inOnion: UnqualifiedCalls = if (unqualifiedInOnion == null || StandIns.forced) null else unqualifiedInOnion
  private val overloadSupport = new CallOverloadSupport(calls.typing, calls)
  private val callableValueCallSupport = new CallableValueCallSupport(bodyContext, calls)
  private val staticImportMethodCallSupport = new StaticImportMethodCallSupport(bodyContext, calls)

  /**
   * A `re"..."` literal desugars to `re("...")`, resolving to `onion.Resources.re`.
   * Its pattern is a compile-time constant, so validate it here and report E0059
   * (as `case re"..."` / `from re"..."` already do) instead of letting an invalid
   * pattern throw a raw PatternSyntaxException at run time.
   */
  private def checkRegexLiteral(node: AST.UnqualifiedMethodCall, term: Term): Unit = term match {
    case cs: CallStatic
      if cs.method.name == "re" && cs.method.affiliation != null &&
         cs.method.affiliation.name == "onion.Resources" && cs.parameters.length == 1 =>
      cs.parameters(0) match {
        case sv: StringValue =>
          try java.util.regex.Pattern.compile(sv.value)
          catch {
            case e: java.util.regex.PatternSyntaxException =>
              bodyContext.report(SemanticError.REGEX_PATTERN_INVALID, node, e.getDescription + " (at index " + e.getIndex + ")")
          }
        case _ =>
      }
    case _ =>
  }

  def typeUnqualifiedMethodCall(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type = null
  ): Option[Term] =
    if (inOnion != null) Option(inOnion.typeUnqualifiedMethodCall(node, context, expected))
    else standInTypeUnqualifiedMethodCall(node, context, expected)

  private def standInTypeUnqualifiedMethodCall(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type
  ): Option[Term] = {
    // Inside a contract clause, `old(e)` is the value of `e` on entry (RFC #2557). It is a soft
    // keyword: in any other place `old` is an ordinary name, so a program may define its own.
    if (node.name == "old" && node.args.length == 1 && context.contractScope.isDefined) {
      return typeOld(node, context)
    }
    if (ArgumentHelpers.hasNamedArguments(node.args)) {
      return typeUnqualifiedMethodCallWithNamedArgs(node, context, expected)
    }

    // A closure argument with untyped parameters cannot be typed before the
    // target parameter type is known. Mirror the instance/static paths: resolve
    // the overload first, then type each such closure against its resolved
    // functional-interface parameter type (issue #232). The eager path below
    // would otherwise fail with E0052 on the closure.
    val untypedClosureIndices = untypedClosureIndicesOf(node.args)
    if (untypedClosureIndices.nonEmpty) {
      return typeUnqualifiedCallWithClosures(node, context, expected, untypedClosureIndices)
    }

    val targetType = bodyContext.definition

    // Zero-arg record copy is a full clone: copy() (bare, implicit self receiver).
    // Mirrors InstanceMethodCallSupport's `target.copy()` special case -- the
    // synthesized copy method's arity (one argument per component) never matches
    // a zero-arg call through ordinary resolution.
    if (node.name == "copy" && node.args.isEmpty && !context.isStatic) {
      val receiver: Term = if (context.isClosure) new OuterThis(targetType) else new This(targetType)
      calls.tryRecordCopy(node, node.name, node.args, node.typeArgs, context, receiver, targetType) {
        (_, method, finalParams) => rawUnqualifiedCall(targetType, method, finalParams, context)
      } match {
        case Some(result) => return result
        case None =>
      }
    }

    // A malleable argument (a generic static/unqualified/new-object call, or a
    // collection literal) can fail outright when typed with no expected type,
    // e.g. `new Leaf()` for a zero-field generic case with nothing of its own
    // to pin its type parameter from -- that failure reports E0066 and makes
    // typedTerms fail the whole array, which previously skipped the
    // expected-type retry below entirely (retypeArgumentsForExpected only
    // recovers an argument that typed to the *wrong* type, not one that
    // failed to type at all). Suppress reporting for the initial attempt when
    // a malleable argument is present, and fall back to resolveArgsAfterFailure
    // -- which types the other arguments first, narrows to a unique candidate,
    // and retypes the malleable ones against its resolved parameter types --
    // before giving up and re-running unsuppressed to report the real error.
    val hasMalleable = calls.hasMalleableArgs(node.args)
    var eagerMutedErrors = false
    val params0 = {
      val mutedBefore = calls.typing.suppressedErrorCount
      val eager =
        if (hasMalleable) calls.typing.withSuppressedReporting(calls.typedTerms(node.args.toArray, context))
        else calls.typedTerms(node.args.toArray, context)
      eagerMutedErrors = hasMalleable && eager != null && calls.typing.suppressedErrorCount != mutedBefore
      if (eager != null || !hasMalleable) eager
      else {
        val topLevel = bodyContext.topLevelClass.filter(t => !(t eq targetType))
        calls.resolveArgsAfterFailure(targetType, node.name, node.args, context, _ => true)
          .orElse(topLevel.flatMap(top =>
            calls.resolveArgsAfterFailure(top, node.name, node.args, context, m => (m.modifier & AST.M_STATIC) != 0)))
          .getOrElse(null)
      }
    }
    if (params0 == null) {
      if (hasMalleable) calls.typedTerms(node.args.toArray, context) // re-type unsuppressed to report the real diagnostic
      return None
    }
    val methods00 = MethodResolution.findMethods(targetType, node.name, params0, bodyContext.table)
    // The most specific overload can be an inherited private one; like `this.f(..)` (#2818),
    // resolve among the accessible members first, so E0013 stays only when nothing else applies.
    val methods0 =
      if (methods00.nonEmpty && methods00.exists(m => !MemberAccess.isMemberAccessible(m, targetType))) {
        val accessible = MethodResolution.findMethods(targetType, node.name, params0, bodyContext.table,
          m => MemberAccess.isMemberAccessible(m, targetType))
        if (accessible.length > 0) accessible else methods00
      } else methods00

    // When no method applies, an argument that is a generic call (e.g.
    // `Result::ok(7)`) may have left its type parameters unbound (-> Object).
    // Re-type such arguments against the single candidate's parameter types so
    // the expected type pins them, then retry resolution (issue #232).
    val (params, methods) =
      if (methods0.length == 0) {
        val topLevel = bodyContext.topLevelClass.filter(t => !(t eq targetType))
        val retyped =
          calls.retypeArgumentsForExpected(targetType, node.name, node.args, params0, context, _ => true)
            .orElse(topLevel.flatMap(top =>
              calls.retypeArgumentsForExpected(top, node.name, node.args, params0, context, m => (m.modifier & AST.M_STATIC) != 0)))
        retyped match {
          case Some(newParams) =>
            val remethods = MethodResolution.findMethods(targetType, node.name, newParams, bodyContext.table)
            if (remethods.length > 0) (newParams, remethods) else (newParams, methods0)
          case None => (params0, methods0)
        }
      } else if (methods0.length == 1 && hasMalleable)
        // `f(List[T])` / `f(Object)` with `Collections::emptyList()`, as `c.f(..)` does (#3307, #2841).
        calls.retypeArgumentsForOverloads(targetType, node.name, node.args, params0, context, _ => true, null,
          (ps, c) => (c ne methods0(0)) && {
            val r = MethodResolution.findMethods(targetType, node.name, ps, bodyContext.table)
            r.length == 1 && (r(0) eq c)
          }) match {
          case Some(newParams) => (newParams, MethodResolution.findMethods(targetType, node.name, newParams, bodyContext.table))
          case None => (params0, methods0)
        }
      else (params0, methods0)

    // A method of the enclosing class comes before a same-named local, as on the
    // untyped-lambda path: when the class declares the callee and a closure is passed,
    // the bidirectional retry decides first (#3075's typed-lambda case).
    val classRetry = methods.length == 0 && declaresCallee(node.name) &&
      node.args.exists(_.isInstanceOf[AST.ClosureExpression])
    val localResult = if (methods.length == 0 && !classRetry) localCallable(node, params, context, expected) else None

    if (localResult.isDefined) {
      localResult.get
    } else if (classRetry) {
      // A closure with explicitly typed parameters types eagerly as FunctionN, which a
      // Java functional-interface parameter does not accept; retry bidirectionally so the
      // resolved parameter type decides (SAM conversion), as the static/instance paths do.
      val closureIndices = node.args.zipWithIndex.collect {
        case (expr, i) if expr.isInstanceOf[AST.ClosureExpression] => i
      }.toSet
      typeUnqualifiedCallWithClosures(node, context, expected, closureIndices)
    } else if (methods.length == 0) {
      staticImportMethodCallSupport.resolveStaticImportMethodCall(node, params, expected, context) match {
        case MethodFallbackLookup.Found(term) =>
          checkRegexLiteral(node, term)
          if (eagerMutedErrors) staticImportCallee(term).foreach { m =>
            if (!m.isVararg && m.arguments.length == node.args.length)
              reportErrorsMutedInKeptArguments(node.args, m.arguments, context)
          }
          Some(term)
        case MethodFallbackLookup.Error =>
          None
        case MethodFallbackLookup.NotFound =>
          callableValueCallSupport.resolveCallableValue(node, params, context, expected) match {
            case MethodFallbackLookup.Found(term) =>
              Some(term)
            case MethodFallbackLookup.Error =>
              None
            case MethodFallbackLookup.NotFound =>
              resolveTopLevelStaticCall(node, params, context, expected) match {
                case Some(term) => Some(term)
                case None =>
                  calls.reportMethodNotFound(
                    node, targetType, node.name, calls.types(params),
                    isUnqualifiedCall = true, extensionReceiverHint = extensionReceiverHintType(context)
                  )
                  None
              }
          }
      }
    } else if (methods.length > 1) {
      calls.reportAmbiguousMethods(node, node.name, methods, calls.types(params))
      None
    } else {
      val method = methods(0)
      // An inherited private method is found by name but cannot be called from here: the
      // JVM rejects it at run time (IllegalAccessError). `this.f(..)`, named arguments and
      // a trailing lambda already say E0013; the bare positional call does too (#3012).
      if (!MemberAccess.isMemberAccessible(method, targetType)) {
        // A top-level function of the same name is the only one in reach (#3160).
        val topLevel = resolveTopLevelStaticCall(node, params, context, expected)
        if (topLevel.isDefined) return topLevel
        bodyContext.report(SemanticError.METHOD_NOT_ACCESSIBLE, node, method.affiliation, method.name, method.arguments, targetType)
        return None
      }
      if (!ensureInstanceAvailable(node, method, context)) return None
      val classSubst = selfClassSubstitution(method)
      calls.buildResolvedCall(node, method, params, node.typeArgs, classSubst, expected, context)(
        expectedArgs => calls.prepareCallParams(node, node.args, method, params, expectedArgs).map { finalParams =>
          if (eagerMutedErrors) reportErrorsMutedInKeptArguments(node.args, expectedArgs, context)
          finalParams
        },
        finalParams => rawUnqualifiedCall(targetType, method, finalParams, context)
      )
    }
  }

  private def reportErrorsMutedInKeptArguments(
    args: List[AST.Expression],
    expectedArgs: Array[Type],
    context: LocalContext
  ): Unit =
    ArgumentHelpers.reportErrorsMutedInKeptArguments(calls.typing, args, expectedArgs) { (arg, formal) =>
      calls.typed(arg, context, formal)
    }

  /** A local that holds a function shadows a default-imported static of the same name (#3075). */
  private def localCallable(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Option[Term]] =
    if (context.lookup(node.name) == null) None
    else callableValueCallSupport.resolveCallableValue(node, params, context, expected) match {
      case MethodFallbackLookup.Found(term) => Some(Some(term))
      case MethodFallbackLookup.Error => Some(None)
      case MethodFallbackLookup.NotFound => None
    }

  /**
   * [[localCallable]] for a call with untyped lambda arguments: the lambdas are typed
   * against the local's `call` parameters, as `local.call(...)` would type them.
   * `None` when no local of that name holds a callable value.
   */
  private def localCallableWithClosures(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Option[Term]] =
    if (node.typeArgs.nonEmpty) None
    else {
      val local = context.lookup(node.name)
      if (local == null) None
      else context.getEffectiveType(node.name) match {
        case targetType: ObjectType if targetType.methods("call").nonEmpty =>
          context.recordUsage(node.name)
          val ref: Term = if (targetType != local.tp) new AsInstanceOf(new RefLocal(local), targetType) else new RefLocal(local)
          Some(fallback.typeCallWithBidirectionalInferenceCore(
            node, "call", node.args, Nil, ref, targetType, context, expected, untypedClosureIndices
          ))
        case nullable: NullableType if (nullable.innerType match {
              case o: ObjectType => o.methods("call").nonEmpty
              case _ => false
            }) =>
          context.recordUsage(node.name)
          bodyContext.report(NULLABLE_MEMBER_ACCESS, node, nullable.displayName)
          Some(None)
        case _ => None
      }
    }

  /** The method a statically imported call (`println(..)`) resolved to, under any cast. */
  private def staticImportCallee(term: Term): Option[Method] = term match {
    case c: CallStatic => Some(c.method)
    case c: AsInstanceOf => staticImportCallee(c.target)
    case _ => None
  }

  private def declaresCallee(name: String): Boolean = {
    val targetType = bodyContext.definition
    hasNamedMethod(targetType, name, _ => true) ||
      bodyContext.topLevelClass.exists(top => !(top eq targetType) && hasNamedMethod(top, name, calls.isStaticMethod))
  }

  private def hasNamedMethod(targetType: ClassType, name: String, filter: Method => Boolean): Boolean =
    calls.existsMethodMatching(targetType, name, filter) // an existence test: no candidate set, early exit

  /**
   * Bidirectional-inference entry for an unqualified call whose arguments include
   * a closure with untyped parameters (issue #232). Preserves the eager path's
   * resolution ORDER: the current class first, then the synthetic top-level class.
   *
   * A method on the current class is called unqualified as either an instance
   * method (routed through the instance bidirectional core with a synthesized
   * `this`/`OuterThis` receiver, mirroring `rawUnqualifiedCall`) or a static one
   * (routed through the static bidirectional core with the class as the type).
   * A top-level function is a static method on the top-level class. When no
   * target class declares a method of this name, resolution falls through to the
   * eager path so its remaining fallbacks (static-import, callable-value) and
   * not-found diagnostics still apply.
   */
  private def typeUnqualifiedCallWithClosures(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Term] = {
    val targetType = bodyContext.definition
    val name = node.name

    if (hasNamedMethod(targetType, name, calls.isInstanceMethod)) {
      // Instance method on the current class: needs a receiver, which is
      // unavailable in a static context (same rule the eager path enforces).
      val instanceCandidatesUsable = !context.isStatic
      if (instanceCandidatesUsable) {
        val receiver: Term =
          if (context.isClosure) new OuterThis(targetType) else new This(targetType)
        return fallback.typeCallWithBidirectionalInferenceCore(
          node, name, node.args, node.typeArgs, receiver, targetType, context, expected, untypedClosureIndices
        )
      }
      // In a static context, an instance-named method is not callable; fall
      // through to the static / top-level resolution below.
    }

    if (hasNamedMethod(targetType, name, calls.isStaticMethod)) {
      return staticCalls.typeStaticCallWithBidirectionalInferenceCore(
        node, name, node.args, node.typeArgs, targetType, context, expected, untypedClosureIndices
      )
    }

    bodyContext.topLevelClass match {
      case Some(top) if !(top eq targetType) && hasNamedMethod(top, name, calls.isStaticMethod) =>
        staticCalls.typeStaticCallWithBidirectionalInferenceCore(
          node, name, node.args, node.typeArgs, top, context, expected, untypedClosureIndices
        )
      case _ =>
        // A local holding a function value shadows a default-imported static of the same
        // name here too (#3075): type the call as `local.call(...)`, so the lambda takes
        // the local's parameter type, before any import is considered.
        localCallableWithClosures(node, context, expected, untypedClosureIndices) match {
          case Some(result) => return result
          case None =>
        }
        // A static-imported function types its lambda as `Type::name(...)` does, when exactly
        // one imported type has an overload that fits the other arguments (#2667).
        staticImportMethodCallSupport.soleImportedTypeFor(node, context, expected, untypedClosureIndices) match {
          case Some(None) => return None
          case Some(Some((typeRef, typedArgs))) =>
            return staticCalls.typeStaticCallWithBidirectionalInferenceCore(
              node, name, node.args, node.typeArgs, typeRef, context, expected, untypedClosureIndices, typedArgs
            )
          case None =>
        }
        // Otherwise no target class holds a method of this name. The remaining fallbacks
        // (an ambiguous static import, callable-value) and the not-found diagnostic cannot
        // benefit from bidirectional inference on the closure, so report the
        // closure's parameter type as usual by delegating to the eager path,
        // which yields the standard not-found error for the arguments it can
        // type (the untyped closure still surfaces E0052 there only if a
        // callable value or static import is genuinely absent).
        val params0 = calls.typedTerms(node.args.toArray, context)
        if (params0 == null) return None
        localCallable(node, params0, context, expected) match {
          case Some(result) => return result
          case None =>
        }
        staticImportMethodCallSupport.resolveStaticImportMethodCall(node, params0, expected, context) match {
          case MethodFallbackLookup.Found(term) =>
            checkRegexLiteral(node, term)
            Some(term)
          case MethodFallbackLookup.Error =>
            None
          case MethodFallbackLookup.NotFound =>
            callableValueCallSupport.resolveCallableValue(node, params0, context, expected) match {
              case MethodFallbackLookup.Found(term) => Some(term)
              case MethodFallbackLookup.Error => None
              case MethodFallbackLookup.NotFound =>
                calls.reportMethodNotFound(
                  node, targetType, name, calls.types(params0),
                  isUnqualifiedCall = true, extensionReceiverHint = extensionReceiverHintType(context)
                )
                None
            }
        }
    }
  }

  /**
   * Inside an `extension` block, a bare, receiver-less call (`toUpperCase()`) is
   * resolved against `bodyContext.definition`, the synthetic extension container --
   * never the receiver type that `self.<name>(...)` already reaches through the
   * `this` local `prepareExtensionContext` binds. Surfaced here so the not-found
   * report can hint the explicit form instead of naming the container as if it
   * were a real type the method was expected on.
   */
  private def extensionReceiverHintType(context: LocalContext): ObjectType =
    if (context.lookup("this") == null) null
    else context.getEffectiveType("this") match {
      case receiver: ObjectType => receiver
      case _ => null
    }

  /**
   * An unqualified call to an instance method needs 'this'; in a static
   * context that's an error (fuzz: bare toString() inside static main used
   * to crash codegen with "no 'this' pointer within static method").
   */
  private def ensureInstanceAvailable(node: AST.Node, method: Method, context: LocalContext): Boolean = {
    if ((method.modifier & AST.M_STATIC) == 0 && context.isStatic) {
      bodyContext.report(SemanticError.CURRENT_INSTANCE_NOT_AVAILABLE, node)
      false
    } else true
  }

  /**
   * Substitution for an inherited method called unqualified (self-receiver).
   * The current class may extend a generic parent with concrete type arguments
   * (e.g. `class StrBox : Box[String]`); an inherited `Box.get(): T` must then be
   * seen as returning `String`. Build the substitution by composing the extends
   * clause bindings from the current class up to the method's declaring class,
   * exactly as the variable-receiver path does. When the method is declared on the
   * current class (or the chain carries no type arguments) this yields an empty
   * map, preserving prior behavior. (issue #271)
   */
  private def selfClassSubstitution(method: Method): scala.collection.immutable.Map[String, Type] =
    TypeSubstitution.hierarchySubstitution(bodyContext.definition, method.affiliation, selfReceiver = true)

  private def rawUnqualifiedCall(
    targetType: ClassType,
    method: Method,
    params: Array[Term],
    context: LocalContext
  ): Term = {
    if ((method.modifier & AST.M_STATIC) != 0) {
      new CallStatic(targetType, method, params)
    } else if (context.isClosure) {
      new Call(new OuterThis(targetType), method, params)
    } else {
      new Call(new This(targetType), method, params)
    }
  }

  /**
   * Fallback: a bare call may name a top-level function, which lives as a static
   * method on the synthetic top-level class. Reachable from any scope (other
   * classes' methods, closures, main) once top-level functions are static.
   */
  private def resolveTopLevelStaticCall(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    context: LocalContext,
    expected: Type
  ): Option[Term] = {
    def call(top: ClassType, method: Method): Option[Term] = {
      val classSubst: scala.collection.immutable.Map[String, Type] = scala.collection.immutable.Map.empty
      calls.buildResolvedCall(node, method, params, node.typeArgs, classSubst, expected, context)(
        expectedArgs => calls.prepareCallParams(node, node.args, method, params, expectedArgs),
        finalParams => new CallStatic(top, method, finalParams)
      )
    }
    def staticMethodsOf(top: ClassType): Array[Method] =
      MethodResolution.findMethods(top, node.name, params, bodyContext.table).filter(m => (m.modifier & AST.M_STATIC) != 0)
    val own = bodyContext.topLevelClass match {
      case Some(top) if !(top eq bodyContext.definition) =>
        val methods = staticMethodsOf(top)
        if (methods.length == 1) Some(call(top, methods(0))) else None
      case _ => None
    }
    own match {
      case Some(result) => result
      case None =>
        // A top-level `def` of another source file is in reach too, when exactly one file declares
        // a function that applies: the file's own function always comes first (#1931).
        val found = bodyContext.otherTopLevelClasses.flatMap { top =>
          val methods = staticMethodsOf(top).filter(m => MemberAccess.isMemberAccessible(m, bodyContext.definition))
          if (methods.length == 1) List((top, methods(0))) else Nil
        }
        found match {
          case List((top, method)) => call(top, method)
          case _ => None
        }
    }
  }

  /**
   * `old(e)` in a contract. It is allowed in a postcondition and in a history; elsewhere it is
   * E0107. For now `e` is typed as itself: a later stage gives it its own node and the value
   * saved on entry. The terms are for checking, not yet for code generation.
   */
  private def typeOld(node: AST.UnqualifiedMethodCall, context: LocalContext): Option[Term] =
    context.contractScope match {
      case Some(ContractScope.Post) | Some(ContractScope.History) if context.isClosure =>
        // The value on entry is saved in the method's frame; a lambda has its own, so it would crash (#2732).
        // The hint names the user's own argument and its type (#3240).
        val arg = node.args.head
        val argType = calls.typed(arg, context).map(_.`type`).orNull
        bodyContext.report(SemanticError.CONTRACT_MISPLACED, node, "Lambda", onion.compiler.contracts.ExpressionText.of(arg), argType)
        None
      case Some(ContractScope.Post) | Some(ContractScope.History) =>
        val inner = calls.typed(node.args.head, context)
        // Under the run-time guard the value on entry is kept: a local, assigned before the body runs.
        (inner, context.oldSaves) match {
          case (Some(term), Some(saves)) =>
            val slot = context.add("old$" + saves.size, term.`type`, false)
            saves += ((slot, term))
            Some(new RefLocal(0, slot, term.`type`))
          case _ => inner
        }
      case _ =>
        bodyContext.report(SemanticError.CONTRACT_MISPLACED, node, context.contractScope.fold("")(_.toString))
        None
    }

  private def typeUnqualifiedMethodCallWithNamedArgs(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type
  ): Option[Term] = {
    val targetType = bodyContext.definition

    if (node.name == "copy" && !context.isStatic) {
      val receiver: Term = if (context.isClosure) new OuterThis(targetType) else new This(targetType)
      val recordCopy = calls.tryRecordCopy(node, node.name, node.args, node.typeArgs, context, receiver, targetType) {
        (_, method, finalParams) => rawUnqualifiedCall(targetType, method, finalParams, context)
      }
      recordCopy match { case Some(result) => return result; case None => }
    }

    val allCandidates = new JTreeSet[Method](new MethodComparator)
    calls.collectMethodsMatching(targetType, node.name, allCandidates, _ => true)
    if (allCandidates.isEmpty) {
      calls.reportMethodNotFound(node, targetType, node.name, Array[Type]())
      return None
    }
    // An inaccessible (inherited private) overload never wins over an accessible one, so
    // select among the accessible ones when there are any (#3160).
    val candidates =
      val reachable = new JTreeSet[Method](new MethodComparator)
      allCandidates.asScala.foreach(m =>
        if (MemberAccess.isMemberAccessible(m, targetType) && MemberAccess.isMemberAccessible(m, bodyContext.definition)) reachable.add(m))
      if (reachable.isEmpty) allCandidates else reachable

    val pretyped = new java.util.IdentityHashMap[AST.Expression, Term]()
    val selection = overloadSupport.selectNamedArgumentMethod(candidates, node.args, context, selfClassSubstitution(_), pretyped) match {
      case Some(found) => found
      case None => return None
    }
    selection match {
      case CandidateSelection.NoMatch =>
        ArgumentHelpers.findUnknownNamedArg(candidates.asScala, node.args) match {
          case Some(named) =>
            bodyContext.report(UNKNOWN_PARAMETER_NAME, named, named.name,
              ArgumentHelpers.parameterNameCandidates(candidates.asScala))
          case None => calls.reportMethodNotFound(node, targetType, node.name, Array[Type]())
        }
        None
      case CandidateSelection.Ambiguous(first, second) =>
        calls.reportAmbiguousMethod(node, first, second, node.name)
        None
      case CandidateSelection.Selected(method) =>
        if (!MemberAccess.isMemberAccessible(method, targetType)) {
          bodyContext.report(SemanticError.METHOD_NOT_ACCESSIBLE, node, method.affiliation, method.name, method.arguments, targetType)
          return None
        }
        if (!ensureInstanceAvailable(node, method, context)) return None
        if (!MemberAccess.isMemberAccessible(method, bodyContext.definition)) {
          // An inherited private method: E0013, not IllegalAccessError at run time (#2916).
          bodyContext.report(METHOD_NOT_ACCESSIBLE, node, method.affiliation, node.name, method.arguments, bodyContext.definition)
          return None
        }
        val classSubst = selfClassSubstitution(method)
        calls.processNamedArguments(node, node.args, method, context, pretyped).flatMap { params =>
          calls.buildResolvedCall(node, method, params, node.typeArgs, classSubst, expected, context)(
            expectedArgs => calls.processParamsWithExpected(node, params, expectedArgs, method)
              .map(ArgumentHelpers.evaluateInWrittenOrder(node.args, method.argumentsWithDefaults.toSeq.map(_.name), _, context)),
            finalParams => rawUnqualifiedCall(targetType, method, finalParams, context)
          )
        }
    }
  }
}
