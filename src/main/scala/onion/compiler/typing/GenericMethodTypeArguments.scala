package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*

import scala.collection.mutable.HashMap

private[typing] object GenericMethodTypeArguments {

  private def mentionsTypeParam(t: Type, names: Set[String]): Boolean = t match {
    case tv: TypeVariableType => names.contains(tv.name)
    case applied: AppliedClassType => applied.typeArguments.exists(mentionsTypeParam(_, names))
    case at: ArrayType => mentionsTypeParam(at.base, names)
    case n: NullableType => mentionsTypeParam(n.innerType, names)
    case w: WildcardType => mentionsTypeParam(w.upperBound, names) || Option(w.lowerBoundOrNull).exists(mentionsTypeParam(_, names))
    case _ => false
  }

  /** Whether `t` mentions any type variable, a method's or an enclosing class's. */
  private def mentionsTypeVariable(t: Type): Boolean = t match {
    case _: TypeVariableType => true
    case applied: AppliedClassType => applied.typeArguments.exists(mentionsTypeVariable)
    case at: ArrayType => mentionsTypeVariable(at.base)
    case n: NullableType => mentionsTypeVariable(n.innerType)
    case w: WildcardType => mentionsTypeVariable(w.upperBound) || Option(w.lowerBoundOrNull).exists(mentionsTypeVariable)
    case _ => false
  }

  private def typeParamsIn(t: Type, names: Set[String]): Set[String] = t match {
    case tv: TypeVariableType => if (names.contains(tv.name)) Set(tv.name) else Set.empty
    case applied: AppliedClassType => applied.typeArguments.toSet.flatMap(typeParamsIn(_, names))
    case at: ArrayType => typeParamsIn(at.base, names)
    case n: NullableType => typeParamsIn(n.innerType, names)
    case w: WildcardType => typeParamsIn(w.upperBound, names) ++ Option(w.lowerBoundOrNull).toSet.flatMap(typeParamsIn(_, names))
    case _ => Set.empty
  }

  def explicitFromMappedArgs(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    mappedArgs: Array[Type],
    classSubst: scala.collection.immutable.Map[String, Type],
    reportErrors: Boolean = true,
    typeArgNodes: Array[AST.TypeNode] = null
  ): Option[scala.collection.immutable.Map[String, Type]] = {
    val rootClass = typing.rootClass
    def reportError(node: AST.Node, error: SemanticError, items: AnyRef*): Unit =
      typing.report(error, node, items*)
    def boxedTypeArg(arg: Type): Type = typing.boxedTypeArgument(arg)
    val typeParams = method.typeParameters
    if (typeParams.isEmpty) {
      if (reportErrors) {
        reportError(callNode, METHOD_NOT_GENERIC, method.affiliation.name, method.name)
      }
      return None
    }
    if (typeParams.length != mappedArgs.length) {
      if (reportErrors) {
        reportError(
          callNode,
          METHOD_TYPE_ARGUMENT_ARITY_MISMATCH,
          method.affiliation.name,
          method.name,
          Integer.valueOf(typeParams.length),
          Integer.valueOf(mappedArgs.length)
        )
      }
      return None
    }

    // Box primitive type arguments (Int -> Integer) so that the substitution
    // map matches what inference produces via Constraints.unify, which boxes
    // primitives before inserting them.  Without boxing, List[T] with T=int
    // becomes List[int], and the invariant type-argument check rejects
    // ArrayList[Integer] even though the code is correct.
    val subst = typeParams.zip(mappedArgs).map { case (p, a) => p.name -> boxedTypeArg(a) }.toMap

    val allBoundsOk = typeParams.indices.forall { i =>
      val tp = typeParams(i)
      val upper0 = tp.upperBound.orElse(rootClass)
      val upper = TypeSubstitution.substituteType(upper0, classSubst, subst, defaultToBound = true)
      val arg = mappedArgs(i)
      // Nullability must be checked apart from assignability: Object accepts
      // T? by the top-type rule, so isAssignable can't reject String? for a
      // non-null Object bound on its own
      // Read with its type arguments, not by erasure (#2864): a `Cat` that is an `Animal[Dog]`
      // does not meet `Animal[Cat]`.
      def meets(a: Type): Boolean =
        TypeRules.isAssignable(upper, a) && !TypeRelations.ownViewRejects(typing.table_, upper, a)
      val ok = arg match {
        case n: NullableType =>
          tp.nullability != Nullability.NonNull && meets(boxedTypeArg(n.innerType))
        case _ =>
          meets(boxedTypeArg(arg))
      }
      if (!ok) {
        if (reportErrors) {
          val position = if (typeArgNodes == null || i >= typeArgNodes.length) callNode else typeArgNodes(i)
          reportError(position, INCOMPATIBLE_TYPE, upper, arg)
        }
        false
      } else true
    }
    if (!allBoundsOk) return None

    Some(subst)
  }

  def infer(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    args: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type]
  ): scala.collection.immutable.Map[String, Type] =
    infer(typing, callNode, method, args, classSubst, null)

  /**
   * Infer type arguments, but only return those that were actually constrained.
   * Type parameters that would default to their bound are NOT included in the result.
   * This is useful for preliminary inference before closure typing, where we want
   * to preserve type variables for closure return type inference.
   *
   * `args` is aligned positionally with the method's formal parameters and MAY
   * contain `null` slots for arguments not yet typed (e.g. untyped-parameter
   * closures whose SAM parameter types are still being inferred). Those slots
   * are skipped, so the remaining arguments still unify against their correct
   * formal positions regardless of argument order (issue #256). Callers that
   * hold only the resolved arguments must preserve their positions rather than
   * collapsing them, or a determining argument after a closure would unify
   * against the wrong formal and leave a type variable unbound.
   */
  def inferWithoutDefaults(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    args: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    expectedReturn: Type = null
  ): scala.collection.immutable.Map[String, Type] =
    if (method.typeParameters.isEmpty) scala.collection.immutable.Map.empty
    else constraints(typing, callNode, method, args, classSubst, expectedReturn, reportErrors = true).constrainedOnly()

  def explicit(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    typeArgs: List[AST.TypeNode],
    classSubst: scala.collection.immutable.Map[String, Type]
  ): Option[scala.collection.immutable.Map[String, Type]] = {
    val mappedArgsOpt = typeArgs.foldLeft(Option(Array.empty[Type])) { (accOpt, typeArg) =>
      accOpt.flatMap { acc =>
        typing.mapFrom(typeArg).flatMap { mapped =>
          if (mapped eq BasicType.VOID) {
            typing.report(TYPE_ARGUMENT_MUST_BE_REFERENCE, typeArg, mapped.name)
            None
          } else Some(acc :+ mapped)
        }
      }
    }
    mappedArgsOpt.flatMap(mappedArgs =>
      explicitFromMappedArgs(typing, callNode, method, mappedArgs, classSubst, typeArgNodes = typeArgs.toArray)
    )
  }

  def infer(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    args: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    expectedReturn: Type,
    reportErrors: Boolean = true
  ): scala.collection.immutable.Map[String, Type] =
    if (method.typeParameters.isEmpty) scala.collection.immutable.Map.empty
    else constraints(typing, callNode, method, args, classSubst, expectedReturn, reportErrors).withDefaults()

  /**
   * `infer` for overload selection: `None` when this call leaves no type argument that meets
   * every limit it places on it, so the method does not apply. "A generic method applies only
   * if some `U` satisfies all its limits" (#2431): `Collections::copy(List[T], List[Object])`
   * has none, and another overload is chosen instead, or the call is E0005.
   */
  def inferApplicable(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    args: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    expectedReturn: Type
  ): Option[scala.collection.immutable.Map[String, Type]] =
    if (method.typeParameters.isEmpty) Some(scala.collection.immutable.Map.empty)
    else {
      val run = constraints(typing, callNode, method, args, classSubst, expectedReturn, reportErrors = false)
      val subst = run.withDefaults()
      Option.unless(run.limitsConflict)(subst)
    }

  /** One call's constraints, as the Onion inference collects them. */
  private trait Run {
    def constrainedOnly(): scala.collection.immutable.Map[String, Type]
    def withDefaults(): scala.collection.immutable.Map[String, Type]
    def limitsConflict: Boolean
  }

  /** The Onion answer, a mutable map read out in its order. */
  private final class OnionRun(run: InferenceConstraints) extends Run {
    private def read(m: java.util.Map[String, Type]): scala.collection.immutable.Map[String, Type] = {
      val out = HashMap[String, Type]()
      m.forEach((k, v) => out += k -> v)
      out.toMap
    }
    def constrainedOnly(): scala.collection.immutable.Map[String, Type] = read(run.constrainedOnly())
    def withDefaults(): scala.collection.immutable.Map[String, Type] = read(run.withDefaults())
    def limitsConflict: Boolean = run.limitsConflict()
  }

  private def constraints(
    typing: Typing,
    callNode: AST.Node,
    method: Method,
    args: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    expectedReturn: Type,
    reportErrors: Boolean
  ): Run = MethodTypeInference.inOnion match {
    case onion =>
      new OnionRun(onion.constraints(new InferenceHost(typing, callNode, reportErrors, classSubst, expectedReturn), method, args))
  }

}
