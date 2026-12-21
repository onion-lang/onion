package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import scala.jdk.CollectionConverters.*

final class ClosureTyping(
  private val typing: Typing,
  private val bodyContext: TypingBodyContext,
  private val body: TypingBodyPass
) {

  private val closures: Closures = Closures.create(new ClosureHost(typing, bodyContext, body))
  private def inOnion: Closures = if (closures == null || StandIns.forced) null else closures

  def typeClosure(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term] =
    if (inOnion != null) Option(inOnion.typeClosure(node, context, expected)) else standInTypeClosure(node, context, expected)

  private def standInTypeClosure(node: AST.ClosureExpression, context: LocalContext, expected: Type): Option[Term] = {
    val args = node.args
    val name = node.mname
    val inferredTarget: ClassType =
      expected match {
        case ct: ClassType if node.typeRef.isRelaxed && ct.isInterface => ct
        // A nullable function type `F?` hands its parameter types to the lambda like `F` (#3318).
        case n: NullableType if node.typeRef.isRelaxed => n.unwrap match {
          case ct: ClassType if ct.isInterface => ct
          case _ => null
        }
        case _ => null
      }

    val rawTypeRef: ClassType =
      if (inferredTarget != null) inferredTarget
      else typing.mapFrom(node.typeRef) match {
        case Some(ct: ClassType) => ct
        case Some(other) =>
          bodyContext.report(INTERFACE_REQUIRED, node.typeRef, other)
          null
        case None => null
      }
    if (rawTypeRef == null) {
      None
    } else if (!rawTypeRef.isInterface) {
      bodyContext.report(INTERFACE_REQUIRED, node.typeRef, rawTypeRef)
      None
    } else {
      val argTypesOpt = resolveClosureArgTypes(node, inferredTarget)
      if (argTypesOpt.isEmpty) return None
      val argTypes = argTypesOpt.get
      val hasReturn = containsReturn(node.body)
      val useExpressionBody = !hasReturn

      // A result of exactly `Object` or an unbounded `?` carries no constraint,
      // so the body's own type is inferred (issue #1972): typed against the
      // collapsed `Object`, a nested generic call would pin its type argument to
      // Object and then reject the body's real type.
      def isObjectResult(t: Type): Boolean = t == bodyContext.rootClass || (t match {
        case w: WildcardType => w.lowerBound.isEmpty && w.upperBound == bodyContext.rootClass
        case _ => false
      })

      // Check if inferredTarget has a return type that needs inference
      // This happens when the expected type is like Function1<String, Object> where U was bound to Object
      // or Function1<String, Future<U>> where U is a type variable inside a complex type
      val needsReturnTypeInference = inferredTarget match {
        case applied: AppliedClassType =>
          // Check if the last type argument (return type for FunctionN) contains type variables
          applied.typeArguments.lastOption.exists { lastArg =>
            isObjectResult(lastArg) || containsTypeVariable(lastArg)
          }
        case _ => false
      }

      // The SAM's declared return type, still carrying any unbound type
      // variables (e.g. `Result[U, String]` for `flatMap`'s `Function1[T,
      // Result[U, E]]` when only E was pinned). Typing the closure body against
      // this template lets an inner generic call there (`Result::ok(x)`) unify
      // its already-known type arguments (E = String) from the expected type,
      // rather than leaving them unbound so they default to Object (issue #230).
      // A SAM return position may itself be a bounded wildcard (`? extends U`,
      // e.g. java.util.function.Function<? super T, ? extends U>). Collapse it to
      // its bound so the body is typed against the bound (or its still-unbound
      // type variable U) rather than the raw wildcard (issue #259).
      val samReturnTemplate: Type = (inferredTarget match {
        case applied: AppliedClassType => applied.typeArguments.lastOption.orNull
        case _ => null
      }) match {
        case null => null
        case t => TypeCheckingHelpers.effectiveType(t)
      }

      var producesOnlyNull = false
      val inferredReturnType =
        if ((inferredTarget == null || needsReturnTypeInference) && node.typeRef.isRelaxed) {
          // Memoized like inferBodyReturnType: the bidirectional call path types the same
          // closure against the same template more than once per call site.
          val inferred = {
            val key = (node, argTypes.toList, samReturnTemplate, context.typingViewFor(mentionedNames.of(node)))
            val cached = returnInferenceMemo.get(key)
            if (cached != null) cached
            else {
              val computed =
                if (useExpressionBody) inferReturnTypeFromExpressionBody(node, context, argTypes, samReturnTemplate)
                else inferReturnTypeFromReturns(node, context, argTypes, samReturnTemplate)
              returnInferenceMemo.put(key, computed)
              computed
            }
          }
          // A closure whose only produced value is `null` widens to Object: a
          // null-typed slot carries no information and Object is the honest
          // static type.
          //
          // A closure that never returns normally (`() -> { throw ... }`) keeps
          // its BOTTOM return here, so the closure's static type is
          // `FunctionN[..., Nothing]` and generic inference sees that it
          // produces nothing -- `Future::async(() -> { throw ... })` infers
          // `Future[Nothing]`, not `Future[Object]` (issue #314). Bottom is not
          // a usable JVM return type (its default value is absent, so codegen
          // emits a value-less `areturn` -> VerifyError), so the *synthesized
          // method's* return type is widened separately, at `expectedRet` below.
          producesOnlyNull = inferred.exists(_.isNullType)
          inferred.map(t => if (t.isNullType) bodyContext.rootClass else t)
        } else None

      val typeRef =
        if (inferredTarget != null && inferredReturnType.isDefined) {
          // Use inferred return type to create a more precise type
          inferFunctionType(rawTypeRef, argTypes, inferredReturnType)
        } else if (inferredTarget != null) {
          rawTypeRef
        } else if (node.typeRef.isRelaxed) {
          inferFunctionType(rawTypeRef, argTypes, inferredReturnType)
        } else {
          rawTypeRef
        }

      // When the expected function type's RESULT is exactly `Object`, return-type
      // inference above re-specializes the closure's result (e.g. Object -> Int),
      // producing `Function1[String, Int]`. Because generic type arguments are
      // invariant, that no longer matches the declared `Function1[String, Object]`
      // target and the assignment is rejected (issue #260). The impl method still
      // uses the precise inferred return (codegen boxes at the erased interface
      // boundary), but the closure's STATIC type must stay the declared target so
      // the assignment type-checks. Every value is assignable to Object, so this is
      // always sound; re-inference against a concrete result only ever fires when
      // that result is exactly Object (a concrete non-Object target skips it).
      val staticType: ClassType = inferredTarget match {
        case applied: AppliedClassType
          if inferredReturnType.isDefined &&
             applied.typeArguments.lastOption.exists(isObjectResult) =>
          applied
        case _ => typeRef
      }
      // The interface that declares the method this closure implements: `typeRef` itself, or
      // the superinterface an inherited SAM lives on (`UnaryOperator[String]` -> its
      // `Function[String, String]`, #2844).
      val samHolder = FunctionalInterfaces.functionalView(typeRef)
      val classSubst = TypeSubstitution.classSubstitution(samHolder)

      def substitutedArgs(method: Method): Array[Type] =
        method.arguments.map(tp => TypeCheckingHelpers.effectiveType(
          TypeSubstitution.substituteType(tp, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)))

      // ラムダの期待戻り値型を計算する際、残った型変数（外側メソッドの型パラメータ等）は
      // rootClassに置換する。これにより Function1<String, Future<U>> の U が Object になっても
      // ラムダ本体が Future<String> を返すとき、戻り値型チェックが通るようになる。
      //
      // また、SAM の戻り型が上限境界ワイルドカード（`? extends U` / `? super U`、
      // 例: java.util.function.Function<? super T, ? extends R> の R 位置）の場合、
      // そのまま期待戻り型として使うとラムダ本体の値がワイルドカード型に代入できず
      // E0000 になる（issue #259: thenApply / Stream.map / Optional.map 等）。
      // effectiveType でワイルドカードをその境界（`? extends X` -> X）に畳んでから
      // 期待戻り型として用いる。非ワイルドカード型に対しては恒等変換なので他の経路に影響しない。
      def substitutedReturn(method: Method): Type =
        TypeCheckingHelpers.effectiveType(
          TypeSubstitution.substituteType(method.returnType, classSubst, scala.collection.immutable.Map.empty, defaultToBound = false))

      val implName = implementedMethodName(samHolder, name, argTypes.length)
      val candidates = samHolder.methods.filter(m => m.name == implName && m.arguments.length == argTypes.length)
      candidates.find(m => sameTypesOrBoxed(substitutedArgs(m), argTypes)) match {
        case None if candidates.isEmpty && arityMismatch(samHolder, implName, argTypes.length).isDefined =>
          bodyContext.report(LAMBDA_ARITY_MISMATCH, node, Integer.valueOf(argTypes.length), typeRef,
            Integer.valueOf(arityMismatch(samHolder, implName, argTypes.length).get))
          None
        case None =>
          bodyContext.report(METHOD_NOT_FOUND, node, typeRef, implName, argTypes)
          None
        case Some(method) =>
          val expectedArgs = substitutedArgs(method)
          // The closure's STATIC type may carry a bottom return (a throw-only
          // body, see above), which inference needs but the JVM cannot express
          // as a method return type. Widen it here, and only here: this feeds
          // the synthesized method's signature, its `return` insertion and its
          // body's expected type, while the closure term keeps the precise type.
          val expectedRet = substitutedReturn(method) match {
            case t if t.isBottomType => bodyContext.rootClass
            case t => t
          }

          // Use the lambda's declared argument types as the implementation method
          // signature so primitive parameters stay primitive. The generated bridge
          // method boxes/unboxes between the erased interface signature (Object
          // for type variables) and the primitive implementation signature.
          val typedMethod = new Method {
            def modifier: Int = method.modifier
            def affiliation: ClassType = method.affiliation
            def name: String = method.name
            override def arguments: Array[Type] = argTypes.clone()
            override def argumentCount: Int = argTypes.length
            override def argumentTypeAt(index: Int): Type = argTypes(index)
            override def returnType: Type = expectedRet
            override def typeParameters: Array[TypedAST.TypeParameter] = Array()
          }

          body.openFrame(context) {
            body.openClosure(context) {
              val boundArguments = addClosureArguments(args, argTypes, context, node.body)
              if (boundArguments.isEmpty) {
                None
              } else {
                context.setMethod(typedMethod)
                context.getContextFrame.parent.setAllClosed(true)

                val prologue = boundArguments.get ++ args.zipWithIndex.flatMap { case (arg, i) =>
                  Option(context.lookup(arg.name)).flatMap { bind =>
                    val erased = TypeSubstitution.substituteType(
                      typedMethod.arguments(i), Map.empty, Map.empty, defaultToBound = true
                    )
                    val desired = expectedArgs(i)
                    // Only insert a reference cast when both types are reference types.
                    // Primitive<->boxed mismatches are handled by the bridge method.
                    Option.when((desired ne erased) && !erased.isBasicType && !desired.isBasicType) {
                      val rawBind = new ClosureLocalBinding(bind.frameIndex, bind.index, erased, bind.isMutable)
                      val casted = new AsInstanceOf(new RefLocal(rawBind), desired)
                      new ExpressionActionStatement(new SetLocal(bind, casted))
                    }
                  }
                }

                val triesBefore = bodyContext.tryCount
                // A side-effect-only tail returns null where the result is open: inferred
                // from the body, `Object`, or an unpinned type variable. A concrete result
                // the target fixed (`(Int) -> Int`) needs a value (#3044).
                // A Java SAM whose result is a type variable (`Map[K, Integer].computeIfAbsent`)
                // takes null as "no value", as in Java; an Onion function type does not.
                val javaOpenResult = method.returnType.isInstanceOf[TypeVariableType] &&
                  !method.affiliation.name.startsWith("onion.Function")
                val voidTailOk = inferredReturnType.isDefined || javaOpenResult || acceptsVoidTail(expectedRet)
                val savedBareReturn = context.bareReturnYieldsNull
                context.bareReturnYieldsNull =
                  inferredReturnType.contains(BasicType.VOID) && !expectedRet.isBasicType
                val baseBlockOpt = try {
                  if (useExpressionBody) {
                    // Type the closure body's final (value) expression against the
                    // SAM's expected return type. This flows the expected type into a
                    // generic call there (e.g. `Result::ok(x)` against
                    // `Result[Int, String]`) so its type arguments are pinned by the
                    // expected type rather than defaulting to Object (issue #230).
                    body.typed(node.body, context, expectedRet).flatMap { bodyTerm =>
                      Option(buildReturnBlock(node.body, bodyTerm, expectedRet, voidTailOk))
                    }
                  } else if (hasValueTail(node.body)) {
                    // A block lambda with an early `return` returns its last expression
                    // by the same rule as one without (#3025): the tail is typed against
                    // the expected return type, as one more `return`.
                    body.typed(node.body, context, expectedRet).flatMap { bodyTerm =>
                      Option(buildTailReturnBlock(node.body, bodyTerm, expectedRet, voidTailOk))
                    }
                  } else {
                    Option(body.translate(node.body, context))
                  }
                } finally context.bareReturnYieldsNull = savedBareReturn
                if (baseBlockOpt.isEmpty) {
                  None
                } else {
                  val baseBlock = baseBlockOpt.get
                  val block = if (prologue.nonEmpty)
                    new StatementBlock((prologue :+ baseBlock).asJava)
                  else baseBlock

                  val finalBlock =
                    if (useExpressionBody) block
                    else body.addReturnNode(block, expectedRet)
                  val result = new NewClosure(staticType, typedMethod, finalBlock)
                  result.mayContainTry = bodyContext.tryCount != triesBefore
                  result.producesOnlyNull = producesOnlyNull
                  result.frame_=(context.getContextFrame)
                  Some(result)
                }
              }
            }
          }
      }
    }
  }

  private def resolveClosureArgTypes(
    node: AST.ClosureExpression,
    inferredTarget: ClassType
  ): Option[Array[Type]] = {
    val args = node.args
    val argTypes = new Array[Type](args.length)
    var i = 0
    var hasMissing = false
    while (i < args.length) {
      val arg = args(i)
      if (arg.typeRef == null) {
        argTypes(i) = null
        hasMissing = true
      } else {
        typing.mapFrom(arg.typeRef) match {
          case Some(mapped) => argTypes(i) = mapped
          case None => return None
        }
      }
      i += 1
    }

    if (!hasMissing) {
      // All parameter types are explicit. When the closure target function type
      // is known (SAM/FunctionN inference), verify each declared parameter type
      // against the expected one so a genuine mismatch reports a clean
      // INCOMPATIBLE_TYPE instead of leaking the synthetic `.call` method and
      // the raw interface's unsubstituted type variable via a later E0005.
      if (inferredTarget != null) {
        val holder = FunctionalInterfaces.functionalView(inferredTarget)
        expectedMethodArgs(holder, implementedMethodName(holder, node.mname, args.length), args.length) match {
          case Some(expectedArgs) if expectedArgs.length == argTypes.length =>
            var j = 0
            var reported = false
            while (j < argTypes.length && !reported) {
              val expected = TypeCheckingHelpers.effectiveType(expectedArgs(j))
              val declared = argTypes(j)
              // Skip when the expected parameter still carries an unbound type
              // variable: there is nothing reliable to compare, and boxing may
              // be involved for generic primitive arguments (e.g.
              // `Function1[Int, Int]` stores `Integer`). Only flag a genuine
              // incompatibility that survives primitive<->boxed matching and
              // normal assignability in both directions.
              if (!containsTypeVariable(expected) &&
                  !TypeCheckingHelpers.sameOrBoxed(bodyContext.table, expected, TypeCheckingHelpers.effectiveType(declared)) &&
                  !TypeRelations.isAssignableWithBoxing(expected, declared, bodyContext.table) &&
                  !TypeRelations.isAssignableWithBoxing(declared, expected, bodyContext.table)) {
                bodyContext.report(INCOMPATIBLE_TYPE, args(j), expected, declared)
                reported = true
              }
              j += 1
            }
            if (reported) return None
          case _ =>
        }
      }
      Some(argTypes)
    } else if (inferredTarget == null) {
      args.zipWithIndex.foreach { case (arg, _) =>
        if (arg.typeRef == null) bodyContext.report(LAMBDA_PARAM_TYPE_REQUIRED, arg, arg.name)
      }
      None
    } else {
      val holder = FunctionalInterfaces.functionalView(inferredTarget)
      val implName = implementedMethodName(holder, node.mname, args.length)
      expectedMethodArgs(holder, implName, args.length) match {
        case None =>
          // No method of that arity: the lambda has the wrong parameter count for the
          // target. Say so (as the typed-parameter form does) instead of returning
          // silently, which let the closure through to a VerifyError or a no-op (#2069).
          arityMismatch(holder, implName, args.length) match {
            case Some(expectedArity) =>
              bodyContext.report(LAMBDA_ARITY_MISMATCH, node, Integer.valueOf(args.length), inferredTarget,
                Integer.valueOf(expectedArity))
            case None =>
              val placeholders = new Array[Type](args.length)
              java.util.Arrays.fill(placeholders.asInstanceOf[Array[AnyRef]], bodyContext.rootClass)
              bodyContext.report(METHOD_NOT_FOUND, node, inferredTarget, implName, placeholders)
          }
          None
        case Some(expectedArgs) =>
          i = 0
          while (i < argTypes.length) {
            // Only the inferred (untyped) parameters are filled here from the
            // SAM's PARAMETER slot. A generic SAM slot stores the boxed wrapper
            // (Function1[Int, R] holds Integer); unbox it to the primitive so an
            // inferred parameter binds exactly as the explicit `(n: Int)` form
            // would — otherwise `n as Long` on a java.lang.Integer misfires as
            // "Int used where Long expected" (issue #306). Genuine reference SAM
            // parameters are left untouched.
            if (argTypes(i) == null) argTypes(i) = unboxBoxedPrimitive(expectedArgs(i))
            i += 1
          }
          Some(argTypes)
      }
    }
  }

  /**
   * The method a closure implements on `target`: the onion.FunctionN-style
   * method named `name` when present, otherwise the interface's single
   * abstract method (SAM conversion for Java functional interfaces).
   * Abstract redeclarations of public java.lang.Object methods don't count,
   * per Java's functional interface rules (e.g. Comparator.equals).
   */
  private def implementedMethodName(target: ClassType, name: String, arity: Int): String = {
    if (target.methods.exists(m => m.name == name && m.arguments.length == arity)) name
    else {
      val abstracts = target.methods.filter { m =>
        Modifier.isAbstract(m.modifier) && !isPublicObjectMethod(m)
      }
      abstracts.map(_.name).distinct.toList match {
        case single :: Nil if abstracts.exists(_.arguments.length == arity) => single
        case _ => name
      }
    }
  }

  /** The parameter count of `target`'s one functional method, when a lambda of `arity`
   *  parameters cannot implement it because that count differs. */
  private def arityMismatch(target: ClassType, name: String, arity: Int): Option[Int] = {
    val named = target.methods.filter(m => m.name == name && Modifier.isAbstract(m.modifier))
    val functional =
      if (named.nonEmpty) named
      else target.methods.filter(m => Modifier.isAbstract(m.modifier) && !isPublicObjectMethod(m))
    functional.map(_.arguments.length).distinct.toList match {
      case single :: Nil if single != arity => Some(single)
      case _ => None
    }
  }

  private def isPublicObjectMethod(m: Method): Boolean = m.name match {
    case "equals" => m.arguments.length == 1 && m.arguments(0).name == "java.lang.Object"
    case "hashCode" | "toString" => m.arguments.isEmpty
    case _ => false
  }

  /**
   * For SAM overload disambiguation (e.g. ExecutorService.submit): whether this
   * lambda is value/void compatible with `target` treated as a functional
   * interface. A value-producing body matches a non-void SAM (Callable), a void
   * body matches a void SAM (Runnable). Returns None when `target` is not a
   * single-abstract-method interface, the arities differ, the body's type can't
   * be inferred, or the body never returns normally (throw-only: compatible with
   * both) -- callers must not filter on None.
   */
  private[typing] def matchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] =
    if (inOnion != null) inOnion.matchesSam(node, context, target) match {
      case 1 => Some(true)
      case 0 => Some(false)
      case _ => None
    }
    else standInMatchesSam(node, context, target)

  private def standInMatchesSam(node: AST.ClosureExpression, context: LocalContext, target: Type): Option[Boolean] = {
    target match {
      case target: ClassType =>
        val ct = FunctionalInterfaces.functionalView(target)
        val raw = ct match { case a: AppliedClassType => a.raw; case _ => ct }
        val abstracts = raw.methods.filter(m => Modifier.isAbstract(m.modifier) && !isPublicObjectMethod(m))
        abstracts.map(_.name).distinct.toList match {
          case single :: Nil =>
            abstracts.find(m => m.name == single && m.arguments.length == node.args.length) match {
              case Some(sam) =>
                val classSubst = TypeSubstitution.classSubstitution(ct)
                val samReturn = TypeSubstitution.substituteType(
                  sam.returnType, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)
                val samArgs = sam.arguments.map(t => TypeSubstitution.substituteType(
                  t, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true))
                inferBodyReturnType(node, context, samArgs) match {
                  case Some(bodyReturn) if bodyReturn.isBottomType => None // throw-only: matches both
                  case Some(bodyReturn) =>
                    Some((bodyReturn == BasicType.VOID) == (samReturn == BasicType.VOID))
                  case None => None
                }
              // No abstract method of the lambda's arity: it cannot fit this SAM, whatever
              // its body. Answering "unknown" here kept a `(Int) -> Int` overload alive
              // for `{ x, y -> ... }`, and the tie on the other arguments then went to
              // whichever overload came first, which varied between passes (#2823).
              case None => Some(false)
            }
          case _ => None
        }
      case _ => None
    }
  }

  // SAM disambiguation asks this once per candidate overload, and the candidates of one
  // call site nearly always hand the lambda the same parameter types -- so the speculative
  // typing of the body (a full walk under suppressed reporting) is memoized per
  // (closure, parameter types, what the body sees around it). Types are interned, so the
  // list compares by identity.
  private type View = (Map[String, Type], Map[String, Type], Map[String, Type])
  private val mentionedNames = new MentionedNames
  private val bodyReturnMemo = new java.util.HashMap[(AST.ClosureExpression, List[Type], View), Option[Type]]()
  private val returnInferenceMemo = new java.util.HashMap[(AST.ClosureExpression, List[Type], Type, View), Option[Type]]()

  private def inferBodyReturnType(node: AST.ClosureExpression, context: LocalContext, argTypes: Array[Type]): Option[Type] = {
    val key = (node, argTypes.toList, context.typingViewFor(mentionedNames.of(node)))
    val cached = bodyReturnMemo.get(key)
    if (cached != null) cached
    else {
      val result =
        if (containsReturn(node.body)) inferReturnTypeFromReturns(node, context, argTypes)
        else inferReturnTypeFromExpressionBody(node, context, argTypes)
      bodyReturnMemo.put(key, result)
      result
    }
  }

  /**
   * If `tp` is exactly a boxed-primitive wrapper (java.lang.Integer, ...),
   * return its primitive type; otherwise return `tp` unchanged. Used so an
   * inferred closure parameter drawn from a generic SAM's (erased, boxed)
   * parameter slot binds as the primitive the user would have written
   * explicitly (issue #306). Uses Boxing.unboxedType, which matches only genuine
   * wrapper classes — reference SAM parameters pass through untouched.
   */
  private def unboxBoxedPrimitive(tp: Type): Type = tp match {
    case ct: ClassType =>
      onion.compiler.toolbox.Boxing.unboxedType(bodyContext.table, ct) match {
        case Some(bt) => bt
        case None => tp
      }
    case _ => tp
  }

  private def expectedMethodArgs(target: ClassType, name: String, arity: Int): Option[Array[Type]] = {
    val methodOpt = target.methods.find(m => m.name == name && m.arguments.length == arity)
    methodOpt.map { method =>
      val classSubst = TypeSubstitution.classSubstitution(target)
      method.arguments.map(tp => TypeCheckingHelpers.effectiveType(
        TypeSubstitution.substituteType(tp, classSubst, scala.collection.immutable.Map.empty, defaultToBound = true)))
    }
  }

  /**
   * Binds the lambda's parameters in `context`, and returns the statements that copy each
   * shared parameter into its box (None on an error). Every path that types the body, the
   * real one and the result-type inference ones, binds through here, so a shared
   * parameter's name resolves the same way in all of them.
   */
  private def addClosureArguments(
    args: List[AST.Argument],
    argTypes: Array[Type],
    context: LocalContext,
    closureBody: AST.Node
  ): Option[List[ActionStatement]] = {
    // Unassigned lambda parameters behave like vals so smart casts apply
    val assigned =
      if (closureBody == null) args.map(_.name).toSet
      else bodyContext.assignedNames(closureBody) // memoized: this runs once per candidate overload
    val shared = CapturedVariableScanner.sharedParameters(args.map(_.name), closureBody, assigned)
    context.markAsBoxed(shared)
    var i = 0
    while (i < args.length) {
      val arg = args(i)
      if (context.lookupOnlyCurrentScope(arg.name) != null) {
        bodyContext.report(DUPLICATE_LOCAL_VARIABLE, arg, arg.name)
        return None
      }
      val argType = argTypes(i)
      if (argType == null) return None
      if (shared.contains(arg.name)) {
        // The argument slot keeps a name no source can spell; the boxed copy takes the real one.
        context.addUnboxed(arg.name + "#arg", argType, isMutable = false)
      } else {
        // A same-named shared variable in an enclosing or sibling lambda must not box this parameter.
        context.addUnboxed(arg.name, argType, isMutable = assigned.contains(arg.name))
      }
      i += 1
    }
    Some(sharedParameterCopies(args, argTypes, context, shared))
  }

  /** Declares the boxed local for each shared parameter and returns the statements that fill it. */
  private def sharedParameterCopies(
    args: List[AST.Argument],
    argTypes: Array[Type],
    context: LocalContext,
    shared: Set[String]
  ): List[ActionStatement] =
    args.zipWithIndex.flatMap { case (arg, i) =>
      Option.when(shared.contains(arg.name)) {
        val from = context.lookupOnlyCurrentScope(arg.name + "#arg")
        val index = context.add(arg.name, argTypes(i), isMutable = true)
        new ExpressionActionStatement(
          new SetLocal(arg.location, 0, index, argTypes(i), new RefLocal(arg.location, 0, from.index, argTypes(i))))
      }
    }

  private def inferFunctionType(
    rawType: ClassType,
    argTypes: Array[Type],
    inferredReturnType: Option[Type]
  ): ClassType = {
    if (inferredReturnType.isEmpty && !rawType.isInterface) return rawType

    // Get the underlying interface type (unwrap AppliedClassType if necessary)
    val baseType = rawType match {
      case applied: AppliedClassType => applied.raw
      case other => other
    }

    val paramCount = baseType.typeParameters.length
    if (paramCount == argTypes.length + 1) {
      // void cannot instantiate a type parameter; a side-effect-only body
      // becomes FunctionN[..., Object] and the block returns null
      val ret = inferredReturnType.filter(_ != BasicType.VOID).getOrElse(bodyContext.rootClass)
      // A generic type argument must be a reference type; box a primitive
      // param/result (e.g. the `2` in `() -> 2`, or an explicit `(x: Int) ->
      // ...`) before using it as one. Left unboxed, the resulting
      // Function0[Int] prints identically to a declared Function0[Int] but
      // is a different type -- generics are invariant, so passing this
      // closure anywhere a boxed Function0[Int] is expected (e.g. as a
      // List[Function0[Int]] element reaching a generic extension method
      // like concat) failed with a message naming the same type on both
      // sides of "expected ... but ... is used".
      def boxed(t: Type): Type = t match {
        case bt: BasicType if bt != BasicType.VOID => onion.compiler.toolbox.Boxing.boxedType(bodyContext.table, bt)
        case other => other
      }
      AppliedClassType(baseType, (argTypes.toIndexedSeq.map(boxed) :+ boxed(ret)).toList)
    } else {
      rawType
    }
  }

  private def inferReturnTypeFromExpressionBody(
    node: AST.ClosureExpression,
    context: LocalContext,
    argTypes: Array[Type],
    samReturnTemplate: Type = null
  ): Option[Type] = {
    var result: Option[Type] = None
    typing.withSuppressedReporting {
      body.openFrame(context) {
        body.openClosure(context) {
          if (addClosureArguments(node.args, argTypes, context, node.body).isDefined) {
            // Feed the SAM's expected return template (with unbound type
            // variables) as the expected type of the body's tail expression so a
            // generic call there pins its already-known type arguments (#230).
            result = body.typed(node.body, context, samReturnTemplate).map(_.`type`)
          }
        }
      }
    }
    result
  }

  private def inferReturnTypeFromReturns(
    node: AST.ClosureExpression,
    context: LocalContext,
    argTypes: Array[Type],
    samReturnTemplate: Type = null
  ): Option[Type] = {
    var result: Option[Type] = None
    typing.withSuppressedReporting {
      body.openFrame(context) {
        body.openClosure(context) {
          if (addClosureArguments(node.args, argTypes, context, node.body).isDefined) {
            val collected = context.startReturnTypeCollection()
            // The last expression counts as one more `return` (#3025).
            val (translated, tailType) =
              if (hasValueTail(node.body)) {
                body.typed(node.body, context, samReturnTemplate) match {
                  case Some(term) => (term, Option(lastTerm(term).`type`))
                  case None => (null, None)
                }
              } else (body.translate(node.body, context), None)
            context.stopReturnTypeCollection()
            if (translated != null) {
              result = foldReturnLub(node, collected.toSeq ++ tailType.filter(_ != BasicType.VOID))
            }
          }
        }
      }
    }
    result
  }

  private def foldReturnLub(node: AST.Node, types: Seq[Type]): Option[Type] = {
    val baseTypes = types.filterNot(_.isBottomType)
    val nonVoid = baseTypes.filter(_ != BasicType.VOID)
    val candidates = if (nonVoid.nonEmpty) nonVoid else baseTypes
    if (candidates.isEmpty) {
      Some(BasicType.VOID)
    } else {
      var current = candidates.head
      var i = 1
      while (i < candidates.length) {
        val next = candidates(i)
        val result = leastUpperBound(node, current, next)
        if (result == null) return None
        current = result
        i += 1
      }
      Some(current)
    }
  }

  private def leastUpperBound(node: AST.Node, left: Type, right: Type): Type =
    TypeCheckingHelpers.leastUpperBound(bodyContext.table, node, left, right, bodyContext.rootClass,
      (n, l, r) => bodyContext.report(INCOMPATIBLE_TYPE, n, l, r))

  private def buildReturnBlock(node: AST.BlockExpression, bodyTerm: Term, returnType: Type, voidTailOk: Boolean): ActionStatement = {
    val terms = bodyTerm match {
      case begin: Begin => begin.terms.toIndexedSeq
      case single => IndexedSeq(single)
    }
    if (terms.isEmpty) {
      return new StatementBlock(node.location, new Return(defaultValue(returnType)))
    }

    val locations = elementLocations(node, terms.length)
    val statements = scala.collection.mutable.ArrayBuffer[ActionStatement]()
    var i = 0
    while (i < terms.length - 1) {
      statements += termToStatement(terms(i), locations(i))
      i += 1
    }

    val last = terms.last
    val lastStatement =
      if (returnType == BasicType.VOID || returnType.isBottomType) {
        val stmt = termToStatement(last, locations.last)
        statements += stmt
        new Return(defaultValue(returnType))
      } else if (last.`type` == BasicType.VOID && (voidTailOk || neverCompletes(last))) {
        // Side-effect-only body against an `Object` or still-open SAM return
        // (e.g. Future::async(() -> IO::println(...))): run it, return null
        statements += termToStatement(last, locations.last)
        new Return(new NullValue(node.location))
      } else if (last.`type` == BasicType.VOID) {
        // A concrete result type (`(Int) -> Int`, `Supplier[String]`) and a tail
        // with no value: the lambda would return null/0 (#3044). Report it at the tail.
        bodyContext.report(INCOMPATIBLE_TYPE, tailNode(node), returnType, BasicType.VOID)
        return null
      } else {
        last match {
          case st: StatementTerm =>
            val assigned = processAssignable(node, returnType, st)
            if (assigned == null) return null
            returnAt(locations.last, assigned)
          case _ =>
            val assigned = processAssignable(node, returnType, last)
            if (assigned == null) return null
            returnAt(locations.last, assigned)
        }
      }

    statements += lastStatement
    new StatementBlock(statements.asJava)
  }

  /**
   * Whether a block lambda body ends in an expression that can be its value: anything
   * but a `return`/`throw`/`break`/`continue`, which already end the path. An
   * assignment counts, as it does in a lambda with no `return` (`{ k += 7 }` returns
   * the new value).
   */
  private def hasValueTail(node: AST.BlockExpression): Boolean = node.elements.lastOption match {
    case Some(_: AST.ReturnExpression | _: AST.ThrowExpression |
              _: AST.BreakExpression | _: AST.ContinueExpression) => false
    case Some(_: AST.Expression) => true
    case _ => false
  }

  private def lastTerm(bodyTerm: Term): Term = bodyTerm match {
    case begin: Begin if begin.terms.nonEmpty => begin.terms.last
    case single => single
  }

  /**
   * The body of a block lambda that has an early `return` and a value tail: the
   * tail becomes one more `return`. A tail with no value (void, or one that never
   * completes) stays a statement, and the caller appends the default return, as
   * before. Returns null when the tail's type does not fit (reported).
   */
  private def buildTailReturnBlock(node: AST.BlockExpression, bodyTerm: Term, returnType: Type, voidTailOk: Boolean): ActionStatement = {
    val terms = bodyTerm match {
      case begin: Begin => begin.terms.toIndexedSeq
      case single => IndexedSeq(single)
    }
    val locations = elementLocations(node, terms.length)
    val statements = scala.collection.mutable.ArrayBuffer[ActionStatement]()
    terms.init.zip(locations).foreach { case (t, at) => statements += termToStatement(t, at) }
    if (terms.nonEmpty) {
      val last = terms.last
      if (returnType == BasicType.VOID || returnType.isBottomType || last.`type`.isBottomType ||
          (last.`type` == BasicType.VOID && (voidTailOk || neverCompletes(last)))) {
        statements += termToStatement(last, locations.last)
      } else if (last.`type` == BasicType.VOID) {
        // As in buildReturnBlock: no value to return for a concrete result type (#3044).
        bodyContext.report(INCOMPATIBLE_TYPE, tailNode(node), returnType, BasicType.VOID)
        return null
      } else {
        val assigned = processAssignable(node, returnType, last)
        if (assigned == null) return null
        statements += returnAt(locations.last, assigned)
      }
    }
    new StatementBlock(statements.asJava)
  }

  /**
   * Whether a SAM result type leaves a void tail acceptable: any nullable result, `Void`,
   * `Object` (what an inferred side-effect body becomes) or a type variable nothing pinned.
   * The body then returns null. A non-null result such as `Int` or `String` needs a value,
   * as in Java (#3044). A tail that never completes (`while true`) is always fine.
   */
  private def acceptsVoidTail(returnType: Type): Boolean = returnType match {
    case _: TypedAST.NullableType => true
    case t: ClassType if t.name == "java.lang.Void" => true
    case t => t == bodyContext.rootClass || t.isInstanceOf[TypeVariableType]
  }

  /** A tail that cannot complete normally (an infinite loop, `return`, `throw`) needs no value. */
  private def neverCompletes(term: Term): Boolean =
    StatementReachability.definitelyReturns(termToStatement(term))

  /** The block's last element, where a problem with the lambda's result is reported. */
  private def tailNode(node: AST.BlockExpression): AST.Node =
    node.elements.lastOption.getOrElse(node)

  private def termToStatement(term: Term, at: Location = null): ActionStatement = term match {
    case st: StatementTerm => st.statement
    case other => new ExpressionActionStatement(if (other.location != null) other.location else at, other)
  }

  /**
   * The source location of each term of a block lambda's body, so the statement built
   * for it carries a line number (#2902). Most typed terms carry no location of their
   * own, so take it from the element they were typed from; the two line up one-to-one
   * unless typing split or merged elements, and then there is nothing reliable to use.
   */
  private def elementLocations(node: AST.BlockExpression, count: Int): IndexedSeq[Location] = {
    val elements = node.elements
    if (elements.length == count) elements.map(_.location).toIndexedSeq
    else IndexedSeq.fill(count)(null)
  }

  /** A `return` of a lambda's value, at the line of the expression it returns (#2902). */
  private def returnAt(at: Location, value: Term): Return =
    new Return(if (value.location != null) value.location else at, value)

  private def processAssignable(node: AST.Node, expected: Type, term: Term): Term =
    body.processAssignable(node, expected, term)

  private def defaultValue(tp: Type): Term =
    body.defaultValue(tp)

  /** Recursively check if a type contains any type variables */
  private def containsTypeVariable(typ: Type): Boolean =
    TypeCheckingHelpers.containsTypeVariable(typ)

  private def containsReturn(node: AST.Node): Boolean =
    ReturnNodeDetector.containsReturn(node)

  /**
   * Check whether the lambda's actual argument types match the substituted
   * interface method argument types, allowing primitive types to match their
   * boxed counterparts. This is needed because Onion boxes primitive type
   * arguments at the generic-interface level (e.g. `Comparator[Int]` is stored
   * as `Comparator[Integer]`) while users may still write primitive-typed
   * lambda parameters.
   */
  private def sameTypesOrBoxed(expected: Array[Type], actual: Array[Type]): Boolean = {
    if (expected.length != actual.length) return false
    expected.indices.forall(i =>
      sameOrBoxed(
        TypeCheckingHelpers.effectiveType(expected(i)),
        TypeCheckingHelpers.effectiveType(actual(i))
      ) || nullableOptIn(TypeCheckingHelpers.effectiveType(expected(i)), actual(i))
    )
  }

  /** A lambda parameter written `v: Int?` takes the `null` a boxed Java slot (`V = Integer`) may
    * pass: it matches that slot, and the parameter stays boxed (#3304). Only a primitive's
    * nullable form qualifies; an un-annotated parameter still unboxes (#306). */
  private def nullableOptIn(expected: Type, actual: Type): Boolean = actual match {
    case n: NullableType => n.innerType match {
      case _: BasicType if !expected.isInstanceOf[BasicType] =>
        sameOrBoxed(expected, TypeCheckingHelpers.effectiveType(n.innerType))
      case _ => false
    }
    case _ => false
  }

  private def sameOrBoxed(expected: Type, actual: Type): Boolean =
    TypeCheckingHelpers.sameOrBoxed(bodyContext.table, expected, actual)
}
