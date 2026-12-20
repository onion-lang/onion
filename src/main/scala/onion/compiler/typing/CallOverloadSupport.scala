package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import java.util.{TreeSet => JTreeSet}


import ArgumentHelpers.{extractNamedArgInfo, filterByNamedArgs, fillDefaultArguments}

private[typing] enum CandidateSelection[+A] {
  case NoMatch
  case Ambiguous(first: A, second: A)
  case Selected(value: A)
}

private[typing] final case class ApplicableMethod(
  method: Method,
  expectedArgs: Array[Type],
  methodSubst: scala.collection.immutable.Map[String, Type]
)

/**
 * Which applicable overload a call takes. `src/main/onion-late/onion/compiler/typing/
 * OnionOverloadSpecificity.on` implements it; [[CallOverloadSupport]] keeps its Scala bodies
 * as the stand-in. `mostSpecific` answers with no candidate (no match), one (chosen) or two
 * (ambiguous).
 */
trait OverloadSpecificity {
  def mostSpecific(applicable: Array[ApplicableMethod], relevant: Array[Int], argTypes: Array[Type]): Array[ApplicableMethod]
  def preferDirectLambdaSlots(applicable: Array[ApplicableMethod], closureIndices: Array[Int], closureArities: Array[Int]): Array[ApplicableMethod]
  def isStaticApplicable(method: Method, expectedArgs: Array[Type], params: Array[Term], table: ClassTable): Boolean
}

