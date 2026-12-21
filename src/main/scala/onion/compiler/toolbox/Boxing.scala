/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.  *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.compiler.toolbox

import java.util.{WeakHashMap => JWeakHashMap}
import onion.compiler.TypedAST
import onion.compiler.ClassTable

/**
 * Boxing and unboxing of primitive values. The compiler calls the version written in Onion
 * (`OnionBoxingRules.on`, see [[BoxingRules]]); the bodies here are its stand-in.
 *
 * @author Kota Mizushima
 */
object Boxing {
  private final val TABLE: Array[Array[AnyRef]] = Array(
    Array[AnyRef](TypedAST.BasicType.BOOLEAN, "java.lang.Boolean"),
    Array[AnyRef](TypedAST.BasicType.BYTE, "java.lang.Byte"),
    Array[AnyRef](TypedAST.BasicType.SHORT, "java.lang.Short"),
    Array[AnyRef](TypedAST.BasicType.CHAR, "java.lang.Character"),
    Array[AnyRef](TypedAST.BasicType.INT, "java.lang.Integer"),
    Array[AnyRef](TypedAST.BasicType.LONG, "java.lang.Long"),
    Array[AnyRef](TypedAST.BasicType.FLOAT, "java.lang.Float"),
    Array[AnyRef](TypedAST.BasicType.DOUBLE, "java.lang.Double")
  )

  private val basicToIndex: Map[TypedAST.BasicType, Int] =
    TABLE.zipWithIndex.map { (row, index) =>
      row(0).asInstanceOf[TypedAST.BasicType] -> index
    }.toMap

  private val boxedNameToBasic: Map[String, TypedAST.BasicType] =
    TABLE.map { row =>
      row(1).asInstanceOf[String] -> row(0).asInstanceOf[TypedAST.BasicType]
    }.toMap

  /** The `java.lang` box class name of a primitive type (`Int` -> `java.lang.Integer`). */
  def boxedClassName(`type`: TypedAST.BasicType): Option[String] =
    basicToIndex.get(`type`).map(index => TABLE(index)(1).asInstanceOf[String])

  /** The primitive a `java.lang` box class stands for, by exact name (`java.lang.Integer` -> `Int`). */
  def primitiveOfBoxName(name: String): Option[TypedAST.BasicType] = boxedNameToBasic.get(name)

  private val boxedTypeCache = new JWeakHashMap[ClassTable, Array[TypedAST.ClassType]]()
  private val valueOfMethodCache = new JWeakHashMap[ClassTable, Array[TypedAST.Method]]()
  private val unboxMethodCache = new JWeakHashMap[ClassTable, Array[TypedAST.Method]]()
  private val emptyTerms = Array.empty[TypedAST.Term]

  private def boxedTypeIndex(`type`: TypedAST.BasicType): Int =
    basicToIndex.getOrElse(`type`, throw new RuntimeException("unknown boxed type"))

  private def cachedBoxedType(table: ClassTable, `type`: TypedAST.BasicType): TypedAST.ClassType = {
    val index = boxedTypeIndex(`type`)
    var cache = boxedTypeCache.get(table)
    if (cache == null) {
      cache = new Array[TypedAST.ClassType](TABLE.length)
      boxedTypeCache.put(table, cache)
    }
    var boxed = cache(index)
    if (boxed == null) {
      val boxedName = TABLE(index)(1).asInstanceOf[String]
      boxed = table.loadRequired(boxedName)
      cache(index) = boxed
    }
    boxed
  }

  private def cachedMethod(
    cache: JWeakHashMap[ClassTable, Array[TypedAST.Method]],
    table: ClassTable
  ): Array[TypedAST.Method] = {
    var methods = cache.get(table)
    if (methods == null) {
      methods = new Array[TypedAST.Method](TABLE.length)
      cache.put(table, methods)
    }
    methods
  }

