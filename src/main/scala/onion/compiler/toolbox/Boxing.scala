/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.toolbox

import onion.compiler.TypedAST
import onion.compiler.ClassTable

/**
 * Boxing and unboxing of primitive values, written in Onion (`OnionBoxingRules.on`, see
 * [[BoxingRules]]).
 *
 * @author Kota Mizushima
 */
object Boxing {
  private val boxedNameToBasic: Map[String, TypedAST.BasicType] =
    ToolboxGlue.boxNames.lazyZip(ToolboxGlue.boxedPrimitives).toMap
  private val basicToBoxedName: Map[TypedAST.BasicType, String] = boxedNameToBasic.map(_.swap)

  /** The `java.lang` box class name of a primitive type (`Int` -> `java.lang.Integer`). */
  def boxedClassName(`type`: TypedAST.BasicType): Option[String] = basicToBoxedName.get(`type`)

  /** The primitive a `java.lang` box class stands for, by exact name (`java.lang.Integer` -> `Int`). */
  def primitiveOfBoxName(name: String): Option[TypedAST.BasicType] = boxedNameToBasic.get(name)

  def boxedType(table: ClassTable, `type`: TypedAST.BasicType): TypedAST.ClassType =
    BoxingRules.inOnion.boxedType(table, `type`)

  def boxing(table: ClassTable, node: TypedAST.Term): TypedAST.Term =
    BoxingRules.inOnion.boxing(table, node)

  /** The operand of a reference-type test (`x is T`, `case s is T:`, a nested
   *  `Wrap(n is T)`) or of a cast to a reference type: a primitive value is
   *  boxed first, since `instanceof`/`checkcast` need a reference (#2726).
   *  Every such site goes through here, so the rule has one home. */
  def asReference(table: ClassTable, node: TypedAST.Term): TypedAST.Term =
    if (node.isBasicType && !(node.`type` eq TypedAST.BasicType.VOID)) boxing(table, node) else node

  /** Box a primitive argument for a reference-typed parameter slot. An `Int`
   *  for a `Long?`/`Long`/`Double?` slot is widened to the slot's primitive
   *  first, so the box is a `Long`, not an `Integer` (#2697, #2701). Every
   *  argument site (`new`, `super(...)`, `this(...)`, `copy`, lambda-argument
   *  retyping) and `val l: Long? = 5` go through here, so the rule has one
   *  home. */
  def boxForSlot(table: ClassTable, term: TypedAST.Term, formal: TypedAST.Type): TypedAST.Term =
    BoxingRules.inOnion.boxForSlot(table, term, formal)

  /** Adapt one already-matched argument to its formal type: box a primitive
   *  for a reference formal (`boxForSlot`), and insert the numeric conversion
   *  when both sides are primitive but differ. Without the conversion an `Int`
   *  for a `Long`/`Double` formal left a 1-slot value where the descriptor
   *  declares a 2-slot one (VerifyError, or a corrupt stack map in ASM).
   *  `adaptArguments` and the lambda-argument constructor paths both use it,
   *  so `new R(5, (y) -> y + 1)` adapts `5` exactly as `new P(5)` does (#2701). */
  def adaptArgument(table: ClassTable, p: TypedAST.Term, f: TypedAST.Type): TypedAST.Term =
    BoxingRules.inOnion.adaptArgument(table, p, f)

  /** `adaptArgument` over a whole argument list. `new P(5)`, `extends P(5)`
   *  and `this(5)` all go through here (#2701). */
  def adaptArguments(table: ClassTable, parameters: Array[TypedAST.Term], formals: Array[TypedAST.Type]): Array[TypedAST.Term] =
    if (parameters == null || parameters.length != formals.length) parameters
    else {
      // An index loop: zip + map built two arrays (and a ClassTag each) per call.
      val out = new Array[TypedAST.Term](parameters.length)
      var i = 0
      while (i < parameters.length) {
        out(i) = adaptArgument(table, parameters(i), formals(i))
        i += 1
      }
      out
    }

  /**
   * Returns the primitive type that the given reference type can be unboxed to.
   * Returns None if the type cannot be unboxed.
   */
  def unboxedType(table: ClassTable, `type`: TypedAST.Type): Option[TypedAST.BasicType] =
    Option(BoxingRules.inOnion.unboxedType(table, `type`))

  def unboxing(table: ClassTable, node: TypedAST.Term, targetType: TypedAST.BasicType): TypedAST.Term =
    BoxingRules.inOnion.unboxing(table, node, targetType)

  /** Try to unbox a term to a numeric primitive, returning the original term if not possible */
  def tryUnboxToNumeric(table: ClassTable, term: TypedAST.Term, isNumeric: TypedAST.BasicType => Boolean): TypedAST.Term =
    if (term.isBasicType) term
    else unboxedType(table, term.`type`).filter(isNumeric) match {
      case Some(bt) => unboxing(table, term, bt)
      case None => term
    }

  /** Try to unbox a term to boolean, returning the original term if not possible */
  def tryUnboxToBoolean(table: ClassTable, term: TypedAST.Term): TypedAST.Term =
    if (term.isBasicType) term
    else unboxedType(table, term.`type`) match {
      case Some(TypedAST.BasicType.BOOLEAN) => unboxing(table, term, TypedAST.BasicType.BOOLEAN)
      case _ => term
    }

  /** Try to unbox a term to an integer primitive, returning the original term if not possible */
  def tryUnboxToInteger(table: ClassTable, term: TypedAST.Term): TypedAST.Term =
    if (term.isBasicType) term
    else unboxedType(table, term.`type`).filter(_.isInteger) match {
      case Some(bt) => unboxing(table, term, bt)
      case None => term
    }
}
