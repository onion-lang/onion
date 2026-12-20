package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.generics.Erasure
import onion.compiler.toolbox.Boxing

/**
 * The checks a class gets once its members are known (overriding, erasure collisions,
 * unimplemented methods), as the compiler calls the versions written in Onion
 * (`src/main/onion-late/onion/compiler/typing/OnionDuplicationChecks.on`).
 * [[DuplicationChecks]] delegates here and keeps its Scala bodies as the stand-in; each
 * method is documented there.
 */
trait DuplicationCheckers {
  def interfaceFinalObjectOverrides(host: DuplicationHost, clazz: ClassDefinition, fallback: Location): Unit
  def recordFinalObjectOverrides(host: DuplicationHost, clazz: ClassDefinition, componentNames: Set[String], fallback: Location): Unit
  def overrideContracts(host: DuplicationHost, clazz: ClassDefinition, fallback: Location, skipObject: Boolean, memberLocations: Map[String, Location]): Unit
  def overrideTargets(host: DuplicationHost, clazz: ClassDefinition, fallback: Location): Unit
  /** The type of the earlier clause that already catches `argType`; null when none does. */
  def shadowingCatch(bodies: Array[AST.BlockExpression], catchTypes: Array[Type], validTypes: Array[Boolean], index: Int, argType: Type, catchBody: AST.BlockExpression): Type
  def erasureSignatureCollisions(host: DuplicationHost, clazz: ClassDefinition, fallback: Location): Unit
  def conflictingInterfaceDefaults(host: DuplicationHost, clazz: ClassDefinition, fallback: Location): Unit
  def abstractMethodImplementation(host: DuplicationHost, clazz: ClassDefinition, fallback: Location): Unit
}

object DuplicationCheckers {
  private val chosen: DuplicationCheckers =
    if (System.getProperty("onion.duplicationchecks", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.typing.OnionDuplicationChecks").getConstructor().newInstance().asInstanceOf[DuplicationCheckers]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.duplicationchecks=scala` and inside [[StandIns.run]]. */
  def inOnion: DuplicationCheckers = if (chosen == null || StandIns.forced) null else chosen
}

/** What the checks written in Onion ask of the typing in progress: its tables, its memos, its reports. */
final class DuplicationHost(typing: Typing) {
  def table: ClassTable = typing.table_
  def rootClass: ClassType = typing.table_.rootClass
  /** A class's views of itself and its supertypes, in the order the compiler reads them. */
  def views(clazz: ClassType): Array[AppliedClassType] =
    typing.table_.appliedViewsOf(clazz)(AppliedTypeViews.collectAppliedViewsFrom(clazz)).valuesIterator.toArray
  /** The views above `clazz`, in the order the stand-in's `views - clazz` walks them: removing
   *  a key from a hash map can move the others, so filtering `views` is not the same order. */
  def supertypeViews(clazz: ClassType): Array[AppliedClassType] =
    (typing.table_.appliedViewsOf(clazz)(AppliedTypeViews.collectAppliedViewsFrom(clazz)) - clazz).valuesIterator.toArray
  def methodsOf(tp: ClassType): Array[Method] = tp.methods.toArray
  /** A primitive's box; any other type itself. */
  def boxed(tp: Type): Type = typing.boxedTypeArgument(tp)
  /** The primitive a box class stands for; null for any other class. */
  def unboxed(tp: ClassType): BasicType = Boxing.unboxedType(typing.table_, tp).orNull
  def erasedParamsOf(method: Method): String =
    typing.table_.erasedParamsOf(method)(DuplicationHost.paramDescriptor(method.arguments))
  /** Where a method was written; `fallback` for one with no source of its own. */
  def locationOf(method: Method, fallback: Location): Location =
    typing.lookupAST(method.asInstanceOf[Node]).map(_.location).getOrElse(fallback)
  /** As above, with a record component's location for its synthesized accessor. */
  def locationOf(method: Method, memberLocations: Map[String, Location], fallback: Location): Location =
    typing.lookupAST(method.asInstanceOf[Node]).map(_.location).orElse(memberLocations.get(method.name)).getOrElse(fallback)
  def report(error: SemanticError, location: Location, items: Array[AnyRef]): Unit = typing.report(error, location, items*)
  def reportingEnabled: Boolean = typing.reportingEnabled
  /** A script that lost its container name to a user class (already E0008). */
  def isScriptOverClass(name: String): Boolean = typing.scriptOverClassNames.contains(name)
  def warnUnmarkedOverload(location: Location, message: String): Unit = {
    typing.warningReporter_.setSourceFile(typing.unit_.sourceFile)
    typing.warningReporter_.report(WarningCategory.UnmarkedNullableOverload, location, message)
  }
  def dropAmbiguityExplainedBy(abstractOwner: ClassType, implOwner: ClassType, name: String, implArgs: Array[Type]): Unit =
    typing.reporter_.dropAmbiguityExplainedBy(abstractOwner, implOwner, name, implArgs)

  def FINAL_METHOD_OVERRIDE: SemanticError = SemanticError.FINAL_METHOD_OVERRIDE
  def OVERRIDE_RETURN_TYPE_MISMATCH: SemanticError = SemanticError.OVERRIDE_RETURN_TYPE_MISMATCH
  def INCOMPATIBLE_TYPE: SemanticError = SemanticError.INCOMPATIBLE_TYPE
  def OVERRIDE_TARGET_NOT_FOUND: SemanticError = SemanticError.OVERRIDE_TARGET_NOT_FOUND
  def ERASURE_SIGNATURE_COLLISION: SemanticError = SemanticError.ERASURE_SIGNATURE_COLLISION
  def CONFLICTING_INTERFACE_DEFAULTS: SemanticError = SemanticError.CONFLICTING_INTERFACE_DEFAULTS
  def UNIMPLEMENTED_ABSTRACT_METHOD: SemanticError = SemanticError.UNIMPLEMENTED_ABSTRACT_METHOD
}

object DuplicationHost {
  /** A type's JVM descriptor after erasure. */
  def descriptor(tp: Type): String = Erasure.asmType(tp).getDescriptor
  def paramDescriptor(args: Array[Type]): String = args.map(Erasure.asmType).map(_.getDescriptor).mkString("(", "", ")")
  def methodDescriptor(returnType: Type, args: Array[Type]): String = Erasure.methodDescriptor(returnType, args)
  /** Erased, the type is a JVM primitive. */
  def isPrimitiveJvm(tp: Type): Boolean = {
    val sort = Erasure.asmType(tp).getSort
    sort != org.objectweb.asm.Type.OBJECT && sort != org.objectweb.asm.Type.ARRAY
  }
  def sourceForm(tp: Type): String = onion.compiler.toolbox.TypeFormatting.sourceForm(tp)
  def isDeclaredInSource(owner: ClassType): Boolean = owner.isInstanceOf[ClassDefinition]
  /** The names in the order a Scala mutable set that met them in this order gives them back. */
  def inSetOrder(names: Array[String]): Array[String] = {
    val set = scala.collection.mutable.HashSet[String]()
    names.foreach(set += _)
    set.toArray
  }
}
