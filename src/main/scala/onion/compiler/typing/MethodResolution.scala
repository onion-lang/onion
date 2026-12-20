/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.typing

import onion.compiler.TypedAST.*
import onion.compiler.{ClassTable}

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

/**
 * Method Resolution with Overloading and Generics
 *
 * This object provides the core method resolution logic for the Onion compiler,
 * handling complex scenarios including:
 *   - Method overloading resolution
 *   - Generic method type parameter inference
 *   - Automatic boxing/unboxing
 *   - Vararg method handling
 *   - Default parameter support
 *
 * == Resolution Algorithm ==
 *
 * Method resolution follows these steps:
 *
 * '''1. Candidate Collection''': Gather all methods with the matching name
 * from the target type and its supertypes.
 *
 * '''2. Applicability Check''': Filter to methods that can accept the given
 * arguments considering:
 *   - Argument count (with default parameters and varargs)
 *   - Type compatibility (with boxing and generics)
 *
 * '''3. Most Specific Selection''': If multiple candidates remain, select
 * the most specific method using subtype relationships.
 *
 * == Type Substitution ==
 *
 * For generic types like `List[String]`, method resolution substitutes
 * type parameters with their actual type arguments before checking
 * argument compatibility.
 *
 * Example:
 * {{{
 * val list: List[String] = ...
 * list.add("hello")  // add(elem: T) becomes add(elem: String)
 * }}}
 *
 * == Boxing Considerations ==
 *
 * The resolution considers automatic boxing/unboxing:
 * {{{
 * def foo(x: Integer): Unit = ...
 * foo(42)  // int auto-boxed to Integer
 * }}}
 *
 * @see [[TypeSubstitution]] for type variable substitution
 * @see [[TypeRules]] for type compatibility rules
 * @see [[AppliedTypeViews]] for generic type handling
 */
