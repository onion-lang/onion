package onion.tools.doc

/**
 * A parsed javadoc-style tag such as `@param`, `@return`, `@throws`, etc.
 *
 * @param kind  the tag name without the leading `@` (e.g. "param", "return")
 * @param arg   the first token after the tag when the tag takes a name/type
 *              (e.g. the parameter name for `@param`), otherwise empty
 * @param desc  the remaining description text
 */
final case class DocTag(kind: String, arg: String, desc: String)

/**
 * A parsed doc-comment documentation comment.
 *
 * @param summary the text up to the first blank line or first tag
 * @param body    the full description text preceding any tags (markdown source)
 * @param tags    the collected `@`-tags in source order
 */
final case class DocComment(summary: String, body: String, tags: List[DocTag]) {
  def params: List[DocTag]   = tags.filter(_.kind == "param")
  def returns: Option[DocTag] = tags.find(_.kind == "return")
  def throwsTags: List[DocTag] =
    tags.filter(t => t.kind == "throws" || t.kind == "exception")
  def see: List[DocTag]       = tags.filter(_.kind == "see")
  def since: Option[DocTag]   = tags.find(_.kind == "since")
  def deprecated: Option[DocTag] = tags.find(_.kind == "deprecated")
  def author: List[DocTag]    = tags.filter(_.kind == "author")
}

object DocComment {
  /** Parse a doc comment, with or without its delimiters (the Onion code, `OnionDocGeneration`). */
  def parse(raw: String): DocComment = DocGeneration.onion.parseComment(raw)
}
