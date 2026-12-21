package onion.compiler

import scala.jdk.CollectionConverters.*

/**
 * The component types a `shape name = json` clause reads beyond the scalars every other
 * boundary shares (`ScalarConversions`): lists, nested records and absent keys.
 *
 * A component is described to the runtime (`onion.Shapes.json`, see `MappedShape`) by a
 * tag in a small grammar:
 *
 * {{{
 *   tag     ::= element | "List[" element "]"   followed by an optional "?"
 *   element ::= <scalar tag> | "Nested"
 * }}}
 *
 * `Nested` is a record that itself declares a json shape; its shape is reached through the
 * hidden `onion$$jsonShape()` every such record gets (see `Rewriting`), so the outer record
 * needs neither the inner record's shape name nor its declaration order.
 *
 * Rewriting classifies the component's *written* type (it runs before names resolve, but
 * replaces the module's own `type` aliases first, #2507), and typing classifies the
 * *resolved* one; a component is accepted only when the two agree, so an alias Rewriting
 * cannot see (one imported from another module) or a shadowing class named `List` can
 * never make the runtime read something other than what the declaration says (it is
 * E0061 instead).
 *
 * The tags are computed by Onion code (`OnionComponentTags.on`, see [[ComponentTags]]).
 */
private[compiler] object JsonShapeComponents {

  /** The hidden static method a record with a json shape carries: its first json shape. */
  val HiddenShapeMethod = "onion$$jsonShape"

  val NestedTag = "Nested"

  /** Whether `format` names the json document format (the only one that reads structure). */
  def isJsonFormat(format: String): Boolean = format.equalsIgnoreCase("json")

  /** The first `shape name = json` clause of a record, the one a nesting record reads it by. */
  def firstJsonClause(declaration: AST.RecordDeclaration): Option[AST.ShapeClause] =
    declaration.shapesList.asScala.find(_.source match {
      case f: AST.FormatSource => isJsonFormat(f.format)
      case _                   => false
    })

  /** Whether every shape clause of the record is a json one: only then may components go beyond scalars. */
  def allJson(declaration: AST.RecordDeclaration): Boolean =
    declaration.shapesList.size() > 0 && declaration.shapesList.asScala.forall(_.source match {
      case f: AST.FormatSource => isJsonFormat(f.format)
      case _                   => false
    })

  // ------------------------------------------------------------------ written types

  /** The tag for a component's written type, or None when a json shape cannot read it. */
  def tagOfAst(typeRef: AST.TypeNode): Option[String] = Option(ComponentTags.inOnion.jsonTagOfAst(typeRef))

  /** The written type of the record a `Nested` component reads, when there is one. */
  def nestedRecordOfAst(typeRef: AST.TypeNode): Option[AST.TypeDescriptor] =
    Option(ComponentTags.inOnion.nestedRecordOfAst(typeRef))

  // ------------------------------------------------------------------ resolved types

  /**
   * The tag for a component's resolved type, or None when a json shape cannot read it.
   * `isJsonRecord` answers whether a class is a record that declares a json shape.
   */
  def tagOfType(tp: TypedAST.Type, isJsonRecord: TypedAST.ClassType => Boolean): Option[String] =
    Option(ComponentTags.inOnion.jsonTagOfType(tp, ct => isJsonRecord(ct)))

  /** Whether a tag is an ordinary non-null scalar, which every shape format can read. */
  def isPlainScalar(tag: String): Boolean = ScalarConversions.byTag(tag).isDefined

  /** The component types a json shape reads, for E0061's "Supported component types". */
  def supportedDescription: String =
    onion.compiler.toolbox.MessageBundle.apply("error.semantic.jsonShapeComponentTypes", ScalarConversions.supportedNames)
}
