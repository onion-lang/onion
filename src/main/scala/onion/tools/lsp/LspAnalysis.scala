package onion.tools.lsp

import onion.compiler.{CompileError, CompileWarning, WarningCategory}
import org.eclipse.lsp4j._

/** What semantic tokens ask of the document's symbols. */
trait SemanticClassifier {
  /** What the document declares `name` to be; null to leave it to the TextMate grammar. */
  def kindOf(name: String): SymbolKind
  /** Whether the identifier at this 0-based line is its own declaration. */
  def isDeclarationAt(name: String, line: Int, column: Int): Boolean
}

/**
 * What the language server works out from a document's text, as the server calls the part
 * written in Onion (`src/main/onion-late/onion/tools/lsp/OnionLspAnalysis.on`, a late source
 * loaded by name): the symbols it declares, completion, hover, signature help, rename, semantic
 * tokens, and the diagnostics' ranges.
 *
 * It has no Scala stand-in: the language server never runs while the compiler is built
 * (docs/design/self-hosting-tools.md). The server itself, the protocol wiring and the
 * classpath lookups stay in Scala.
 */
trait LspAnalysis {
  /** Whether each character of `source` is ordinary code rather than a comment or a literal's body. */
  def codeMask(source: String): Array[Boolean]
  /** The delta-encoded semantic tokens of `content`. */
  def semanticTokens(content: String, classifier: SemanticClassifier): java.util.List[Integer]
  /** Every symbol the document declares: types, methods, fields, locals and parameters. */
  def definitions(uri: String, content: String): java.util.List[SymbolDefinition]
  /** The outline of the document. */
  def documentSymbols(content: String): java.util.List[DocumentSymbol]
  /** The edits renaming the identifier at the position; null when there is nothing to rename. */
  def renameEdits(content: String, line: Int, character: Int, newName: String): java.util.List[TextEdit]
  /** Completion items for the cursor at `character` of `lineText`, given every known symbol. */
  def completions(lineText: String, character: Int, symbols: java.util.List[SymbolDefinition]): java.util.List[CompletionItem]
  /** The hover text of `word`, given its first definition in the document (null for none); null for no hover. */
  def hoverText(word: String, definition: SymbolDefinition): String
  /** The name of the method whose argument list the cursor is in; empty for none. */
  def methodNameBefore(lineText: String, character: Int): String
  /** Signature help from the method's definitions; null when none has a signature. */
  def signatureHelp(lineText: String, character: Int, definitions: java.util.List[SymbolDefinition]): SignatureHelp
  /** The identifier at `column`; empty for none. */
  def wordAt(lineText: String, column: Int): String
  /** Line `line` (0-based) of `content`; empty past the end. */
  def lineAt(content: String, line: Int): String
  /** A compiler location as an editor range. */
  def locationToRange(location: onion.compiler.Location, content: String): Range
  def errorDiagnostic(error: CompileError, content: String): Diagnostic
  def warningDiagnostic(warning: CompileWarning, content: String): Diagnostic
  def internalErrorDiagnostic(error: Throwable): Diagnostic
  /** A directive error at the line and column (1-based) the CLI reports it at. */
  def directiveErrorDiagnostic(content: String, line: Int, column: Int, message: String): Diagnostic
  /** A diagnostic spanning the `//>` lines (1-based `lines`). */
  def directiveBlockDiagnostic(content: String, lines: java.util.List[Integer], severity: DiagnosticSeverity, message: String): Diagnostic
  /** The note shown while a project's dependencies resolve. */
  def projectPendingDiagnostic(): Diagnostic
}

object LspAnalysis {
  private lazy val loaded: LspAnalysis =
    try Class.forName("onion.tools.lsp.OnionLspAnalysis").getConstructor().newInstance().asInstanceOf[LspAnalysis]
    catch { case _: ClassNotFoundException => null }

  /** The Onion code. A build always has it; only the step that compiles the late sources does not. */
  def current: LspAnalysis = {
    val found = loaded
    if (found == null) throw new IllegalStateException("onion.tools.lsp.OnionLspAnalysis is not on the classpath")
    found
  }

  /** Asks the Onion code. */
  def answer[A](question: LspAnalysis => A): A = question(current)

  // ---- What the Onion code asks of Scala values ----

  /** A symbol, as the server keeps it. */
  def symbol(name: String, kind: SymbolKind, uri: String, line: Int, start: Int, end: Int, lineContent: String, signature: String): SymbolDefinition =
    SymbolDefinition(name, kind, uri, line, start, end, lineContent, signature)

  /** A library jar's effect-table warning, located in that jar rather than in the document. */
  def isLibraryTableWarning(warning: CompileWarning): Boolean =
    warning.category == WarningCategory.LibraryEffectTableMalformed ||
      warning.category == WarningCategory.LibraryEffectTableForeignClass

  def warningCode(warning: CompileWarning): String = warning.category.code

  // An answer of "none" for the Onion code, whose overrides cannot return a nullable type.
  def noText: String = null
  def noEdits: java.util.List[TextEdit] = null
  def noHelp: SignatureHelp = null

  /** An error's code (`E0005`); null for none. */
  def errorCode(error: CompileError): String = error.errorCode.orNull
}