  private def cachedValueOfMethod(table: ClassTable, node: TypedAST.Term, `type`: TypedAST.BasicType): TypedAST.Method = {
    val index = boxedTypeIndex(`type`)
    val methods = cachedMethod(valueOfMethodCache, table)
    var method = methods(index)
    if (method == null) {
      val boxed = cachedBoxedType(table, `type`)
      val args = Array[TypedAST.Term](node)
      val candidates = boxed.findMethod("valueOf", args)
      if (candidates.length == 1) {
        method = candidates(0)
        methods(index) = method
      } else {
        throw new RuntimeException(s"couldn't find valueOf method for ${boxed.name}")
      }
    }
    method
  }

  private def cachedUnboxMethod(table: ClassTable, `type`: TypedAST.BasicType, methodName: String): TypedAST.Method = {
    val index = boxedTypeIndex(`type`)
    val methods = cachedMethod(unboxMethodCache, table)
    var method = methods(index)
    if (method == null) {
      val boxed = cachedBoxedType(table, `type`)
      val candidates = boxed.findMethod(methodName, emptyTerms)
      if (candidates.length == 1) {
        method = candidates(0)
        methods(index) = method
      } else {
        throw new RuntimeException(s"couldn't find ${methodName} method")
      }
    }
    method
  }

  def boxedType(table: ClassTable, `type`: TypedAST.BasicType): TypedAST.ClassType = {
    val inOnion = BoxingRules.inOnion
    if (inOnion != null) inOnion.boxedType(table, `type`) else standInBoxedType(table, `type`)
  }

  private def standInBoxedType(table: ClassTable, `type`: TypedAST.BasicType): TypedAST.ClassType = {
    cachedBoxedType(table, `type`)
  }

  def boxing(table: ClassTable, node: TypedAST.Term): TypedAST.Term = {
    val inOnion = BoxingRules.inOnion
    if (inOnion != null) inOnion.boxing(table, node) else standInBoxing(table, node)
  }

  private def standInBoxing(table: ClassTable, node: TypedAST.Term): TypedAST.Term = {
    val `type`: TypedAST.Type = node.`type`
    if ((!`type`.isBasicType) || (`type` eq TypedAST.BasicType.VOID)) {
      throw new IllegalArgumentException("node type must be boxable type")
    }
    val basicType = `type`.asInstanceOf[TypedAST.BasicType]
    val aBoxedType: TypedAST.ClassType = boxedType(table, basicType)
    // valueOf静的メソッドを探す
    val valueOfMethod = cachedValueOfMethod(table, node, basicType)
    val args = Array[TypedAST.Term](node)
    new TypedAST.CallStatic(aBoxedType, valueOfMethod, args)
  }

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
  def boxForSlot(table: ClassTable, term: TypedAST.Term, formal: TypedAST.Type): TypedAST.Term = {
    val inOnion = BoxingRules.inOnion
    if (inOnion != null) inOnion.boxForSlot(table, term, formal) else standInBoxForSlot(table, term, formal)
  }

  private def standInBoxForSlot(table: ClassTable, term: TypedAST.Term, formal: TypedAST.Type): TypedAST.Term = {
    val slotType = formal match {
      case n: TypedAST.NullableType => n.innerType
      case other => other
    }
    val slotPrimitive = slotType match {
      case bt: TypedAST.BasicType => Some(bt)
      case other => unboxedType(table, other)
    }
    val from = term.`type`
    val widened = slotPrimitive match {
      case Some(slot) if slot != TypedAST.BasicType.VOID && slot != TypedAST.BasicType.BOOLEAN && slot != from &&
          TypedAST.TypeRules.isAssignable(slot, from) =>
        new TypedAST.AsInstanceOf(term.location, term, slot)
      case _ => term
    }
    boxing(table, widened)
  }

  /** Adapt one already-matched argument to its formal type: box a primitive
   *  for a reference formal (`boxForSlot`), and insert the numeric conversion
   *  when both sides are primitive but differ. Without the conversion an `Int`
   *  for a `Long`/`Double` formal left a 1-slot value where the descriptor
   *  declares a 2-slot one (VerifyError, or a corrupt stack map in ASM).
   *  `adaptArguments` and the lambda-argument constructor paths both use it,
   *  so `new R(5, (y) -> y + 1)` adapts `5` exactly as `new P(5)` does (#2701). */
  def adaptArgument(table: ClassTable, p: TypedAST.Term, f: TypedAST.Type): TypedAST.Term = {
    val inOnion = BoxingRules.inOnion
    if (inOnion != null) inOnion.adaptArgument(table, p, f) else standInAdaptArgument(table, p, f)
  }

