package onion.compiler.toolbox

import onion.compiler.{ClassTable, TypedAST}

/** The Scala typing hosts compile before the late Onion sources. */
trait ToolboxParts {
  def boxedType(table: ClassTable, primitive: TypedAST.BasicType): TypedAST.ClassType
  def boxing(table: ClassTable, node: TypedAST.Term): TypedAST.Term
  def boxForSlot(table: ClassTable, term: TypedAST.Term, formal: TypedAST.Type): TypedAST.Term
  def asReference(table: ClassTable, node: TypedAST.Term): TypedAST.Term
  def adaptArgument(table: ClassTable, p: TypedAST.Term, f: TypedAST.Type): TypedAST.Term
  def adaptArguments(table: ClassTable, parameters: Array[TypedAST.Term], formals: Array[TypedAST.Type]): Array[TypedAST.Term]
  def unboxing(table: ClassTable, node: TypedAST.Term, targetType: TypedAST.BasicType): TypedAST.Term
  def tryUnboxToBoolean(table: ClassTable, term: TypedAST.Term): TypedAST.Term
  def tryUnboxToInteger(table: ClassTable, term: TypedAST.Term): TypedAST.Term
  def tryUnboxToNumeric(table: ClassTable, term: TypedAST.Term): TypedAST.Term
  def unboxedType(table: ClassTable, tp: TypedAST.Type): TypedAST.BasicType
  def primitiveOfBoxName(name: String): TypedAST.BasicType
  def sourceForm(tp: TypedAST.Type): String
}

object ToolboxParts {
  val instance: ToolboxParts = Class.forName("onion.compiler.toolbox.ScalaToolbox")
    .getConstructor().newInstance().asInstanceOf[ToolboxParts]
}

object TypeFormatting {
  export ToolboxParts.instance.sourceForm
}

object Boxing {
  export ToolboxParts.instance.{sourceForm as _, primitiveOfBoxName as _, unboxedType as _, *}

  def primitiveOfBoxName(name: String): Option[TypedAST.BasicType] = Option(ToolboxParts.instance.primitiveOfBoxName(name))
  def unboxedType(table: ClassTable, tp: TypedAST.Type): Option[TypedAST.BasicType] =
    Option(ToolboxParts.instance.unboxedType(table, tp))

  def tryUnboxToNumeric(table: ClassTable, term: TypedAST.Term, isNumeric: TypedAST.BasicType => Boolean): TypedAST.Term =
    if (term.isBasicType) term
    else unboxedType(table, term.`type`).filter(isNumeric).map(unboxing(table, term, _)).getOrElse(term)
}
