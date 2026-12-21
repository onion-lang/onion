package onion.tools.doc

/** A documented member (method, field, or constructor) within a type. */
final case class DocMember(
  kind: String,        // "method" | "field" | "constructor"
  name: String,
  signature: String,
  line: Int,
  doc: Option[DocComment]
)

/** A documented top-level type (class, interface, or record). */
final case class DocType(
  kind: String,        // "class" | "interface" | "record"
  name: String,
  signature: String,
  line: Int,
  doc: Option[DocComment],
  constructors: List[DocMember],
  methods: List[DocMember],
  fields: List[DocMember]
)

/** A whole documented compilation unit (one source file). */
final case class DocFile(sourceName: String, types: List[DocType])

object DocModel {
  /**
   * Build a documented model from Onion source text (the Onion code, `OnionDocGeneration`).
   *
   * @param sourceText the raw `.on` source
   * @param sourceName a display name for the file (used in the model)
   */
  def fromSource(sourceText: String, sourceName: String): DocFile =
    DocGeneration.onion.model(sourceText, sourceName)
}
