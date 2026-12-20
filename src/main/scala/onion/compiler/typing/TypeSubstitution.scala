/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.typing

import onion.compiler.TypedAST
import onion.compiler.TypedAST.{ArrayType, Type}


/**
 * Type Substitution Utilities for Generic Type Handling
 *
 * This object provides utilities for substituting type variables with
 * concrete types in the context of generic classes and methods.
 *
 * == Type Substitution Overview ==
 *
 * When a generic type is applied with type arguments, type variables in the
 * generic definition need to be replaced with the actual type arguments.
 *
 * Example:
 * {{{
 * // Generic class definition
 * class List[T] {
 *   def add(elem: T): Unit = ...
 * }
 *
 * // Usage with type argument
 * val strings: List[String] = new List[String]()
 * strings.add("hello")  // T is substituted with String
 * }}}
 *
 * == Two Levels of Substitution ==
 *
 * '''Class-level substitution''': Type parameters from the enclosing class.
 * Built from `AppliedClassType` nodes (e.g., `List[String]`).
 *
 * '''Method-level substitution''': Type parameters from a generic method.
 * Built from method type argument inference or explicit specification.
 *
 * Method substitution takes precedence over class substitution when the
 * same type variable name is used in both scopes.
 *
 * @see [[onion.compiler.TypedAST.TypeVariableType]] for type variable representation
 * @see [[onion.compiler.TypedAST.AppliedClassType]] for applied generic types
 */