object OverloadSpecificity {
  private val chosen: OverloadSpecificity =
    if (System.getProperty("onion.specificity", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionOverloadSpecificity").getConstructor().newInstance().asInstanceOf[OverloadSpecificity]
      catch { case _: ClassNotFoundException => null }
  def inOnion: OverloadSpecificity = if (chosen == null || StandIns.forced) null else chosen
}

private[compiler] final class CallOverloadSupport(
  typing: Typing,
  calls: MethodCallTyping
) {
  /**
   * Picks the overload a call with named arguments means. Parameter names come first: an
   * overload must have every name used and a value for each parameter without a default.
   * When more than one overload is left, the arguments' types decide, as for a positional
   * call (#2756): `f(name = "s")` beside `f(name: Long)` and `f(name: String)` is the
   * `String` one. Each argument is then typed once, here, and kept in `pretyped` for
   * [[MethodCallTyping.processNamedArguments]] to reuse. None when an argument fails to
   * type (its error is already reported).
   */
  def selectNamedArgumentMethod(
    candidates: JTreeSet[Method],
    args: List[AST.Expression],
    context: LocalContext,
    classSubstFor: Method => scala.collection.immutable.Map[String, Type],
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): Option[CandidateSelection[Method]] = {
    val info = extractNamedArgInfo(args)
    val byName = filterByNamedArgs(candidates, info)

    if (byName.isEmpty) Some(CandidateSelection.NoMatch)
    else if (byName.length == 1) Some(CandidateSelection.Selected(byName.head))
    else {
      val complete = byName.filter(method => coversRequiredParameters(method, args, info))
      if (complete.length == 1) Some(CandidateSelection.Selected(complete.head))
      else if (complete.isEmpty) Some(CandidateSelection.Ambiguous(byName(0), byName(1)))
      else narrowNamedByArgumentTypes(complete, args, info, context, classSubstFor, pretyped)
    }
  }

  /** The parameter slot each argument fills, in the order written; -1 for a name the method lacks. */
  private def namedArgumentSlots(method: Method, args: List[AST.Expression], info: ArgumentHelpers.NamedArgInfo): List[Int] = {
    val paramNames = method.argumentsWithDefaults.map(_.name)
    args.zipWithIndex.map {
      case (named: AST.NamedArgument, _) => paramNames.indexOf(named.name)
      case (_, index) => if (index < info.positionalCount) index else -1
    }
  }

  private def coversRequiredParameters(method: Method, args: List[AST.Expression], info: ArgumentHelpers.NamedArgInfo): Boolean = {
    val filled = namedArgumentSlots(method, args, info).toSet
    method.argumentsWithDefaults.indices.forall(i => filled.contains(i) || method.argumentsWithDefaults(i).defaultValue.isDefined)
  }

  private def narrowNamedByArgumentTypes(
    applicable: List[Method],
    args: List[AST.Expression],
    info: ArgumentHelpers.NamedArgInfo,
    context: LocalContext,
    classSubstFor: Method => scala.collection.immutable.Map[String, Type],
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): Option[CandidateSelection[Method]] = {
    val ambiguous = CandidateSelection.Ambiguous(applicable(0), applicable(1))
    // A vararg overload's slots do not map one to one; keep today's answer for it.
    if (applicable.exists(_.isVararg)) return Some(ambiguous)

    val values = args.map {
      case named: AST.NamedArgument => named.value
      case positional => positional
    }
    var failed = false
    val terms = values.map { value =>
      calls.typed(value, context, null) match {
        case Some(term) => pretyped.put(value, term); term
        case None => failed = true; null
      }
    }
    if (failed) return None

    val fitting = applicable.flatMap { method =>
      val slots = namedArgumentSlots(method, args, info)
      val formals = TypeSubst.args(method, classSubstFor(method), scala.collection.immutable.Map.empty)
      val projected = slots.map(slot => if (slot >= 0 && slot < formals.length) formals(slot) else null).toArray
      val fits = projected.indices.forall { i =>
        val formal = projected(i)
        formal != null && (
          TypeCheckingHelpers.containsTypeVariable(formal) ||
            calls.isAssignableWithBoxing(formal, terms(i).`type`) ||
            TypeRules.emptyCollectionLiteralAccepts(formal, terms(i))
        )
      }
      Option.when(fits)(ApplicableMethod(method, projected, scala.collection.immutable.Map.empty))
    }

    fitting match {
      case Nil => Some(ambiguous)
      case only :: Nil => Some(CandidateSelection.Selected(only.method))
      case several =>
        selectMostSpecificApplicable(several, argTypes = terms.map(_.`type`).toArray) match {
          case CandidateSelection.Selected(best) =>
            // Two overloads can take the same types in a different order (`k(a: Int, b: String)`
            // and `k(b: String, a: Int)` called as `k(a = 1, b = "x")`): neither is more specific.
            several.find(other => (other ne best) && isMoreSpecific(other.expectedArgs, best.expectedArgs, Nil)) match {
              case Some(tie) => Some(CandidateSelection.Ambiguous(best.method, tie.method))
              case None => Some(CandidateSelection.Selected(best.method))
            }
          case CandidateSelection.Ambiguous(a, b) => Some(CandidateSelection.Ambiguous(a.method, b.method))
          case CandidateSelection.NoMatch => Some(ambiguous)
        }
    }
  }

  def collectStaticApplicables(
    typeRef: ClassType,
    candidates: Iterable[Method],
    node: AST.Node,
    params: Array[Term],
    expected: Type,
    mappedTypeArgs: Option[Array[Type]] = None,
    reportExplicitTypeArgErrors: Boolean = false
  ): List[ApplicableMethod] =
    val classSubst = TypeSubstitution.classSubstitution(typeRef) // same for every candidate
    candidates.flatMap { method =>
      val methodSubstOpt = mappedTypeArgs match {
        case Some(mapped) =>
          GenericMethodTypeArguments.explicitFromMappedArgs(
            typing,
            node,
            method,
            mapped,
            classSubst,
            reportErrors = reportExplicitTypeArgErrors
          )
        case None =>
          // Applicability collection over all candidates: suppress bound-check
          // errors so a discarded bounded overload cannot leak its constraint
          // onto the call (issue #298). The selected method is re-inferred with
          // errors on in buildResolvedCall/resolveMethodTypeArgs.
          // A candidate whose limits leave no type argument does not apply (#2431).
          GenericMethodTypeArguments.inferApplicable(typing, node, method, params, classSubst, expected)
      }
      methodSubstOpt.flatMap { methodSubst =>
        val expectedArgs = TypeSubst.args(method, classSubst, methodSubst)
        Option.when(isStaticApplicable(method, expectedArgs, params))(
          ApplicableMethod(method, expectedArgs, methodSubst)
        )
      }
    }.toList

  def collectPartialInstanceApplicables(
    receiverType: Type,
    candidates: Iterable[Method],
    node: AST.Node,
    params: Array[Term],
    expected: Type
  ): List[ApplicableMethod] = {
    val knownParams = params.filter(_ != null)
    val knownParamIndices = params.zipWithIndex.collect {
      case (term, index) if term != null => (index, term)
    }
    val argsCount = params.length

    val classSubst = TypeSubstitution.classSubstitution(receiverType) // same for every candidate
    candidates.flatMap { method =>
      val methodArgCount = method.argumentCount
      val countOk =
        if (method.isVararg) argsCount >= method.minArguments
        else argsCount >= method.minArguments && argsCount <= methodArgCount

      if (!countOk) None
      else {
        // Applicability collection: suppress bound errors so a discarded bounded
        // overload cannot leak its constraint onto the call (issue #298).
        // A candidate whose limits leave no type argument does not apply (#2431).
        GenericMethodTypeArguments.inferApplicable(typing, node, method, knownParams, classSubst, expected).flatMap { methodSubst =>
          val expectedArgs = TypeSubst.args(method, classSubst, methodSubst)
          Option.when(
            knownParamIndices.forall { case (index, term) =>
              isApplicableAtIndex(method, expectedArgs, index, term.`type`) ||
                (index < expectedArgs.length && TypeRules.emptyCollectionLiteralAccepts(expectedArgs(index), term))
            }
          )(ApplicableMethod(method, expectedArgs, methodSubst))
        }
      }
    }.toList
  }

  /**
   * SAM overload disambiguation: at a closure-argument position, drop candidates
   * whose functional-interface parameter is value/void incompatible with the
   * lambda body (e.g. `submit(() -> 42)` keeps submit(Callable), drops
   * submit(Runnable)). `matchesSam(i, samParamType)` is Some(true/false) when the
   * compatibility is known and None when it is not (then the candidate is kept).
   * Returns the original list unchanged unless filtering leaves a smaller,
   * non-empty set.
   */
  def disambiguateClosureOverloads(
    applicable: List[ApplicableMethod],
    closureIndices: Set[Int],
    matchesSam: (Int, Type) => Option[Boolean]
  ): List[ApplicableMethod] = {
    if (applicable.length <= 1 || closureIndices.isEmpty) return applicable
    val filtered = applicable.filter { am =>
      closureIndices.forall { i =>
        if (i >= am.expectedArgs.length) true
        else matchesSam(i, am.expectedArgs(i)) match {
          case Some(compatible) => compatible
          case None => true
        }
      }
    }
    if (filtered.nonEmpty && filtered.length < applicable.length) filtered else applicable
  }

  /**
   * Rule 3 on #2447, as for extension methods: when an untyped lambda fits both a parameter
   * that takes it as it is (an Onion function type of its arity, `Object`, a type variable)
   * and one that needs a SAM conversion (`Function[String, String]`), the first wins.
   * Returns the original list unless that leaves a smaller, non-empty set.
   */
  def preferDirectLambdaSlots(
    applicable: List[ApplicableMethod],
    closureArities: Map[Int, Int]
  ): List[ApplicableMethod] = OverloadSpecificity.inOnion match {
    case null => standInPreferDirectLambdaSlots(applicable, closureArities)
    case onion =>
      val (indices, arities) = closureArities.toArray.unzip
      onion.preferDirectLambdaSlots(applicable.toArray, indices, arities).toList
  }

  private def standInPreferDirectLambdaSlots(
    applicable: List[ApplicableMethod],
    closureArities: Map[Int, Int]
  ): List[ApplicableMethod] = {
    if (applicable.length <= 1 || closureArities.isEmpty) return applicable
    def direct(param: Type, arity: Int): Boolean = param match {
      case _: TypeVariableType => true
      case ct: ClassType => ct.name == "java.lang.Object" || ct.name == "onion.Function" + arity
      case _ => false
    }
    val filtered = applicable.filter { am =>
      closureArities.forall { case (i, arity) => i >= am.expectedArgs.length || direct(am.expectedArgs(i), arity) }
    }
    if (filtered.nonEmpty && filtered.length < applicable.length) filtered else applicable
  }

  def selectMostSpecificApplicable(
    applicable0: List[ApplicableMethod],
    relevantIndices: Seq[Int] = Nil,
    argTypes: Array[Type] = null
  ): CandidateSelection[ApplicableMethod] = OverloadSpecificity.inOnion match {
    case null => standInSelectMostSpecificApplicable(applicable0, relevantIndices, argTypes)
    case onion =>
      val chosen = onion.mostSpecific(applicable0.toArray, relevantIndices.toArray, argTypes)
      chosen.length match {
        case 0 => CandidateSelection.NoMatch
        case 1 => CandidateSelection.Selected(chosen(0))
        case _ => CandidateSelection.Ambiguous(chosen(0), chosen(1))
      }
  }

  private def standInSelectMostSpecificApplicable(
    applicable0: List[ApplicableMethod],
    relevantIndices: Seq[Int],
    argTypes: Array[Type]
  ): CandidateSelection[ApplicableMethod] = {
    // Java-style phasing: varargs are only considered when no fixed-arity
    // method is applicable (List.of(1,2,3) prefers of(E,E,E) over of(E...))
    // A varargs overload handed its array in the last slot is a fixed-arity call and stays in
    // the first phase, as in Java: `s(arr)` with `s(Object)`/`s(Object...)` takes
    // `s(Object...)` (#2955). A `null` there is left to the second phase, as before.
    def fixedArity(a: ApplicableMethod): Boolean =
      !a.method.isVararg || (argTypes != null && argTypes.length == a.expectedArgs.length &&
        argTypes.nonEmpty && {
          val last = argTypes.last
          last != null && last.isArrayType && TypeRules.isSuperType(a.expectedArgs.last, last)
        })
    val phased =
      if (applicable0.exists(fixedArity)) applicable0.filter(fixedArity)
      else applicable0
    // `null` never fills a primitive slot: prefer the overloads it can (#2876). When every
    // overload takes a primitive there, keep them all so E0000 still reports at the `null`.
    val applicable =
      if (phased.length < 2 || argTypes == null) phased
      else {
        val nullOk = phased.filter { a =>
          argTypes.indices.forall { i =>
            val t = argTypes(i)
            !(t != null && t.isNullType && i < a.expectedArgs.length && a.expectedArgs(i).isBasicType)
          }
        }
        if (nullOk.nonEmpty) nullOk else phased
      }
    if (applicable.isEmpty) CandidateSelection.NoMatch
    else if (applicable.length == 1) CandidateSelection.Selected(applicable.head)
    else {
      // Two overloads can instantiate to the same parameter types: `of(E)` with E = String[]
      // and `of(E...)` with E = String, for `JList::of(sa)`. Their declared types then decide,
      // as in Java (`E[]` is more specific than `E`), so every call site picks the same one.
      def compareApplicable(a1: ApplicableMethod, a2: ApplicableMethod): Int = {
        val oneMore = isMoreSpecific(a1.expectedArgs, a2.expectedArgs, relevantIndices)
        val twoMore = isMoreSpecific(a2.expectedArgs, a1.expectedArgs, relevantIndices)
        if (oneMore && twoMore) {
          val (d1, d2) = (declaredErasure(a1), declaredErasure(a2))
          if (d1.length == d2.length && isMoreSpecific(d1, d2, relevantIndices) && !isMoreSpecific(d2, d1, relevantIndices)) -1
          else if (d1.length == d2.length && isMoreSpecific(d2, d1, relevantIndices) && !isMoreSpecific(d1, d2, relevantIndices)) 1
          // Neither is more specific even by its declared types (they differ only where an
          // untyped lambda goes): the first in declaration-independent order wins, so the
          // same call picks the same one in every compilation.
          else if (new MethodComparator().compare(a2.method, a1.method) < 0) 1
          else -1
        }
        else if (oneMore) -1
        else if (twoMore) 1
        else boxingTiebreak(a1.expectedArgs, a2.expectedArgs, argTypes)
      }

      val sorted = applicable.sortWith((a1, a2) => compareApplicable(a1, a2) < 0)
      if (sorted.length >= 2 && compareApplicable(sorted.head, sorted(1)) >= 0)
        CandidateSelection.Ambiguous(sorted.head, sorted(1))
      else
        CandidateSelection.Selected(sorted.head)
    }
  }

  /**
   * A static call to `method`, defaults filled. A `[T: Trait]` method also gets its dictionaries
   * here (#2768): left as their `null` defaults, the body failed at run time. None, with an error
   * reported, when one cannot be found.
   */
  def buildStaticCall(
    node: AST.Node,
    typeRef: ClassType,
    method: Method,
    params: Array[Term],
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type],
    context: LocalContext
  ): Option[Term] =
    fillDefaultArguments(params, method)
      .flatMap(filled => calls.injectDictionaries(node, method, filled, classSubst, methodSubst, context))
      .map { finalParams =>
      val call = new CallStatic(typeRef, method, finalParams)
      val castType = TypeSubst.result(method.returnType, classSubst, methodSubst)
      TypeSubst.withCast(call, castType)
    }

  private def isStaticApplicable(
    method: Method,
    expectedArgs: Array[Type],
    params: Array[Term]
  ): Boolean = OverloadSpecificity.inOnion match {
    case null => standInIsStaticApplicable(method, expectedArgs, params)
    case onion => onion.isStaticApplicable(method, expectedArgs, params, typing.table_)
  }

  private def standInIsStaticApplicable(
    method: Method,
    expectedArgs: Array[Type],
    params: Array[Term]
  ): Boolean =
    if (method.isVararg && expectedArgs.nonEmpty) {
      val fixedArgCount = expectedArgs.length - 1
      if (!expectedArgs.last.isArrayType) return false
      val varargType = expectedArgs.last.asInstanceOf[ArrayType]
      val componentType = varargType.base

      if (params.length < fixedArgCount) false
      else {
        val fixedMatch = (0 until fixedArgCount).forall { i =>
          calls.isAssignableWithBoxing(expectedArgs(i), params(i).`type`)
        }
        val varargMatch =
          if (params.length == expectedArgs.length) {
            val lastParamType = params.last.`type`
            (lastParamType.isArrayType && TypeRules.isSuperType(varargType, lastParamType)) ||
              calls.isAssignableWithBoxing(componentType, lastParamType)
          } else if (params.length > expectedArgs.length) {
            (fixedArgCount until params.length).forall { i =>
              calls.isAssignableWithBoxing(componentType, params(i).`type`)
            }
          } else {
            true
          }
        fixedMatch && varargMatch
      }
    } else {
      params.length >= method.minArguments &&
      params.length <= expectedArgs.length &&
      params.indices.forall(i =>
        isApplicableAtIndex(method, expectedArgs, i, params(i).`type`) ||
          TypeRules.emptyCollectionLiteralAccepts(expectedArgs(i), params(i)))
    }

  private def isApplicableAtIndex(
    method: Method,
    expectedArgs: Array[Type],
    index: Int,
    actualType: Type
  ): Boolean =
    if (!method.isVararg || expectedArgs.isEmpty) {
      index < expectedArgs.length && calls.isAssignableWithBoxing(expectedArgs(index), actualType)
    } else {
      val fixedArgCount = expectedArgs.length - 1
      if (index < fixedArgCount) {
        calls.isAssignableWithBoxing(expectedArgs(index), actualType)
      } else {
        if (!expectedArgs.last.isArrayType) return false
        val varargType = expectedArgs.last.asInstanceOf[ArrayType]
        val componentType = varargType.base
        if (index == fixedArgCount) {
          (actualType.isArrayType && TypeRules.isSuperType(varargType, actualType)) ||
            calls.isAssignableWithBoxing(componentType, actualType)
        } else {
          calls.isAssignableWithBoxing(componentType, actualType)
        }
      }
    }

  /**
   * Java's phase-1 preference for incomparable int/reference overloads, by the actual
   * argument types: a primitive argument favours the formal that is that same primitive,
   * a boxed one the reference formal it reaches without unboxing (`valueOf(Object)` over
   * `valueOf(int)` for an Integer). The instance-call path applies the same rule in
   * MethodResolutionSupport. 0 when there are no argument types or the positions disagree.
   */
  /** A candidate's declared parameter types with each type variable replaced by its bound. */
  private def declaredErasure(a: ApplicableMethod): Array[Type] = {
    def erase(t: Type): Type = t match {
      case tv: TypeVariableType => tv.upperBound
      case at: ArrayType => at.component match {
        case tv: TypeVariableType => at.table.loadArray(tv.upperBound, at.dimension)
        case _ => at
      }
      case other => other
    }
    a.method.arguments.map(erase)
  }

  private def boxingTiebreak(a1: Array[Type], a2: Array[Type], argTypes: Array[Type]): Int = {
    if (argTypes == null || a1.length != argTypes.length || a2.length != argTypes.length) return 0
    var oneBetter = false
    var twoBetter = false
    argTypes.indices.foreach { i =>
      val actual = argTypes(i)
      val (f1, f2) = (a1(i), a2(i))
      if (actual != null && actual.isBasicType) {
        if ((f1 eq actual) && !(f2 eq actual) && !f2.isBasicType) oneBetter = true
        else if ((f2 eq actual) && !(f1 eq actual) && !f1.isBasicType) twoBetter = true
      } else if (actual != null && !actual.isNullType && !actual.isBottomType) {
        if (!f1.isBasicType && f2.isBasicType) oneBetter = true
        else if (!f2.isBasicType && f1.isBasicType) twoBetter = true
      }
    }
    if (oneBetter && !twoBetter) -1 else if (twoBetter && !oneBetter) 1 else 0
  }

  private def isMoreSpecific(
    candidate: Array[Type],
    baseline: Array[Type],
    relevantIndices: Seq[Int]
  ): Boolean =
    if (relevantIndices.nonEmpty) {
      relevantIndices.forall { index =>
        index < candidate.length &&
        index < baseline.length &&
        TypeRules.isSuperTypeForSpecificity(baseline(index), candidate(index))
      }
    } else {
      TypeRules.isAllSuperType(baseline, candidate)
    }
}
