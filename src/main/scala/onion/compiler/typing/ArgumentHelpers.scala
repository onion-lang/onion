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

  private def mentionsTypeVariable(t: TypedAST.Type): Boolean =
    CallSupports.helpers.mentionsTypeVariable(t)

  /** The primitive a non-nullable box class type (`java.lang.Integer`) stands for, if it is one:
   *  the slot a primitive type argument (`List[Int]`) leaves for a type variable. */
  def primitiveOfNonNullBox(slot: TypedAST.Type): Option[TypedAST.BasicType] =
    Option(CallSupports.helpers.primitiveOfNonNullBox(slot))

  /** Information about named arguments in an argument list */
  case class NamedArgInfo(namedArgNames: Set[String], positionalCount: Int)

  /**
   * Extract named argument information from expression list.
   *
   * @param args List of argument expressions
   * @return NamedArgInfo containing named argument names and positional count
   */
  def extractNamedArgInfo(args: Seq[AST.Expression]): NamedArgInfo = {
    val viaOnion = CallSupports.helpers
    val list = scala.jdk.javaapi.CollectionConverters.asJava(args)
    NamedArgInfo(scala.jdk.javaapi.CollectionConverters.asScala(viaOnion.namedArgNames(list)).toSet, viaOnion.positionalCount(list))
  }

  /**
   * Check if an argument list contains any named arguments.
   *
   * @param args List of argument expressions
   * @return true if any named arguments are present
   */
  def hasNamedArguments(args: List[AST.Expression]): Boolean =
    CallSupports.helpers.hasNamedArguments(scala.jdk.javaapi.CollectionConverters.asJava(args))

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
  def filterByNamedArgs(candidates: JTreeSet[Method], info: NamedArgInfo): List[Method] = {
    val viaOnion = CallSupports.helpers
    val names = scala.jdk.javaapi.CollectionConverters.asJava(info.namedArgNames)
    candidates.asScala.filter(m => viaOnion.isCompatibleWithNamedArgs(m, names, info.positionalCount)).toList
  }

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
  def findUnknownNamedArg(candidates: Iterable[Method], args: Seq[AST.Expression]): Option[AST.NamedArgument] =
    Option(CallSupports.helpers.findUnknownNamedArg(scala.jdk.javaapi.CollectionConverters.asJavaCollection(candidates), scala.jdk.javaapi.CollectionConverters.asJava(args)))

  /**
   * Every parameter name across a set of overload candidates, for use as the
   * "did you mean" suggestion pool when a named argument matches none of them.
   */
  def parameterNameCandidates(candidates: Iterable[Method]): Array[String] =
    scala.jdk.javaapi.CollectionConverters.asScala(CallSupports.helpers.parameterNames(scala.jdk.javaapi.CollectionConverters.asJavaCollection(candidates))).toSet.toArray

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
  def fillDefaultArguments(params: Array[Term], method: Method): Option[Array[Term]] =
    Option(CallSupports.helpers.fillDefaultArguments(params, method))

  /** A lambda argument whose parameter types must come from the callee (bidirectional inference), or whose body never returns normally. */
  def hasUntypedParams(closure: AST.ClosureExpression): Boolean =
    CallSupports.helpers.hasUntypedParams(closure)

  /** Positions of arguments that are lambdas with untyped parameters; the shared empty set when there are none (the common case). */
  def untypedClosureIndicesOf(args: List[AST.Expression]): Set[Int] = {
    val viaOnion = CallSupports.helpers
    val found = viaOnion.untypedClosureIndices(scala.jdk.javaapi.CollectionConverters.asJava(args))
    if (found.length == 0) Set.empty else found.toSet
  }

  def isClosureWithUntypedParams(expr: AST.Expression): Boolean =
    CallSupports.helpers.isClosureWithUntypedParams(expr)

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
  ): Array[Term] =
    CallSupports.helpers.evaluateInWrittenOrder(scala.jdk.javaapi.CollectionConverters.asJava(args), scala.jdk.javaapi.CollectionConverters.asJava(paramNames), params, context)

}
