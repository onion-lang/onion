package onion.compiler.typing

import onion.compiler.{AST, ClassTable, LocalContext, StandIns}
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

/**
 * The substitution of type variables by types, as the compiler calls the version written
 * in Onion (`src/main/onion-late/onion/compiler/typing/OnionTypeSubstitution.on`).
 * [[TypeSubstitution]] delegates here and keeps its Scala bodies as the stand-in; each
 * method is documented there.
 */
trait TypeSubstitutions {
  def classSubstitution(tp: Type): TypingGlue.Subst
  def hierarchySubstitution(receiver: Type, declaring: ClassType, selfReceiver: Boolean): TypingGlue.Subst
  def substituteType(tp: Type, classSubst: TypingGlue.Subst, methodSubst: TypingGlue.Subst, defaultToBound: Boolean): Type
}

object TypeSubstitutions {
  private val chosen: TypeSubstitutions =
    if (System.getProperty("onion.typesubstitution", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypeSubstitution").getConstructor().newInstance().asInstanceOf[TypeSubstitutions]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.typesubstitution=scala` and inside [[StandIns.run]]. */
  def inOnion: TypeSubstitutions = if (chosen == null || StandIns.forced) null else chosen
}

/** Where a join of two types reports that they have none. */
trait JoinReport {
  def incompatible(left: Type, right: Type): Unit
}

/**
 * Questions about one type or the join of two, as the compiler calls the versions written
 * in Onion (`src/main/onion-late/onion/compiler/typing/OnionTypeJoins.on`).
 * [[TypeCheckingHelpers]] delegates here and keeps its Scala bodies as the stand-in; each
 * method is documented there.
 */
trait TypeJoins {
  def wildcardsAtBounds(formal: Type): Type
  def containsTypeVariable(tp: Type): Boolean
  def fitsTypeVariable(tv: TypeVariableType, actual: Type): Boolean
  def joinsStrictly(table: ClassTable, upper: Type, other: Type): Boolean
  def boundOf(tp: Type): Type
  /** The least upper bound of two types; null, after a report, when they have none. */
  def leastUpperBound(table: ClassTable, left: Type, right: Type, rootClass: ClassType, report: JoinReport): Type
  def sameTypes(left: Array[Type], right: Array[Type]): Boolean
  def sameOrBoxed(table: ClassTable, a: Type, b: Type): Boolean
  def effectiveType(tp: Type): Type
}

object TypeJoins {
  private val chosen: TypeJoins =
    if (System.getProperty("onion.typejoins", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypeJoins").getConstructor().newInstance().asInstanceOf[TypeJoins]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.typejoins=scala` and inside [[StandIns.run]]. */
  def inOnion: TypeJoins = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * How a class sees its supertypes, and what follows from it, as the compiler calls the
 * versions written in Onion (`src/main/onion-late/onion/compiler/typing/OnionTypeViews.on`).
 * [[AppliedTypeViews]], [[FunctionalInterfaces]] and [[TypeSubst]] delegate here and keep
 * their Scala bodies as the stand-in; each method is documented there.
 */
trait TypeViews {
  /** The views of a class, in the order they are met; a later one of the same class replaces an earlier one. */
  def appliedViews(target: ClassType): Array[AppliedClassType]
  def isPublicObjectMethod(m: Method): Boolean
  def functionalView(target: ClassType): ClassType
  def args(method: Method, classSubst: TypingGlue.Subst, methodSubst: TypingGlue.Subst): Array[Type]
  def paramArgs(method: Method, classSubst: TypingGlue.Subst, methodSubst: TypingGlue.Subst): Array[Type]
  def specializeFromScrutinee(matched: Type, scrutinee: Type): Type
}

object TypeViews {
  private val chosen: TypeViews =
    if (System.getProperty("onion.typeviews", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionTypeViews").getConstructor().newInstance().asInstanceOf[TypeViews]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.typeviews=scala` and inside [[StandIns.run]]. */
  def inOnion: TypeViews = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * Choosing among a call's overloads, as the compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionOverloads.on`). [[MethodResolution]]
 * delegates here and keeps its Scala bodies as the stand-in; each method is documented there.
 */
trait Overloads {
  def requiresSpecializedViews(target: ClassType): Boolean
  def collectCandidates(target: ObjectType, name: String): Array[Method]
  /** The methods among `all` that a call with these arguments means: none, the one, or the ones that tie. */
  def choose(all: Array[Method], params: Array[Term], views: TypingGlue.Views, table: ClassTable): Array[Method]
}

object Overloads {
  private val chosen: Overloads =
    if (System.getProperty("onion.overloads", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionOverloads").getConstructor().newInstance().asInstanceOf[Overloads]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.overloads=scala` and inside [[StandIns.run]]. */
  def inOnion: Overloads = if (chosen == null || StandIns.forced) null else chosen
}

/** What reading a condition asks of the class being typed; each answers null for "nothing". */
trait NarrowingQuestions {
  /** The type a written type means. */
  def typeOf(node: AST.TypeNode): Type
  /** The non-null type of a `val` field of that name checked against null. */
  def fieldNarrowed(name: String): Type
  /** The same for a field that narrows only while nothing assigns it. */
  def fieldFlowNarrowed(name: String): Type
}

/**
 * What a condition tells about the types of names, as the compiler calls the version
 * written in Onion (`src/main/onion-late/onion/compiler/typing/OnionNarrowings.on`).
 * [[TypeNarrowingAnalysis]] delegates here and keeps its Scala body as the stand-in.
 */
private[typing] trait Narrowings {
  def extract(condition: AST.Expression, context: LocalContext, ask: NarrowingQuestions): TypeNarrowingAnalysis.NarrowingInfo
}

private[typing] object Narrowings {
  private val chosen: Narrowings =
    if (System.getProperty("onion.narrowings", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionNarrowings").getConstructor().newInstance().asInstanceOf[Narrowings]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.narrowings=scala` and inside [[StandIns.run]]. */
  def inOnion: Narrowings = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * Whether a value fits a slot whose type mentions a type variable, as the compiler calls
 * the version written in Onion (`src/main/onion-late/onion/compiler/typing/OnionAssignability.on`).
 * [[AssignabilitySupport]]'s object delegates here and keeps its Scala bodies as the
 * stand-in; each method is documented there.
 */
trait Assignability {
  def structurallyAssignable(expected: Type, actual: Type, table: ClassTable, nested: Boolean): Boolean
  def fitsWithoutConversion(expected: Type, actual: Type, table: ClassTable): Boolean
  def typeVariableSlotFits(slot: Type, argument: Term, table: ClassTable): Boolean
  def lambdaResultIsFree(term: Term): Boolean
}

object Assignability {
  private val chosen: Assignability =
    if (System.getProperty("onion.assignability", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionAssignability").getConstructor().newInstance().asInstanceOf[Assignability]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.assignability=scala` and inside [[StandIns.run]]. */
  def inOnion: Assignability = if (chosen == null || StandIns.forced) null else chosen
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
  /** The nullability of a type variable: "Nullable", "NonNull" or "Platform". */
  def nullabilityOf(tv: TypeVariableType): String = tv.nullability.toString
  /** A report that says nothing: for a join that may fail silently. */
  val silent: JoinReport = (_, _) => ()
  def boxedType(table: ClassTable, primitive: BasicType): ClassType = Boxing.boxedType(table, primitive)
  /** A class's views, one per class, in the order the compiler reads them; not cached. */
  def viewsOf(target: ClassType): Array[AppliedClassType] =
    AppliedTypeViews.collectAppliedViewsFrom(target).valuesIterator.toArray
  def substitute(tp: Type, classSubst: Subst, methodSubst: Subst, defaultToBound: Boolean): Type =
    TypeSubstitution.substituteType(tp, classSubst, methodSubst, defaultToBound)
  /** A substitution has something for this name. */
  def binds(subst: Subst, name: String): Boolean = subst.contains(name)
  type Views = scala.collection.immutable.Map[ClassType, AppliedClassType]
  /** The view kept for this very class; null when there is none. */
  def viewIn(views: Views, raw: ClassType): AppliedClassType = views.getOrElse(raw, null)
  /** A class's view of `raw`, the first by class or name, from the table's memo; null when it has none. */
  def cachedViewOf(table: ClassTable, target: ClassType, raw: ClassType): AppliedClassType =
    table.appliedViewsOf(target)(AppliedTypeViews.collectAppliedViewsFrom(target))
      .collectFirst { case (viewRaw, view) if TypeRelations.sameClass(viewRaw, raw) => view }.orNull
  /** A class's view of `raw`: the one kept for that class, else the first of that name; null when it has none. */
  def viewByClassOrName(target: ClassType, raw: ClassType): AppliedClassType = {
    val views = AppliedTypeViews.collectAppliedViewsFrom(target)
    views.get(raw).orElse(views.find((k, _) => k.name == raw.name).map(_._2)).orNull
  }
  def assignableWithBoxing(target: Type, source: Type, table: ClassTable): Boolean =
    TypeRelations.isAssignableWithBoxing(target, source, table)
  def emptyCollectionLiteralAccepts(expected: Type, argument: Term): Boolean =
    TypeRules.emptyCollectionLiteralAccepts(expected, argument)
  def isAllSuperType(left: Array[Type], right: Array[Type]): Boolean = TypeRules.isAllSuperType(left, right)
  /** The argument is an int constant that fits the primitive type. */
  def constantFits(primitive: BasicType, argument: Term): Boolean =
    ConstantNarrowing.constantIntOf(argument).exists(v => ConstantNarrowing.fits(primitive, v))
  def typeVariableSlotFits(slot: Type, argument: Term, table: ClassTable): Boolean =
    AssignabilitySupport.typeVariableSlotFits(slot, argument, table)
  private[typing] def narrowing(positive: Subst, negative: Subst, mutablePositive: Subst, mutableNegative: Subst): TypeNarrowingAnalysis.NarrowingInfo =
    TypeNarrowingAnalysis.NarrowingInfo(positive, negative, mutablePositive, mutableNegative)
  /** Both substitutions; the second wins where both have a name. */
  def merged(first: Subst, second: Subst): Subst = first ++ second
  def superWildcardAccepts(actual: Type, lower: Type): Boolean = TypeRules.superWildcardAccepts(actual, lower)
  def fitsTypeVariable(tv: TypeVariableType, actual: Type): Boolean = TypeCheckingHelpers.fitsTypeVariable(tv, actual)
  def typeVariableFitsAppliedBound(expected: AppliedClassType, tv: TypeVariableType, table: ClassTable): Boolean =
    TypeRelations.typeVariableFitsAppliedBound(expected, tv, table)
  type Subst = scala.collection.immutable.Map[String, Type]
  val noSubst: Subst = scala.collection.immutable.Map.empty
  /** What a substitution has for a type variable's name; null when it has nothing. */
  def lookup(subst: Subst, name: String): Type = subst.getOrElse(name, null)
  /** The substitution of each name by the type at its position; a later name wins over the same one earlier. */
  def substOf(names: Array[String], types: Array[Type]): Subst = {
    var result: Subst = noSubst
    var i = 0
    val n = math.min(names.length, types.length)
    while (i < n) { result = result.updated(names(i), types(i)); i += 1 }
    result
  }
  def nullable(tp: Type): Type = NullableType.of(tp)
  /** A wildcard with this upper bound and, when not null, this lower bound. */
  def wildcard(upper: Type, lower: Type): WildcardType = new WildcardType(upper, Option(lower))

  /** A wildcard's lower bound (`? super T`); null when it has none. */
  def lowerBound(wildcard: WildcardType): Type = wildcard.lowerBound.orNull
}
