package onion.compiler.typing

import onion.compiler.{AST, ClosureLocalBinding, LocalContext}
import onion.compiler.TypedAST
import onion.compiler.TypedAST.{Method, Term}

import java.util.{TreeSet => JTreeSet}
import scala.jdk.CollectionConverters.*

/**
 * Helper utilities for argument processing in method calls.
 *
 * Contains pure functions for:
 * - Named argument analysis
 * - Default argument filling
 * - Argument filtering
 */
private[typing] object ArgumentHelpers {

  /**
   * Arguments typed with errors muted (a malleable argument may need the parameter type to
   * type at all) keep that typing when it succeeds, so an error it muted that the parameter
   * type does not cure was lost: a type error in the lambda of `p(call { ... })` or
   * `new K(call { ... })` compiled, then failed with a VerifyError (#3174, #3178). Once the
   * call is resolved, each argument is typed once more against its parameter type, with
   * reporting on. `typeAgainst` types one argument at its formal type.
   */
  def reportErrorsMutedInKeptArguments(
    typing: onion.compiler.Typing,
    args: List[AST.Expression],
    expectedArgs: Array[TypedAST.Type]
  )(typeAgainst: (AST.Expression, TypedAST.Type) => Unit): Unit =
    if (typing.reportingEnabled && expectedArgs != null && !hasNamedArguments(args)) {
      for (i <- args.indices if i < expectedArgs.length) {
        val formal = expectedArgs(i)
        if (formal != null && !mentionsTypeVariable(formal)) typeAgainst(args(i), formal)
      }
    }

  private def mentionsTypeVariable(t: TypedAST.Type): Boolean = CallSupports.helpers match {
    case null => standInMentionsTypeVariable(t)
    case viaOnion => viaOnion.mentionsTypeVariable(t)
  }

  private def standInMentionsTypeVariable(t: TypedAST.Type): Boolean = t match {
    case _: TypedAST.TypeVariableType => true
    case applied: TypedAST.AppliedClassType => applied.typeArguments.exists(mentionsTypeVariable)
    case at: TypedAST.ArrayType => mentionsTypeVariable(at.base)
    case n: TypedAST.NullableType => mentionsTypeVariable(n.innerType)
    case w: TypedAST.WildcardType => mentionsTypeVariable(w.upperBound) || w.lowerBound.exists(mentionsTypeVariable)
    case _ => false
  }

  /** The primitive a non-nullable box class type (`java.lang.Integer`) stands for, if it is one:
   *  the slot a primitive type argument (`List[Int]`) leaves for a type variable. */
  def primitiveOfNonNullBox(slot: TypedAST.Type): Option[TypedAST.BasicType] = CallSupports.helpers match {
    case null => standInPrimitiveOfNonNullBox(slot)
    case viaOnion => Option(viaOnion.primitiveOfNonNullBox(slot))
  }

  private def standInPrimitiveOfNonNullBox(slot: TypedAST.Type): Option[TypedAST.BasicType] = slot match {
    case ct: TypedAST.ClassType if !slot.isNullable => onion.compiler.toolbox.Boxing.primitiveOfBoxName(ct.name)
    case _ => None
  }

  /** Information about named arguments in an argument list */
  case class NamedArgInfo(namedArgNames: Set[String], positionalCount: Int)

  /**
   * Extract named argument information from expression list.
   *
   * @param args List of argument expressions
   * @return NamedArgInfo containing named argument names and positional count
   */
  def extractNamedArgInfo(args: Seq[AST.Expression]): NamedArgInfo = CallSupports.helpers match {
    case null => standInExtractNamedArgInfo(args)
    case viaOnion =>
      val list = scala.jdk.javaapi.CollectionConverters.asJava(args)
      NamedArgInfo(scala.jdk.javaapi.CollectionConverters.asScala(viaOnion.namedArgNames(list)).toSet, viaOnion.positionalCount(list))
  }

  private def standInExtractNamedArgInfo(args: Seq[AST.Expression]): NamedArgInfo = {
    val namedArgNames = args.collect { case na: AST.NamedArgument => na.name }.toSet
    val positionalCount = args.takeWhile(!_.isInstanceOf[AST.NamedArgument]).size
    NamedArgInfo(namedArgNames, positionalCount)
  }

  /**
   * Check if an argument list contains any named arguments.
   *
   * @param args List of argument expressions
   * @return true if any named arguments are present
   */
  def hasNamedArguments(args: List[AST.Expression]): Boolean = CallSupports.helpers match {
    case null => args.exists(_.isInstanceOf[AST.NamedArgument])
    case viaOnion => viaOnion.hasNamedArguments(scala.jdk.javaapi.CollectionConverters.asJava(args))
  }

  /**
   * Filter methods by named argument compatibility.
   *
   * A method is compatible if:
   * 1. All named argument names are valid parameter names
   * 2. The positional argument count doesn't exceed the parameter count
   *
   * @param candidates Set of candidate methods
   * @param info Named argument information
   * @return List of compatible methods
   */
  def filterByNamedArgs(candidates: JTreeSet[Method], info: NamedArgInfo): List[Method] = CallSupports.helpers match {
    case null => standInFilterByNamedArgs(candidates, info)
    case viaOnion =>
      val names = scala.jdk.javaapi.CollectionConverters.asJava(info.namedArgNames)
      candidates.asScala.filter(m => viaOnion.isCompatibleWithNamedArgs(m, names, info.positionalCount)).toList
  }

  private def standInFilterByNamedArgs(candidates: JTreeSet[Method], info: NamedArgInfo): List[Method] =
    candidates.asScala.filter { method =>
      val paramNames = method.argumentsWithDefaults.map(_.name).toSet
      info.namedArgNames.subsetOf(paramNames) && info.positionalCount <= method.arguments.length
    }.toList

  /**
   * Find the first named argument whose name is not a parameter of any candidate.
   *
   * Candidate filtering (`filterByNamedArgs`) drops every overload as soon as one
   * named argument doesn't match, so by the time the caller sees an empty result it
   * no longer knows *why*. This re-checks the original (unfiltered) candidates to
   * tell a genuine arity/type mismatch apart from a misspelled argument name, so the
   * caller can report UNKNOWN_PARAMETER_NAME (E0043) instead of a generic not-found.
   *
   * @param candidates Original candidates, before named-argument filtering
   * @param args Argument list as written at the call site
   * @return The first offending named argument, if any
   */
  def findUnknownNamedArg(candidates: Iterable[Method], args: Seq[AST.Expression]): Option[AST.NamedArgument] = CallSupports.helpers match {
    case null => standInFindUnknownNamedArg(candidates, args)
    case viaOnion => Option(viaOnion.findUnknownNamedArg(scala.jdk.javaapi.CollectionConverters.asJavaCollection(candidates), scala.jdk.javaapi.CollectionConverters.asJava(args)))
  }

  private def standInFindUnknownNamedArg(candidates: Iterable[Method], args: Seq[AST.Expression]): Option[AST.NamedArgument] = {
    if (candidates.isEmpty) None
    else {
      val paramNameSets = candidates.map(_.argumentsWithDefaults.map(_.name).toSet)
      args.collectFirst {
        case named: AST.NamedArgument if !paramNameSets.exists(_.contains(named.name)) => named
      }
    }
  }

  /**
   * Every parameter name across a set of overload candidates, for use as the
   * "did you mean" suggestion pool when a named argument matches none of them.
   */
  def parameterNameCandidates(candidates: Iterable[Method]): Array[String] = CallSupports.helpers match {
    // The pool's order is a Scala set's, so the suggestion it gives stays the same.
    case null => candidates.flatMap(_.argumentsWithDefaults.map(_.name)).toSet.toArray
    case viaOnion => scala.jdk.javaapi.CollectionConverters.asScala(viaOnion.parameterNames(scala.jdk.javaapi.CollectionConverters.asJavaCollection(candidates))).toSet.toArray
  }

  /**
   * Fill missing arguments with default values.
   *
   * If params array is smaller than the method's parameter count,
   * the remaining slots are filled with default values.
   *
   * @param params Partially filled parameter array
   * @param method Method with default arguments
   * @return Some(complete array) if all missing params have defaults, None otherwise
   */
  def fillDefaultArguments(params: Array[Term], method: Method): Option[Array[Term]] = CallSupports.helpers match {
    case null => standInFillDefaultArguments(params, method)
    case viaOnion => Option(viaOnion.fillDefaultArguments(params, method))
  }

  private def standInFillDefaultArguments(params: Array[Term], method: Method): Option[Array[Term]] = {
    val argsWithDefaults = method.argumentsWithDefaults
    if (params.length >= argsWithDefaults.length) {
      Some(params)
    } else {
      val result = new Array[Term](argsWithDefaults.length)
      System.arraycopy(params, 0, result, 0, params.length)
      var i = params.length
      while (i < argsWithDefaults.length) {
        argsWithDefaults(i).defaultValue match {
          case Some(term) => result(i) = term
          case None => return None
        }
        i += 1
      }
      Some(result)
    }
  }

  /** A lambda argument whose parameter types must come from the callee (bidirectional inference), or whose body never returns normally. */
  def hasUntypedParams(closure: AST.ClosureExpression): Boolean = CallSupports.helpers match {
    case null => standInHasUntypedParams(closure)
    case viaOnion => viaOnion.hasUntypedParams(closure)
  }

  private def standInHasUntypedParams(closure: AST.ClosureExpression): Boolean =
    closure.args.exists(_.typeRef == null) || ClosureBodyAnalysis.neverReturnsNormally(closure)

  /** Positions of arguments that are lambdas with untyped parameters; the shared empty set when there are none (the common case). */
  def untypedClosureIndicesOf(args: List[AST.Expression]): Set[Int] = CallSupports.helpers match {
    case null => standInUntypedClosureIndicesOf(args)
    case viaOnion =>
      val found = viaOnion.untypedClosureIndices(scala.jdk.javaapi.CollectionConverters.asJava(args))
      if (found.length == 0) Set.empty else found.toSet
  }

  private def standInUntypedClosureIndicesOf(args: List[AST.Expression]): Set[Int] = {
    var i = 0
    var found: Set[Int] = null
    var rest = args
    while (rest.nonEmpty) {
      if (isClosureWithUntypedParams(rest.head)) { if (found == null) found = Set.empty; found = found + i }
      i += 1
      rest = rest.tail
    }
    if (found == null) Set.empty else found
  }

  def isClosureWithUntypedParams(expr: AST.Expression): Boolean = CallSupports.helpers match {
    case null => standInIsClosureWithUntypedParams(expr)
    case viaOnion => viaOnion.isClosureWithUntypedParams(expr)
  }

  private def standInIsClosureWithUntypedParams(expr: AST.Expression): Boolean =
    expr match {
      case closure: AST.ClosureExpression => hasUntypedParams(closure)
      case block: AST.BlockExpression if block.elements.nonEmpty =>
        block.elements.last match {
          case closure: AST.ClosureExpression => hasUntypedParams(closure)
          case _ => false
        }
      case _ => false
    }

  /**
   * Makes a call's explicit arguments run in the order they are written (#2767).
   *
   * Named arguments bind by name, so `f(b = x(), a = y())` fills slot `a` from
   * the second argument. `params` is in parameter order, and the JVM evaluates it
   * in that order, which ran `y()` before `x()`. When the written order differs,
   * each explicit argument that is not a constant is stored in a temporary, in
   * written order, at the first explicit slot; every slot then reads its
   * temporary. The receiver still runs first. An omitted default keeps its slot's
   * place: one before the first explicit slot runs before every explicit argument,
   * the others after them (#2801).
   *
   * Returns `params` unchanged when the arguments are already in order, when every
   * reordered argument is side-effect-free (so order cannot be observed), or when
   * the shape is one this does not handle (a vararg array, a missing context, a
   * void- or bottom-typed argument).
   */
  def evaluateInWrittenOrder(
    args: Seq[AST.Expression],
    paramNames: Seq[String],
    params: Array[Term],
    context: LocalContext
  ): Array[Term] = CallSupports.helpers match {
    case null => standInEvaluateInWrittenOrder(args, paramNames, params, context)
    case viaOnion => viaOnion.evaluateInWrittenOrder(scala.jdk.javaapi.CollectionConverters.asJava(args), scala.jdk.javaapi.CollectionConverters.asJava(paramNames), params, context)
  }

  private def standInEvaluateInWrittenOrder(
    args: Seq[AST.Expression],
    paramNames: Seq[String],
    params: Array[Term],
    context: LocalContext
  ): Array[Term] = {
    if (context == null || !args.exists(_.isInstanceOf[AST.NamedArgument])) return params
    val positional = args.takeWhile(!_.isInstanceOf[AST.NamedArgument]).size
    val order: Seq[Int] = (0 until positional) ++ args.drop(positional).collect {
      case named: AST.NamedArgument => paramNames.indexOf(named.name)
    }
    if (order.exists(i => i < 0 || i >= params.length) || order.distinct.size != order.size) return params
    if (order == order.sorted) return params
    if (order.exists(i => params(i) == null || params(i).`type` == null || params(i).`type`.isBottomType ||
        params(i).`type` == TypedAST.BasicType.VOID)) return params
    // Arguments that cannot run code, throw or write anything give the same result in any
    // order. Leaving them in place keeps a call free of temporaries, which an
    // `@TailRecursive` group needs (#2800).
    if (order.forall(i => isSideEffectFree(params(i)))) return params

    val result = params.clone()
    val stores = scala.collection.mutable.ArrayBuffer[Term]()
    order.foreach { i =>
      val term = params(i)
      if (!isConstant(term)) {
        val tp = term.`type`
        val bind = new ClosureLocalBinding(0, context.add(context.newName, tp, isMutable = false), tp, isMutable = false)
        stores += new TypedAST.SetLocal(bind, term)
        result(i) = new TypedAST.RefLocal(bind)
      }
    }
    if (stores.isEmpty) return params
    val first = order.min
    result(first) = new TypedAST.Begin((stores :+ result(first)).toArray)
    result
  }

  /**
   * Whether `term` only reads locals and computes on primitives: no call, no field or
   * array access, no store, nothing that can throw. Division and remainder are left out
   * (an integer division by zero throws), and so is `==` on references (it calls `equals`).
   */
  private def isSideEffectFree(term: Term): Boolean = term match {
    case _ if isConstant(term) => true
    case _: TypedAST.RefLocal => true
    case u: TypedAST.UnaryTerm => u.`type`.isBasicType && isSideEffectFree(u.operand)
    case b: TypedAST.BinaryTerm =>
      import TypedAST.BinaryTerm.Kind
      b.kind != Kind.DIVIDE && b.kind != Kind.MOD && b.kind != Kind.ELVIS &&
        b.`type`.isBasicType && b.lhs.`type`.isBasicType && b.rhs.`type`.isBasicType &&
        isSideEffectFree(b.lhs) && isSideEffectFree(b.rhs)
    case _ => false
  }

  private def isConstant(term: Term): Boolean = term match {
    case _: TypedAST.IntValue | _: TypedAST.LongValue | _: TypedAST.DoubleValue | _: TypedAST.FloatValue |
         _: TypedAST.ShortValue | _: TypedAST.ByteValue | _: TypedAST.CharacterValue | _: TypedAST.BoolValue |
         _: TypedAST.StringValue | _: TypedAST.NullValue => true
    case _ => false
  }
}
