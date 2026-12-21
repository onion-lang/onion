package onion.compiler.typing

import scala.jdk.CollectionConverters.*

import onion.compiler.TypedAST
import onion.compiler.TypedAST.{AppliedClassType, AsInstanceOf, ClassType, Method, NullableType, Nullability, Term, Type, TypeVariableType}

import scala.collection.immutable.Map

/** Well-known method names used in method resolution */
private[typing] object MethodNames {
  val LENGTH = "length"
  val SIZE = "size"
  val GET_PREFIX = "get"
  val IS_PREFIX = "is"
}

/** Type substitution helpers to reduce boilerplate in method typing */
private[typing] object TypeSubst {

  /**
   * Substitute type with only class-level type parameters from target type.
   * Unsubstituted variables stay as variables (rather than collapsing to
   * their bounds) so values read out of a generic body keep their static
   * type T and the nullable-deref check can see them.
   */
  def withClassOnly(typ: Type, targetType: Type): Type =
    TypeSubstitution.substituteType(
      typ,
      TypeSubstitution.classSubstitution(targetType),
      Map.empty,
      defaultToBound = false
    )

  /** Substitute type with both class and method type parameters */
  def apply(typ: Type, classSubst: Map[String, Type], methodSubst: Map[String, Type]): Type =
    TypeSubstitution.substituteType(typ, classSubst, methodSubst, defaultToBound = true)

  /**
   * Result-type substitution for calls: like apply, but unsubstituted class
   * type variables survive instead of collapsing to their bounds (see
   * withClassOnly). Method type variables are always bound by inference, so
   * this only affects T from the enclosing/receiver class.
   */
  def result(typ: Type, classSubst: Map[String, Type], methodSubst: Map[String, Type]): Type =
    TypeSubstitution.substituteType(typ, classSubst, methodSubst, defaultToBound = false)

  /** Substitute all argument types of a method */
  def args(method: Method, classSubst: Map[String, Type], methodSubst: Map[String, Type]): Array[Type] = {
    val inOnion = TypeViews.inOnion
    inOnion.args(method, classSubst, methodSubst)
  }

  /**
   * Like [[args]], for checking the arguments of a call already chosen: a
   * parameter declared as a bare (nullable) type variable that nothing binds
   * here -- `m(x: T)` called inside its own generic class -- collapses to the
   * nullable form of its bound (`Object?`), not `Object`, because a bare `[T]`
   * admits null (#2500). Overload selection keeps using [[args]].
   */
  def paramArgs(method: Method, classSubst: Map[String, Type], methodSubst: Map[String, Type]): Array[Type] = {
    val inOnion = TypeViews.inOnion
    inOnion.paramArgs(method, classSubst, methodSubst)
  }

  /** Wrap term in AsInstanceOf if types differ, otherwise return as-is */
  def withCast(term: Term, targetType: Type): Term =
    if (targetType eq term.`type`) term else new AsInstanceOf(term, targetType)

  /** Option-returning version of withCast */
  def withCastOpt(term: Term, targetType: Type): Option[Term] =
    Some(withCast(term, targetType))

  /**
   * Recovers type arguments for a raw (unapplied) class from a scrutinee it
   * was matched out of: matching `Some` out of an `Opt[String]` scrutinee
   * specializes to `Some[String]` by unifying `Some`'s applied view of `Opt`
   * against the scrutinee's actual type arguments (#311). Anything not
   * solved that way -- no generics involved, an unparameterized scrutinee, a
   * variable left free -- keeps the raw type, so this only ever adds
   * precision.
   */
  def specializeFromScrutinee(matched: Type, scrutinee: Type, typing: onion.compiler.Typing): Type =
    specializeFromScrutinee(matched, selfApplied(scrutinee, typing))

  /**
   * `this` is typed by its raw class, so `select this` inside a generic class
   * (`enum Lookup[T]`'s methods) had no type arguments to recover: `f` in
   * `case f is Found` bound a raw `Found`, whose `value()` is `Found`'s own
   * `T`, not the enum's (#2308). Read the enclosing class, unapplied, as
   * applied to its own type parameters.
   */
  private def selfApplied(scrutinee: Type, typing: onion.compiler.Typing): Type = scrutinee match {
    case ct: ClassType
      if !ct.isInstanceOf[AppliedClassType] && ct.typeParameters.nonEmpty && (ct eq typing.currentDefinition) =>
      val vars = ct.typeParameters.toList.map(p => Option(typing.typeParams_.get(p.name)).map(_.variableType))
      if (vars.forall(_.isDefined)) AppliedClassType(ct, vars.map(_.get: Type).asJava) else scrutinee
    case _ => scrutinee
  }

  def specializeFromScrutinee(matched: Type, scrutinee: Type): Type = {
    val inOnion = TypeViews.inOnion
    inOnion.specializeFromScrutinee(matched, scrutinee)
  }

}
