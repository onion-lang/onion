package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import java.util.{TreeSet => JTreeSet}


import scala.jdk.CollectionConverters.*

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
 * OnionOverloadSpecificity.on` implements it. `mostSpecific` answers with no candidate (no match), one (chosen) or two
 * (ambiguous).
 */
trait OverloadSpecificity {
  def mostSpecific(applicable: Array[ApplicableMethod], relevant: Array[Int], argTypes: Array[Type]): Array[ApplicableMethod]
  def preferDirectLambdaSlots(applicable: Array[ApplicableMethod], closureIndices: Array[Int], closureArities: Array[Int]): Array[ApplicableMethod]
  def isStaticApplicable(method: Method, expectedArgs: Array[Type], params: Array[Term], table: ClassTable): Boolean
}

object OverloadSpecificity {
  private val chosen: OverloadSpecificity =
    Class.forName("onion.compiler.typing.OnionOverloadSpecificity").getConstructor().newInstance().asInstanceOf[OverloadSpecificity]
  def inOnion: OverloadSpecificity = chosen
}

private[compiler] final class CallOverloadSupport(
  typing: Typing,
  calls: CallTypingContext
) {
  /**
   * Picks the overload a call with named arguments means. Parameter names come first: an
   * overload must have every name used and a value for each parameter without a default.
   * When more than one overload is left, the arguments' types decide, as for a positional
   * call (#2756): `f(name = "s")` beside `f(name: Long)` and `f(name: String)` is the
   * `String` one. Each argument is then typed once, here, and kept in `pretyped` for
   * [[CallTypingContext.processNamedArguments]] to reuse. None when an argument fails to
   * type (its error is already reported).
   */
  def selectNamedArgumentMethod(
    candidates: JTreeSet[Method],
    args: List[AST.Expression],
    context: LocalContext,
    classSubstFor: Method => scala.collection.immutable.Map[String, Type],
    pretyped: java.util.IdentityHashMap[AST.Expression, Term]
  ): Option[CandidateSelection[Method]] = {
    val pick = calls.overloadRules.named(candidates, args.asJava, context, method => classSubstFor(method), pretyped)
    Option(pick).map { result =>
      result.kind match {
        case 0 => CandidateSelection.NoMatch
        case 1 => CandidateSelection.Selected(result.first.asInstanceOf[Method])
        case _ => CandidateSelection.Ambiguous(result.first.asInstanceOf[Method], result.second.asInstanceOf[Method])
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
    calls.overloadRules.collect(typeRef, candidates.toList.asJava, node, params, expected, false,
      mappedTypeArgs.orNull, reportExplicitTypeArgErrors).asScala.toList

  def collectPartialInstanceApplicables(
    receiverType: Type,
    candidates: Iterable[Method],
    node: AST.Node,
    params: Array[Term],
    expected: Type
  ): List[ApplicableMethod] = {
    calls.overloadRules.collect(receiverType, candidates.toList.asJava, node, params, expected, true,
      null, false).asScala.toList
  }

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
    case onion =>
      val (indices, arities) = closureArities.toArray.unzip
      onion.preferDirectLambdaSlots(applicable.toArray, indices, arities).toList
  }

  def selectMostSpecificApplicable(
    applicable0: List[ApplicableMethod],
    relevantIndices: Seq[Int] = Nil,
    argTypes: Array[Type] = null
  ): CandidateSelection[ApplicableMethod] = OverloadSpecificity.inOnion match {
    case onion =>
      val chosen = onion.mostSpecific(applicable0.toArray, relevantIndices.toArray, argTypes)
      chosen.length match {
        case 0 => CandidateSelection.NoMatch
        case 1 => CandidateSelection.Selected(chosen(0))
        case _ => CandidateSelection.Ambiguous(chosen(0), chosen(1))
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
    Option(calls.overloadRules.build(node, typeRef, method, params, classSubst, methodSubst, context))
}

/** Typed boundary for the remaining Scala call sites. */
trait Applicability {
  def named(candidates: java.util.Collection[Method], args: java.util.List[AST.Expression], context: LocalContext,
            classSubst: java.util.function.Function[Method, scala.collection.immutable.Map[String, Type]],
            pretyped: java.util.IdentityHashMap[AST.Expression, Term]): CallPick
  def collect(receiver: Type, candidates: java.util.Collection[Method], node: AST.Node, params: Array[Term],
              expected: Type, partial: Boolean, mapped: Array[Type], report: Boolean): java.util.List[ApplicableMethod]
  def build(node: AST.Node, owner: ClassType, method: Method, params: Array[Term],
            classSubst: scala.collection.immutable.Map[String, Type], methodSubst: scala.collection.immutable.Map[String, Type],
            context: LocalContext): Term
}
