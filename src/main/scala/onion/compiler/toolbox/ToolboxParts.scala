package onion.compiler.toolbox

import onion.compiler.{ClassTable, TypedAST}

/**
 * How a type and a method are named to the user, as the compiler calls the version written
 * in Onion (`src/main/onion-late/onion/compiler/toolbox/OnionTypeForms.on`, a late source
 * loaded by name). [[TypeFormatting]] delegates here;
 * each method is documented there.
 */
trait TypeForms {
  def sourceForm(tp: TypedAST.Type): String
  def componentWrittenForm(component: TypedAST.Type): String
  def methodReference(owner: TypedAST.ClassType, name: String, isStatic: Boolean): String
  def sourceMethodName(name: String): String
}

object TypeForms {
  /** The version written in Onion. */
  val inOnion: TypeForms = ToolboxGlue.load("onion.compiler.toolbox.OnionTypeForms")
}

/**
 * Boxing and unboxing of primitive values, as the compiler calls the version written in
 * Onion (`src/main/onion-late/onion/compiler/toolbox/OnionBoxingRules.on`). [[Boxing]]
 * delegates here; each method is documented there.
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
  /** The version written in Onion. */
  val inOnion: BoxingRules = ToolboxGlue.load("onion.compiler.toolbox.OnionBoxingRules")
}

/**
 * Reading a JVM class (by reflection or as an ASM descriptor) as an Onion type, as the
 * compiler calls the version written in Onion
 * (`src/main/onion-late/onion/compiler/toolbox/OnionTypeConversions.on`).
 * [[onion.compiler.OnionTypeConversion]] delegates here.
 */
trait TypeConversions {
  def fromClass(table: ClassTable, klass: Class[AnyRef]): TypedAST.Type
  def fromAsm(table: ClassTable, asmType: org.objectweb.asm.Type): TypedAST.Type
}

object TypeConversions {
  /** The version written in Onion. */
  val inOnion: TypeConversions = ToolboxGlue.load("onion.compiler.toolbox.OnionTypeConversions")
}

/** What the toolbox parts written in Onion ask of Scala: nested objects, `Option`s and the loader. */
object ToolboxGlue {
  private[toolbox] def load[A](className: String): A =
    try Class.forName(className).getConstructor().newInstance().asInstanceOf[A]
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException(s"internal error: the compiler's Onion classes are missing (${className.substring(className.lastIndexOf('.') + 1)})", e)
    }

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