private[compiler] object TypeSubstitution {

  /**
   * Builds a type substitution map from an applied class type.
   *
   * Given `List[String]`, this returns `Map("T" -> String)`.
   *
   * @param tp The type to extract substitution from
   * @return A map from type parameter names to their actual type arguments
   */
  def classSubstitution(tp: Type): scala.collection.immutable.Map[String, Type] = {
    val inOnion = TypeSubstitutions.inOnion
    if (inOnion != null) inOnion.classSubstitution(tp) else standInClassSubstitution(tp)
  }

  private def standInClassSubstitution(tp: Type): scala.collection.immutable.Map[String, Type] = receiverView(tp) match {
    case applied: TypedAST.AppliedClassType =>
      val rawParams = applied.raw.typeParameters
      val args = applied.typeArguments.map {
        case tv: TypedAST.TypeVariableType => tv.resolvedView
        case other => other
      }(using onion.compiler.TypedAST.typeTag)
      rawParams.map(_.name)(using onion.compiler.TypedAST.stringTag).zip(args).toMap
    case _ =>
      scala.collection.immutable.Map.empty
  }

  /**
   * The type a member is looked up on. A receiver typed by a type variable
   * (`b: B` with `B extends Box[T]`) is read through its bound, so `b.get()`
   * is the holder's `T`; without this, Box's own `T` came back unsubstituted
   * and failed the strict type-variable check ("type T is expected, but type
   * T is used", #2308).
   */
  @scala.annotation.tailrec
  private def receiverView(tp: Type, seen: Set[TypedAST.TypeVariableType] = Set.empty): Type = tp match {
    case tv: TypedAST.TypeVariableType if tv.upperBound != null && !seen(tv.widen) =>
      receiverView(tv.upperBound, seen + tv.widen)
    case _ => tp
  }

  /** `this`, or `this`/`self` (and a bare member) reached from inside a closure. */
  def isSelfReceiver(term: TypedAST.Term): Boolean = term match {
    case _: TypedAST.This | _: TypedAST.OuterThis => true
    case _ => false
  }

  /**
   * Substitution for a member declared on `declaring`, as seen from
   * `receiver`: walks the inheritance chain composing extends-clause type
   * arguments, so StringBox (: Box[String]) sees Box.get(): T as String.
   * Falls back to the receiver's own substitution when the chain doesn't
   * reach `declaring` (e.g. erased external classes).
   * With `selfReceiver` (the receiver is `this`), the receiver's own
   * unsubstituted variable stays a variable, as it does for a member declared
   * on the receiver itself: inside `Mid[U] extends Box[U]`, an inherited
   * `get(): T` called on `this` is a `U`, not `Object` (#2308). Any other raw
   * receiver (`case m is Mid`, `(o as Mid)`) has no `U` in scope, so its
   * variables collapse to their bounds.
   */
  def hierarchySubstitution(receiver: Type, declaring: TypedAST.ClassType, selfReceiver: Boolean = false): scala.collection.immutable.Map[String, Type] = {
    val inOnion = TypeSubstitutions.inOnion
    if (inOnion != null) inOnion.hierarchySubstitution(receiver, declaring, selfReceiver)
    else standInHierarchySubstitution(receiver, declaring, selfReceiver)
  }

  private def standInHierarchySubstitution(receiver: Type, declaring: TypedAST.ClassType, selfReceiver: Boolean): scala.collection.immutable.Map[String, Type] = {
    def rawOf(ct: TypedAST.ClassType): TypedAST.ClassType = ct match {
      case a: TypedAST.AppliedClassType => a.raw
      case c => c
    }
    val targetName = rawOf(declaring).name
    // `this` in a generic class's body is the class applied to its own variables:
    // read raw, a self-call's `Comparable[T]` collapsed to `Comparable[Comparable]`,
    // which no `T` argument fits (#2547).
    val self = receiver match {
      case d: TypedAST.ClassDefinition if selfReceiver => d.selfType
      case other => other
    }
    val direct = classSubstitution(self)
    val receiverClass = receiverView(self) match {
      case ct: TypedAST.ClassType => rawOf(ct)
      case _ => return direct
    }
    if (receiverClass.name == targetName) return direct

    def walk(current: TypedAST.ClassType, subst: scala.collection.immutable.Map[String, Type], seen: Set[String]): Option[scala.collection.immutable.Map[String, Type]] = {
      if (current == null || seen(current.name)) return None
      if (current.name == targetName) return Some(subst)
      val parents = Option(current.superClass).toSeq ++ Option(current.interfaces).map(_.toSeq).getOrElse(Seq.empty)
      parents.iterator.flatMap { parent =>
        val parentSubst = parent match {
          case ap: TypedAST.AppliedClassType =>
            ap.raw.typeParameters.map(_.name)(using onion.compiler.TypedAST.stringTag)
              .zip(ap.typeArguments.map(arg => substituteType(arg, subst, scala.collection.immutable.Map.empty, defaultToBound = !selfReceiver))(using onion.compiler.TypedAST.typeTag))
              .toMap
          case _ => scala.collection.immutable.Map.empty[String, Type]
        }
        walk(rawOf(parent), parentSubst, seen + current.name)
      }.nextOption()
    }
    walk(receiverClass, direct, Set.empty).getOrElse(direct)
  }

  /**
   * The type an uninstantiated variable collapses to. An F-bounded variable
   * (`[T extends Comparable[T]]`) collapses to its erased bound: the literal
   * bound `Comparable[T]` mentions the very variable being dropped, so no
   * actual argument (`Comparable[Thing]`) could satisfy it.
   */
  private def collapsedBound(tv: TypedAST.TypeVariableType): Type =
    tv.upperBound match {
      case applied: TypedAST.AppliedClassType
        if applied.typeArguments.exists {
          case a: TypedAST.TypeVariableType => a.name == tv.name
          case _ => false
        } => applied.raw
      case bound => bound
    }

  /**
   * Applies type substitution to a type, replacing type variables with their mapped types.
   *
   * This method recursively traverses the type structure, substituting type variables
   * where substitutions are available. It handles:
   *   - Type variable substitution
   *   - Applied class types (recursive substitution in type arguments)
   *   - Array types (substitution in component type)
   *   - Wildcard types (substitution in bounds)
   *
   * @param tp The type to perform substitution on
   * @param classSubst Substitution map from enclosing class type parameters
   * @param methodSubst Substitution map from method type parameters (takes precedence)
   * @param defaultToBound If true, unsubstituted type variables are replaced with their upper bounds;
   *                       if false, type variables remain as-is
   * @return The type with all applicable substitutions applied
   */
  def substituteType(
    tp: Type,
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type],
    defaultToBound: Boolean
  ): Type = {
    val inOnion = TypeSubstitutions.inOnion
    if (inOnion != null) inOnion.substituteType(tp, classSubst, methodSubst, defaultToBound)
    else standInSubstituteType(tp, classSubst, methodSubst, defaultToBound)
  }

  private def standInSubstituteType(
    tp: Type,
    classSubst: scala.collection.immutable.Map[String, Type],
    methodSubst: scala.collection.immutable.Map[String, Type],
    defaultToBound: Boolean
  ): Type = {
    def lookup(name: String): Option[Type] = methodSubst.get(name).orElse(classSubst.get(name))
    tp match {
      case tv: TypedAST.TypeVariableType =>
        lookup(tv.name).getOrElse(if (defaultToBound) collapsedBound(tv) else tv)
      case applied: TypedAST.AppliedClassType =>
        val newArgs = applied.typeArguments.map(arg => substituteType(arg, classSubst, methodSubst, defaultToBound))(using onion.compiler.TypedAST.typeTag)
        if (newArgs.sameElements(applied.typeArguments)) applied
        else TypedAST.AppliedClassType(applied.raw, newArgs.toList)
      case at: ArrayType =>
        val newComponent = substituteType(at.component, classSubst, methodSubst, defaultToBound)
        if (newComponent eq at.component) at
        else at.table.loadArray(newComponent, at.dimension)
      case w: TypedAST.WildcardType =>
        val newUpper = substituteType(w.upperBound, classSubst, methodSubst, defaultToBound)
        val newLower = w.lowerBound.map(lb => substituteType(lb, classSubst, methodSubst, defaultToBound))
        if ((newUpper eq w.upperBound) && newLower == w.lowerBound) w
        else new TypedAST.WildcardType(newUpper, newLower)
      case n: TypedAST.NullableType =>
        val newInner = substituteType(n.innerType, classSubst, methodSubst, defaultToBound)
        if (newInner eq n.innerType) n
        else TypedAST.NullableType.of(newInner)
      case other =>
        other
    }
  }
}
