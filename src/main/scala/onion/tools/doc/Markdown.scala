package onion.tools.doc

/**
 * A minimal markdown-to-HTML renderer: ATX headings, bold and italics, inline code, fenced
 * code blocks, unordered and ordered lists, links and paragraphs. All literal text is
 * HTML-escaped. The rendering is Onion code (`OnionDocGeneration`).
 */
object Markdown {
  def toHtml(src: String): String = DocGeneration.onion.markdown(src)
}
