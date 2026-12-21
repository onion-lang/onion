package onion.tools.lsp

import scala.jdk.CollectionConverters.*

/**
 * Semantic tokens: the colouring a TextMate grammar cannot produce.
 *
 * The shipped grammar decides what a word is by the shape of the line around it, so every
 * identifier looks alike — a class, a method, a field and a local are all just words. This
 * classifies each one by what the document actually declares it to be, which is the whole
 * reason a language server offers colouring at all.
 *
 * '''It emits nothing it is unsure of.''' An identifier the document does not declare
 * produces no token, and the editor falls back to the TextMate grammar for it. Emitting a
 * guess would be worse than silence: semantic tokens override the grammar, so a wrong guess
 * replaces a right answer.
 *
 * Two encoding details the protocol makes easy to get wrong:
 *
 *   - Tokens are '''delta-encoded''' — five integers each, relative to the token before —
 *     so they must be emitted in source order or the whole file's colouring shifts.
 *   - A token '''cannot span lines'''. A block comment or a multi-line string is therefore
 *     split into one token per line, which is why the lexer's own extents are not used
 *     directly.
 *
 * Keyword and operator kinds are derived from the generated parser's own `tokenImage`
 * table rather than listed here, so a keyword added to the grammar is classified without
 * anyone remembering to update this file. That is the same duplication that rotted the
 * TextMate grammar to 70% coverage; here it is simply absent.
 *
 * The classification itself is Onion code (`OnionLspAnalysis`); this object keeps the legend
 * the server announces, whose order the Onion code's token type numbers follow.
 */
object OnionSemanticTokens:

  /** The legend, in index order — the protocol identifies a type by its position here. */
  val TokenTypes: java.util.List[String] = List(
    "keyword", "comment", "string", "number", "regexp", "operator",
    "class", "interface", "enum", "struct", "method", "property", "variable",
    "type", "function").asJava

  val TokenModifiers: java.util.List[String] = List("declaration").asJava
