package onion.compiler

/** Whether a class is a record that declares a json shape. */
trait JsonRecords {
  def isJsonRecord(ct: TypedAST.ClassType): Boolean
}

/**
 * The tag a boundary derivation reads a record component by, as the compiler calls the
 * version written in Onion (`src/main/onion-late/onion/compiler/OnionComponentTags.on`, a
 * late source loaded by name). [[ScalarConversions]] and [[JsonShapeComponents]] delegate
 * here and keep their Scala bodies as the stand-in; each method is documented there. A
 * null answer means the type cannot be read.
 */
trait ComponentTags {
  def scalarOfAst(typeRef: AST.TypeNode): String
  def scalarOfType(tp: TypedAST.Type): String
  def jsonTagOfAst(typeRef: AST.TypeNode): String
  def nestedRecordOfAst(typeRef: AST.TypeNode): AST.TypeDescriptor
  def jsonTagOfType(tp: TypedAST.Type, records: JsonRecords): String
}

object ComponentTags {
  private val chosen: ComponentTags =
    if (System.getProperty("onion.componenttags", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.OnionComponentTags").getConstructor().newInstance().asInstanceOf[ComponentTags]
      catch { case _: ClassNotFoundException => null }

  /** The version written in Onion; null in the build step that compiles it, with `-Donion.componenttags=scala` and inside [[StandIns.run]]. */
  def inOnion: ComponentTags = if (chosen == null || StandIns.forced) null else chosen
}