private[compiler] object MethodResolution {

  /**
   * Finds applicable methods for a method call.
   *
   * This is the main entry point for method resolution. It handles:
   *   - Collection of candidate methods from the target and its supertypes
   *   - Type substitution for generic types
   *   - Applicability checking with boxing and varargs
   *   - Selection of the most specific method
   *
   * @param target The type on which the method is being called
   * @param name The method name
   * @param params The actual argument terms (with their types)
   * @param table The class table for type lookup and boxing
   * @return Array of applicable methods (0 if none found, 1 if unique, 2+ if ambiguous)
   */
  def findMethods(target: ObjectType, name: String, params: Array[Term], table: ClassTable): Array[Method] =
    findMethods(target, name, params, table, null)

  /** As above, but a candidate `visible` rejects is not considered, as Java only resolves among
    * the members a call may name (JLS 15.12.2.1). `null` keeps every candidate. */
  def findMethods(target: ObjectType, name: String, params: Array[Term], table: ClassTable, visible: Method => Boolean): Array[Method] =
    target match
      case ct: AppliedClassType =>
        val views = table.appliedViewsOf(ct)(AppliedTypeViews.collectAppliedViewsFrom(ct))
        findMethodsWithViews(ct, name, params, views, table, visible)
      case ct: ClassType if table.specializedViewsRequired(ct)(requiresSpecializedViews(ct)) =>
        val views = table.appliedViewsOf(ct)(AppliedTypeViews.collectAppliedViewsFrom(ct))
        findMethodsWithViews(ct, name, params, views, table, visible)
      case ct: ClassType =>
        findMethodsWithViews(ct, name, params, scala.collection.immutable.Map.empty, table, visible)
      case _ =>
        target.findMethod(name, params)

  private def requiresSpecializedViews(target: ClassType): Boolean =
    val inOnion = Overloads.inOnion
    if inOnion != null then inOnion.requiresSpecializedViews(target) else standInRequiresSpecializedViews(target)

  private def standInRequiresSpecializedViews(target: ClassType): Boolean =
    val visited = scala.collection.mutable.HashSet[String]()

    def loop(tp: ClassType): Boolean =
      if tp == null then false
      else tp match
        case _: AppliedClassType =>
          true
        case raw if !visited.add(raw.name) =>
          false
        case raw =>
          loop(raw.superClass) || anyInterface(raw, loop)

    def anyInterface(tp: ClassType, f: ClassType => Boolean): Boolean =
      val ifaces = tp.interfaces
      var i = 0
      while i < ifaces.length do
        if f(ifaces(i)) then return true
        i += 1
      false

    loop(target.superClass) || anyInterface(target, loop)

  /**
   * Every method named `name` visible on `target` (own, inherited, from interfaces), in
   * MethodComparator order. The set depends on (receiver, name) only, so it is collected once
   * per compilation; the per-call work is the applicability filter.
   */
  def candidatesOf(target: ObjectType, name: String, table: ClassTable): Array[Method] =
    table.methodCandidatesOf(target, name) {
      val inOnion = Overloads.inOnion
      if inOnion != null then inOnion.collectCandidates(target, name) else standInCollectCandidates(target, name)
    }

  private def standInCollectCandidates(target: ObjectType, name: String): Array[Method] = {
      val candidates = new JTreeSet[Method](new MethodComparator)
      def collectMethods(tp: ObjectType): Unit =
        if tp == null then return
        val own = tp.methods(name)
        var i = 0
        while i < own.length do
          candidates.add(own(i))
          i += 1
        collectMethods(tp.superClass)
        val ifaces = tp.interfaces
        var j = 0
        while j < ifaces.length do
          collectMethods(ifaces(j))
          j += 1
      collectMethods(target)
      candidates.toArray(new Array[Method](0))
    }

  private def findMethodsWithViews(
    target: ObjectType,
    name: String,
    params: Array[Term],
    views: scala.collection.immutable.Map[ClassType, AppliedClassType],
    table: ClassTable,
    visible: Method => Boolean = null
  ): Array[Method] =
    val all0 = candidatesOf(target, name, table)
    val all = if visible == null then all0 else all0.filter(visible)
    val inOnion = Overloads.inOnion
    if inOnion != null then return inOnion.choose(all, params, views, table)
    val support = new MethodResolutionSupport(views, params, table)
    // Java never narrows an int literal while resolving a call, so `println(75)` is println(int).
    // Narrowing (Onion's `takesByte(100)`) only rescues a call nothing else accepts.
    val applicableMethods =
      val strict = all.iterator.filter(m => support.applicable(m, narrowConstants = false)).toList
      val found0 = if strict.nonEmpty then strict else all.iterator.filter(support.applicable).toList
      // Java's phasing: a varargs overload competes only when no overload applies by fixed
      // arity, so `pb.command()` is the getter, not `command(String...)` (#2859). A varargs
      // method handed its array (or null) in the last slot is a fixed-arity call and stays.
      def fixedArity(m: Method): Boolean =
        !m.isVararg || (params.length == m.argumentCount && params.nonEmpty && {
          val last = params.last.`type`
          last != null && (last.isNullType || (last.isArrayType && m.arguments.nonEmpty && TypeRules.isSuperType(m.arguments.last, last)))
        })
      val found =
        if found0.exists(fixedArity) then found0.filter(fixedArity) else found0
      // A slot typed by a class type variable (`List[T]` inside `N[T]`) is matched above
      // through T's bound, so `List[Number]` passes it; the argument check after selection
      // does not. Prefer the overloads that check would accept (Java picks `f(Object)`,
      // #2555); when none does, keep them all so the error stays the one it was.
      if found.length < 2 then found
      else
        val fitting = found.filter(support.typeVariableSlotsFit)
        val tvFit = if fitting.nonEmpty then fitting else found
        // `null` never fills a primitive slot: prefer the overloads it can (#2876).
        if tvFit.length < 2 then tvFit
        else
          val nullOk = tvFit.filter(support.nullFitsNoPrimitive)
          if nullOk.nonEmpty then nullOk else tvFit
    if applicableMethods.isEmpty then return new Array[Method](0)
    if applicableMethods.length == 1 then return Array(applicableMethods.head)

    val selected = new java.util.ArrayList[Method]()
    selected.addAll(applicableMethods.asJava)
    java.util.Collections.sort(selected, support.specificityComparator)
    if selected.size < 2 then
      selected.toArray(new Array[Method](0))
    else
      val m1 = selected.get(0)
      val m2 = selected.get(1)
      if support.specificityComparator.compare(m1, m2) >= 0 then
        selected.toArray(new Array[Method](0))
      else
        Array[Method](m1)
}
