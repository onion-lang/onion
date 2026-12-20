package onion.compiler.typing

import onion.compiler.{ClassTable, StandIns}
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing

/**
 * The relations between two types that assignment, overload resolution and bound checks
 * ask for, as the compiler calls the ones written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionTypeRelations.on`, a late source loaded
 * by name). [[TypeRelations]] delegates here and keeps its Scala bodies as the stand-in for
 * a compiler built without it; each method is documented there.
 */
trait TypeRelationChecks {
  def boxSupertypeAccepts(table: ClassTable, expected: ClassType, boxed: ClassType): Boolean
  def ownViewRejects(table: ClassTable, expected: Type, actual: Type): Boolean
  def appliedViewMismatch(table: ClassTable, expected: AppliedClassType, actual: AppliedClassType): Boolean
  def typeVariableFitsAppliedBound(expected: AppliedClassType, tv: TypeVariableType, table: ClassTable): Boolean
  def boundVariablesFit(table: ClassTable, upper: Type, actual: Type): Boolean
  def isAssignableWithBoxing(expected: Type, actual: Type, table: ClassTable, topLevel: Boolean): Boolean
}

object TypeRelationChecks {
  private val chosen: TypeRelationChecks =
    if (System.getProperty("onion.typerelations", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypeRelations").getConstructor().newInstance().asInstanceOf[TypeRelationChecks]
      catch { case _: ClassNotFoundException => null }

  /** The relations written in Onion; null in the build step that compiles them, with `-Donion.typerelations=scala` and inside [[StandIns.run]]. */
  def inOnion: TypeRelationChecks = if (chosen == null || StandIns.forced) null else chosen
}

/** What the typing parts written in Onion reach in Scala: its collections, and the objects nested in `TypedAST`. */
object TypingGlue {
  /** A class's views of itself and of each supertype, with the type arguments it fixes. */
  def views(table: ClassTable, target: ClassType): Array[AppliedClassType] =
    table.appliedViewsOf(target)(AppliedTypeViews.collectAppliedViewsFrom(target)).valuesIterator.toArray
  /** A type variable's bound, with the variable itself where an F-bound names it. */
  def selfBound(tv: TypeVariableType): Type =
    TypeSubstitution.substituteType(tv.upperBound, Map(tv.name -> tv), Map.empty, defaultToBound = false)
  def applied(raw: ClassType, arguments: Array[Type]): AppliedClassType = AppliedClassType(raw, arguments.toList)
  def isSuperType(left: Type, right: Type): Boolean = TypeRules.isSuperType(left, right)
  def isAssignable(left: Type, right: Type): Boolean = TypeRules.isAssignable(left, right)
  def isSuperTypeByIdentity(left: Type, right: Type): Boolean = TypeRules.isSuperTypeByIdentity(left, right)
  def containsTypeVariable(tp: Type): Boolean = TypeCheckingHelpers.containsTypeVariable(tp)
  def boxedType(table: ClassTable, primitive: BasicType): ClassType = Boxing.boxedType(table, primitive)
  /** A wildcard's lower bound (`? super T`); null when it has none. */
  def lowerBound(wildcard: WildcardType): Type = wildcard.lowerBound.orNull
}