  private def standInAdaptArgument(table: ClassTable, p: TypedAST.Term, f: TypedAST.Type): TypedAST.Term =
    if (!f.isBasicType && p.isBasicType) boxForSlot(table, p, f)
    else f match {
      case bt: TypedAST.BasicType if p.isBasicType && bt != p.`type` => new TypedAST.AsInstanceOf(p.location, p, bt)
      case _ => p
    }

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
  def unboxedType(table: ClassTable, `type`: TypedAST.Type): Option[TypedAST.BasicType] = {
    val inOnion = BoxingRules.inOnion
    if (inOnion != null) Option(inOnion.unboxedType(table, `type`)) else standInUnboxedType(table, `type`)
  }

  private def standInUnboxedType(table: ClassTable, `type`: TypedAST.Type): Option[TypedAST.BasicType] = {
    if (!`type`.isObjectType) None
    else {
      `type` match {
        case ct: TypedAST.ClassType =>
          boxedNameToBasic.get(ct.name) match {
            case some @ Some(_) => return some
            case None =>
          }
        case _ =>
      }
      TABLE.find { row =>
        val boxedType = cachedBoxedType(table, row(0).asInstanceOf[TypedAST.BasicType])
        TypedAST.TypeRules.isAssignable(boxedType, `type`)
      }.map(row => row(0).asInstanceOf[TypedAST.BasicType])
    }
  }

  def unboxing(table: ClassTable, node: TypedAST.Term, targetType: TypedAST.BasicType): TypedAST.Term = {
    val inOnion = BoxingRules.inOnion
    if (inOnion != null) inOnion.unboxing(table, node, targetType) else standInUnboxing(table, node, targetType)
  }

  private def standInUnboxing(table: ClassTable, node: TypedAST.Term, targetType: TypedAST.BasicType): TypedAST.Term = {
    val sourceType = node.`type`
    if (!sourceType.isObjectType) {
      throw new IllegalArgumentException("node type must be object type")
    }

    val aBoxedType = boxedType(table, targetType)
    // A box widens as a primitive does (Integer -> long): `Number.longValue()` reads the same value.
    val widens = !TypedAST.TypeRules.isAssignable(aBoxedType, sourceType) &&
      unboxedType(table, sourceType).exists { from =>
        (from.isInteger || from.isReal) && (targetType.isInteger || targetType.isReal) && TypedAST.TypeRules.isAssignable(targetType, from)
      }
    if (!widens && !TypedAST.TypeRules.isAssignable(aBoxedType, sourceType)) {
      throw new IllegalArgumentException(s"cannot unbox ${sourceType} to ${targetType}")
    }

    // xxxValue()メソッドを呼び出す
    val methodName = targetType match {
      case TypedAST.BasicType.BOOLEAN => "booleanValue"
      case TypedAST.BasicType.BYTE => "byteValue"
      case TypedAST.BasicType.SHORT => "shortValue"
      case TypedAST.BasicType.CHAR => "charValue"
      case TypedAST.BasicType.INT => "intValue"
      case TypedAST.BasicType.LONG => "longValue"
      case TypedAST.BasicType.FLOAT => "floatValue"
      case TypedAST.BasicType.DOUBLE => "doubleValue"
      case _ => throw new IllegalArgumentException(s"cannot unbox to ${targetType}")
    }

    if (widens) {
      // Integer.longValue(), not Long.longValue(): the call's receiver is the narrower box.
      val from = unboxedType(table, sourceType).get
      val found = cachedBoxedType(table, from).findMethod(methodName, emptyTerms)
      if (found.length != 1) throw new RuntimeException(s"couldn't find ${methodName} method")
      new TypedAST.Call(node, found(0), emptyTerms)
    } else {
      val cached = cachedUnboxMethod(table, targetType, methodName)
      new TypedAST.Call(node, cached, emptyTerms)
    }
  }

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
