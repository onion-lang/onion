package onion.compiler.toolbox

import onion.compiler.{ClassTable, StandIns, TypedAST}

/**
 * How a type and a method are named to the user, as the compiler calls the version written
 * in Onion (`src/main/onion-late/onion/compiler/toolbox/OnionTypeForms.on`, a late source
 * loaded by name). [[TypeFormatting]] delegates here and keeps its Scala bodies as the
 * stand-in for a compiler built without it; each method is documented there.
 */
trait TypeForms {
  def sourceForm(tp: TypedAST.Type): String
  def componentWrittenForm(component: TypedAST.Type): String
  def methodReference(owner: TypedAST.ClassType, name: String, isStatic: Boolean): String
  def sourceMethodName(name: String): String
}

object TypeForms {
  private val chosen: TypeForms = ToolboxGlue.load("onion.typeforms", "onion.compiler.toolbox.OnionTypeForms")

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.typeforms=scala` and inside [[StandIns.run]]. */
  def inOnion: TypeForms = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * Boxing and unboxing of primitive values, as the compiler calls the version written in
 * Onion (`src/main/onion-late/onion/compiler/toolbox/OnionBoxingRules.on`). [[Boxing]]
 * delegates here and keeps its Scala bodies as the stand-in; each method is documented there.
 */
trait BoxingRules {
  def boxedType(table: ClassTable, primitive: TypedAST.BasicType): TypedAST.ClassType
  def boxing(table: ClassTable, node: TypedAST.Term): TypedAST.Term
  def boxForSlot(table: ClassTable, term: TypedAST.Term, formal: TypedAST.Type): TypedAST.Term
  def adaptArgument(table: ClassTable, p: TypedAST.Term, f: TypedAST.Type): TypedAST.Term
  /** The primitive a reference type unboxes to; null when it unboxes to none. */
  def unboxedType(table: ClassTable, tp: TypedAST.Type): TypedAST.BasicType
  def unboxing(table: ClassTable, node: TypedAST.Term, targetType: TypedAST.BasicType): TypedAST.Term
}

object BoxingRules {
  private val chosen: BoxingRules = ToolboxGlue.load("onion.boxing", "onion.compiler.toolbox.OnionBoxingRules")

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.boxing=scala` and inside [[StandIns.run]]. */
  def inOnion: BoxingRules = if (chosen == null || StandIns.forced) null else chosen
}

/**
 * Reading a JVM class (by reflection or as an ASM descriptor) as an Onion type, as the
 * compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/toolbox/OnionTypeConversions.on`).
 * [[onion.compiler.OnionTypeConversion]] delegates here and keeps its Scala bodies as the
 * stand-in.
 */
trait TypeConversions {
  def fromClass(table: ClassTable, klass: Class[AnyRef]): TypedAST.Type
  def fromAsm(table: ClassTable, asmType: org.objectweb.asm.Type): TypedAST.Type
}

object TypeConversions {
  private val chosen: TypeConversions = ToolboxGlue.load("onion.typeconversion", "onion.compiler.toolbox.OnionTypeConversions")

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.typeconversion=scala` and inside [[StandIns.run]]. */
  def inOnion: TypeConversions = if (chosen == null || StandIns.forced) null else chosen
}

/** What the toolbox parts written in Onion ask of Scala: nested objects, `Option`s and the loader. */
object ToolboxGlue {
  private[toolbox] def load[A](property: String, className: String): A =
    if (System.getProperty(property, "onion") == "scala") null.asInstanceOf[A]
    else
      try Class.forName(className).getConstructor().newInstance().asInstanceOf[A]
      catch { case _: ClassNotFoundException => null.asInstanceOf[A] }

  def isAssignable(left: TypedAST.Type, right: TypedAST.Type): Boolean = TypedAST.TypeRules.isAssignable(left, right)
  /** A wildcard's lower bound; null when it has none. */
  def lowerBound(w: TypedAST.WildcardType): TypedAST.Type = w.lowerBound.orNull
  /** The receiver an extension block's container stands for; null when it is not one. */
  def extensionReceiverName(cd: TypedAST.ClassDefinition): String = cd.extensionReceiverName.orNull
  def isStatic(modifier: Int): Boolean = onion.compiler.Modifier.isStatic(modifier)
  /** The `java.lang` box classes, in the order [[Boxing]] tries them. */
  val boxNames: Array[String] = Array(
    "java.lang.Boolean", "java.lang.Byte", "java.lang.Short", "java.lang.Character",
    "java.lang.Integer", "java.lang.Long", "java.lang.Float", "java.lang.Double"
  )
  /** The primitives they box, in the same order. */
  val boxedPrimitives: Array[TypedAST.BasicType] = Array(
    TypedAST.BasicType.BOOLEAN, TypedAST.BasicType.BYTE, TypedAST.BasicType.SHORT, TypedAST.BasicType.CHAR,
    TypedAST.BasicType.INT, TypedAST.BasicType.LONG, TypedAST.BasicType.FLOAT, TypedAST.BasicType.DOUBLE
  )
}
