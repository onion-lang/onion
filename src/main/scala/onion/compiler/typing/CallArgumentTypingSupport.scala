package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import ArgumentHelpers.fillDefaultArguments

private[compiler] final class CallArgumentTypingSupport(
  bodyContext: TypingBodyContext,
  typed: (AST.Expression, LocalContext, Type) => Option[Term],
  processAssignable: (AST.Node, Type, Term) => Term,
  processAssignableForJavaCallee: (AST.Node, Type, Term) => Term
) {
  private val inOnion: CallArgumentOps =
    CallSupports.callArguments(new CallArgumentHost(bodyContext, typed, processAssignable, processAssignableForJavaCallee))
  private def viaOnion: CallArgumentOps = if (inOnion == null || StandIns.forced) null else inOnion

  /** Routes to the Java-callee variant (no W0012 on a null argument, #2116) when
   *  `method` is known and Java-declared and parameter `index` (the vararg array's
   *  element when `element`) is declared as a concrete Java type; otherwise the
   *  ordinary path. */
  private def assign(node: AST.Node, expected: Type, actual: Term, method: Method, index: Int, element: Boolean = false): Term = {
    if (isDictionarySlot(method, index)) return actual
    if (actual.`type`.isNullType && method != null && isClassTypeVariable(method, index, element))
      ArgumentHelpers.primitiveOfNonNullBox(expected) match {
        // A parameter declared as a class type variable (`T1` in `Function1.call`, `E` in
        // `List.add`, `T` in a user's `Box[T].put`) whose type argument is a primitive
        // (`(Int) -> T`, `List[Int]`, `Box[Int]`) holds an `Int`: the value is unboxed
        // later, so `null` there crashes at run time. It is rejected as for an `Int`
        // method parameter (E0000), naming the primitive (#2872).
        case Some(primitive) =>
          bodyContext.report(INCOMPATIBLE_TYPE, node, primitive, actual.`type`, onion.compiler.SemanticErrorReporter.PrimitiveTypeArgumentNullHint)
          return null
        case None =>
      }
    if (method != null && method.isJavaOrigin && !isClassTypeVariable(method, index, element))
      processAssignableForJavaCallee(node, expected, actual)
    else processAssignable(node, expected, actual)
  }

  /** A trailing dictionary slot of a `[T: Trait]` method, which a named-argument call carries
   *  defaulted to `Trait[T]?`. It is filled with the instance afterwards, so it is not an
   *  argument to check against `Trait[Int]?` (#3278). */
  private def isDictionarySlot(method: Method, index: Int): Boolean =
    method != null && !method.isVararg && {
      val dictCount = method.typeParameters.toSeq.map(_.constraints.length).sum
      dictCount > 0 && index >= method.argumentsWithDefaults.length - dictCount
    }

  /** Whether the callee declares parameter `index` as one of its class's type variables
   *  (`E` in `List<E>.add(E)`). The caller chose that type as the receiver's type
   *  argument (`List[String]`), so its nullness is known and W0012 still applies. */
  private def isClassTypeVariable(method: Method, index: Int, element: Boolean): Boolean =
    index >= 0 && index < method.argumentCount && {
      val declared = method.argumentTypeAt(index) match {
        case array: ArrayType if element => array.base
        case other                       => other
      }
      declared match {
        case tv: TypeVariableType => !method.typeParameters.exists(_.name == tv.name)
        case _                    => false
      }
    }

  def processParamsWithExpected(
    node: AST.Node,
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method = null
  ): Option[Array[Term]] =
    if (viaOnion != null) Option(viaOnion.processParamsWithExpected(node, params, expectedArgs, method))
    else standInProcessParamsWithExpected(node, params, expectedArgs, method)

  private def standInProcessParamsWithExpected(
    node: AST.Node,
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method
  ): Option[Array[Term]] = {
    val results = params.zipWithIndex.map { case (param, i) =>
      assign(node, expectedArgs(i), param, method, i)
    }
    if (results.contains(null)) None else Some(results)
  }

  def processParamsWithArgs(
    args: Seq[AST.Expression],
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method = null
  ): Option[Array[Term]] =
    if (viaOnion != null) Option(viaOnion.processParamsWithArgs(scala.jdk.javaapi.CollectionConverters.asJava(args), params, expectedArgs, method))
    else standInProcessParamsWithArgs(args, params, expectedArgs, method)

  private def standInProcessParamsWithArgs(
    args: Seq[AST.Expression],
    params: Array[Term],
    expectedArgs: Array[Type],
    method: Method
  ): Option[Array[Term]] = {
    val results = params.zipWithIndex.map { case (param, i) =>
      assign(args(i), expectedArgs(i), param, method, i)
    }
    if (results.contains(null)) None else Some(results)
  }

  def wrapVarargParams(
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Array[Term] =
    if (viaOnion != null) viaOnion.wrapVarargParams(method, params, expectedArgs)
    else standInWrapVarargParams(method, params, expectedArgs)

  private def standInWrapVarargParams(
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Array[Term] = {
    if (!method.isVararg || expectedArgs.isEmpty) return params

    val fixedArgCount = expectedArgs.length - 1
    if (!expectedArgs.last.isArrayType) return params
    val varargType = expectedArgs.last.asInstanceOf[ArrayType]

    if (params.length == expectedArgs.length) {
      val lastParamType = params.last.`type`
      if (lastParamType.isArrayType && TypeRules.isSuperType(varargType, lastParamType)) {
        return params
      }
    }

    val fixedParams = params.take(fixedArgCount)
    val varargElements = params.drop(fixedArgCount)
    val arrayTerm = new NewArrayWithValues(varargType, varargElements)
    fixedParams :+ arrayTerm
  }

  private def processVarargParamsWithExpected(
    node: AST.Node,
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Option[Array[Term]] = {
    if (!method.isVararg || expectedArgs.isEmpty) {
      return processParamsWithExpected(node, params, expectedArgs, method)
    }

    val fixedArgCount = expectedArgs.length - 1
    if (!expectedArgs.last.isArrayType) {
      return processParamsWithExpected(node, params, expectedArgs, method)
    }
    val varargType = expectedArgs.last.asInstanceOf[ArrayType]
    val componentType = varargType.base

    val fixedResults = (0 until fixedArgCount).map { i =>
      if (i < params.length) assign(node, expectedArgs(i), params(i), method, i) else null
    }.toArray(using onion.compiler.TypedAST.termTag)

    if (fixedResults.contains(null)) return None

    if (params.length == expectedArgs.length) {
      val lastParam = params.last
      val lastParamType = lastParam.`type`
      if (lastParamType.isArrayType && TypeRules.isSuperType(varargType, lastParamType)) {
        val processedLast = assign(node, varargType, lastParam, method, fixedArgCount)
        if (processedLast == null) return None
        return Some(fixedResults :+ processedLast)
      }
    }

    val varargElements = params.drop(fixedArgCount).map { param =>
      assign(node, componentType, param, method, fixedArgCount, element = true)
    }
    if (varargElements.contains(null)) return None

    val arrayTerm = new NewArrayWithValues(varargType, varargElements)
    Some(fixedResults :+ arrayTerm)
  }

  def prepareCallParams(
    node: AST.Node,
    args: Seq[AST.Expression],
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Option[Array[Term]] =
    if (viaOnion != null) Option(viaOnion.prepareCallParams(node, scala.jdk.javaapi.CollectionConverters.asJava(args), method, params, expectedArgs))
    else standInPrepareCallParams(node, args, method, params, expectedArgs)

  private def standInPrepareCallParams(
    node: AST.Node,
    args: Seq[AST.Expression],
    method: Method,
    params: Array[Term],
    expectedArgs: Array[Type]
  ): Option[Array[Term]] = {
    val processedOpt =
      if (method.isVararg) {
        processVarargParamsWithExpected(node, method, params, expectedArgs)
      } else {
        processParamsWithArgs(args, params, expectedArgs, method)
      }

    processedOpt.flatMap { processedParams =>
      if (method.isVararg) Some(processedParams)
      else fillDefaultArguments(processedParams, method)
    }
  }

  def processNamedArguments(
    node: AST.Node,
    args: List[AST.Expression],
    method: Method,
    context: LocalContext,
    pretyped: java.util.IdentityHashMap[AST.Expression, Term] = null
  ): Option[Array[Term]] =
    if (viaOnion != null) Option(viaOnion.processNamedArguments(node, scala.jdk.javaapi.CollectionConverters.asJava(args), method, context, pretyped))
    else standInProcessNamedArguments(node, args, method, context, pretyped)

  private def standInProcessNamedArguments(
    node: AST.Node,
    args: List[AST.Expression],
    method: Method,
    context: LocalContext,
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): Option[Array[Term]] = {
    // Arguments overload selection already typed (#2756) are not typed a second time.
    def typed(expr: AST.Expression, context: LocalContext, expected: Type): Option[Term] =
      if (pretyped != null && pretyped.containsKey(expr)) Some(pretyped.get(expr))
      else CallArgumentTypingSupport.this.typed(expr, context, expected)
    val argsWithDefaults = method.argumentsWithDefaults
    val paramNames = argsWithDefaults.map(_.name)(using onion.compiler.TypedAST.stringTag)
    val result = new Array[Term](argsWithDefaults.length)
    val filled = new Array[Boolean](argsWithDefaults.length)

    var positionalIndex = 0
    var sawNamed = false
    var hasError = false

    args.foreach { arg =>
      arg match {
        case named: AST.NamedArgument =>
          sawNamed = true
          val paramIndex = paramNames.indexOf(named.name)
          if (paramIndex < 0) {
            bodyContext.report(UNKNOWN_PARAMETER_NAME, named, named.name, paramNames)
            hasError = true
          } else if (filled(paramIndex)) {
            bodyContext.report(DUPLICATE_ARGUMENT, named, named.name)
            hasError = true
          } else {
            // A closure takes its parameter types from the named parameter, as a
            // positional one does (#2799). Generic parameter types stay untyped here.
            val declared = argsWithDefaults(paramIndex).argType
            val expected =
              if (named.value.isInstanceOf[AST.ClosureExpression] && !TypeCheckingHelpers.containsTypeVariable(declared)) declared
              else null
            typed(named.value, context, expected) match {
              case Some(term) =>
                result(paramIndex) = term
                filled(paramIndex) = true
              case None =>
                hasError = true
            }
          }

        case expr =>
          if (sawNamed) {
            bodyContext.report(POSITIONAL_AFTER_NAMED, expr)
            hasError = true
          } else if (positionalIndex >= argsWithDefaults.length) {
            typed(expr, context, null)
            positionalIndex += 1
          } else {
            typed(expr, context, null) match {
              case Some(term) =>
                result(positionalIndex) = term
                filled(positionalIndex) = true
                positionalIndex += 1
              case None =>
                hasError = true
                positionalIndex += 1
            }
          }
      }
    }

    if (hasError) return None

    val missingRequired = argsWithDefaults.indices.find(i => !filled(i) && argsWithDefaults(i).defaultValue.isEmpty)
    if (missingRequired.isDefined) {
      // A held-back default is not typed yet (#3261): report what the call gave, so the error
      // carries the hint that names the later `val` the default waits for.
      val pending = method match
        case m: onion.compiler.TypedAST.MethodDefinition => m.defaultsPending
        case _ => false
      val reported = if pending then argsWithDefaults.indices.takeWhile(filled).map(argsWithDefaults(_).argType).toArray else argsWithDefaults.map(_.argType)
      bodyContext.report(METHOD_NOT_FOUND, node, method.affiliation, method.name, reported)
      return None
    }

    argsWithDefaults.indices.foreach { i =>
      if (!filled(i)) {
        result(i) = argsWithDefaults(i).defaultValue.getOrElse {
          throw new IllegalStateException(s"argument ${argsWithDefaults(i).name} has no default despite the required-argument check")
        }
        filled(i) = true
      }
    }

    Some(result)
  }
}
