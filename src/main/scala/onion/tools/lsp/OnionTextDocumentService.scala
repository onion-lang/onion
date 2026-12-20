/* ************************************************************** *
 *                                                                *
 * Copyright (c) 2016-, Kota Mizushima, All rights reserved.      *
 *                                                                *
 *                                                                *
 * This software is distributed under the modified BSD License.   *
 * ************************************************************** */
package onion.tools.lsp

import onion.compiler._
import onion.tools.ScriptDirectives
import org.eclipse.lsp4j._
import org.eclipse.lsp4j.jsonrpc.messages.{Either => LspEither}
import org.eclipse.lsp4j.services.TextDocumentService

import java.io.StringReader
import java.net.URI
import java.util.concurrent.{CompletableFuture, ConcurrentHashMap}
import scala.jdk.CollectionConverters._

/**
 * Represents a symbol definition with its location.
 */
case class SymbolDefinition(
  name: String,
  kind: SymbolKind,
  uri: String,
  line: Int,
  startChar: Int,
  endChar: Int,
  lineContent: String = "",
  signature: String = ""
) {
  def toLocation: org.eclipse.lsp4j.Location = {
    val range = new Range(
      new Position(line, startChar),
      new Position(line, endChar)
    )
    new org.eclipse.lsp4j.Location(uri, range)
  }
}

/**
 * Symbol table that stores all symbol definitions for quick lookup.
 */
class SymbolTable {
  private val symbols = new ConcurrentHashMap[String, java.util.List[SymbolDefinition]]()

  def add(symbol: SymbolDefinition): Unit = {
    symbols.computeIfAbsent(symbol.name, _ => new java.util.ArrayList[SymbolDefinition]())
    symbols.get(symbol.name).add(symbol)
  }

  def lookup(name: String): Seq[SymbolDefinition] = {
    val defs = symbols.get(name)
    if (defs != null) defs.asScala.toSeq else Seq.empty
  }

  def lookupInUri(name: String, uri: String): Seq[SymbolDefinition] = {
    lookup(name).filter(_.uri == uri)
  }

  def clear(uri: String): Unit = {
    symbols.forEach { (_, defs) =>
      defs.removeIf(_.uri == uri)
    }
    // Remove empty entries
    symbols.entrySet().removeIf(_.getValue.isEmpty)
  }

  def allSymbols: Seq[SymbolDefinition] = {
    symbols.values().asScala.flatMap(_.asScala).toSeq
  }
}

/**
 * Handles text document operations for the Onion Language Server.
 * Provides diagnostics, hover, completion, and go-to-definition.
 */
object OnionTextDocumentService {

  /**
   * Compiler settings for editor validation.
   *
   * `runContracts = false` is the load-bearing part: a closed predicate (`ensures result`) and a
   * history counterexample are executed by the build, so leaving them on means the editor runs
   * whatever the file currently says on every keystroke, in a half-typed state (issue #346).
   * Contract predicates belong to the build -- `onionc`, `onion`, `onion build`, `onion test` --
   * where they run once against a file the author considers finished.
   */
  def validationConfig: CompilerConfig = validationConfig(None)

  /**
   * @param file the document being validated, used to find its `onion.toml` and validate
   *             against the project's own classes and resolved dependencies. Without it
   *             the classpath is just `.`, which is right for a standalone script and
   *             wrong for anything in a project.
   */
  def validationConfig(file: Option[java.nio.file.Path]): CompilerConfig =
    validationConfig(file, Seq.empty)

  /**
   * @param scriptJars what a standalone script's `//> using dep` directives resolved to
   *                   (see [[LspScriptClasspath]]); they follow the document's own classpath,
   *                   as they follow `-classpath` for `onion script.on`.
   */
  def validationConfig(file: Option[java.nio.file.Path], scriptJars: Seq[String]): CompilerConfig =
    validationConfig(LspProjectClasspath.forDocument(file), scriptJars)

  /** @param classpath the document's own classpath, as [[LspProjectClasspath]] answers it */
  def validationConfig(classpath: Seq[String], scriptJars: Seq[String]): CompilerConfig =
    CompilerConfig(classpath ++ scriptJars, null, "UTF-8", "", 100, runContracts = false)
}

class OnionTextDocumentService(server: OnionLanguageServer) extends TextDocumentService {
  private var client: org.eclipse.lsp4j.services.LanguageClient = _
  private val documents = new ConcurrentHashMap[String, DocumentState]()
  private val symbolTable = new SymbolTable()

  /** The directive set (by key) each open standalone script declares, for revalidation. */
  private val scriptKeys = new ConcurrentHashMap[String, String]()

  /**
   * The jars each open script last validated with, kept for while its header is
   * momentarily malformed (half-typed): validating without them would underline every
   * imported type for the length of one keystroke.
   */
  private val lastScriptJars = new ConcurrentHashMap[String, Seq[String]]()

  private val scriptClasspath = new LspScriptClasspath(
    wanted = key => scriptKeys.containsValue(key),
    onSettled = key => scriptKeys.forEach { (uri, k) => if (k == key) revalidate(uri) }
  )

  def connect(client: org.eclipse.lsp4j.services.LanguageClient): Unit = {
    this.client = client
  }

  override def didOpen(params: DidOpenTextDocumentParams): Unit = {
    val uri = params.getTextDocument.getUri
    val content = params.getTextDocument.getText
    documents.put(uri, DocumentState(content, params.getTextDocument.getVersion))
    updateSymbolTable(uri, content)
    validateDocument(uri, content)
  }

  override def didChange(params: DidChangeTextDocumentParams): Unit = {
    val uri = params.getTextDocument.getUri
    val changes = params.getContentChanges.asScala
    if (changes.nonEmpty) {
      val content = changes.last.getText
      documents.put(uri, DocumentState(content, params.getTextDocument.getVersion))
      updateSymbolTable(uri, content)
      validateDocument(uri, content)
    }
  }

  override def didClose(params: DidCloseTextDocumentParams): Unit = {
    val uri = params.getTextDocument.getUri
    documents.remove(uri)
    symbolTable.clear(uri)
    scriptKeys.remove(uri)
    lastScriptJars.remove(uri)
    // Clear diagnostics
    client.publishDiagnostics(new PublishDiagnosticsParams(uri, java.util.Collections.emptyList()))
  }

  override def didSave(params: DidSaveTextDocumentParams): Unit = {
    val uri = params.getTextDocument.getUri
    val state = documents.get(uri)
    if (state != null) {
      // Saving is the signal to retry a dependency resolution that failed.
      ScriptDirectives.parse(state.content).foreach { d =>
        if (!d.isEmpty) scriptClasspath.retryIfFailed(d)
      }
      validateDocument(uri, state.content)
    }
  }

  override def completion(params: CompletionParams): CompletableFuture[LspEither[java.util.List[CompletionItem], CompletionList]] = {
    CompletableFuture.supplyAsync { () =>
      val state = documents.get(params.getTextDocument.getUri)
      val position = params.getPosition
      val items =
        if (state == null) new java.util.ArrayList[CompletionItem]()
        else LspAnalysis.answer { a =>
          a.completions(a.lineAt(state.content, position.getLine), position.getCharacter, symbolTable.allSymbols.asJava)
        }
      LspEither.forLeft(items)
    }
  }

  override def hover(params: HoverParams): CompletableFuture[Hover] = {
    CompletableFuture.supplyAsync { () =>
      val uri = params.getTextDocument.getUri
      val position = params.getPosition
      val state = documents.get(uri)
      if (state == null) null
      else {
        val hoverText = LspAnalysis.answer { a =>
          val word = a.wordAt(a.lineAt(state.content, position.getLine), position.getCharacter)
          a.hoverText(word, symbolTable.lookupInUri(word, uri).headOption.orNull)
        }
        if (hoverText == null) null
        else {
          val content = new MarkupContent()
          content.setKind(MarkupKind.MARKDOWN)
          content.setValue(hoverText)
          new Hover(content)
        }
      }
    }
  }

  override def definition(params: DefinitionParams): CompletableFuture[LspEither[java.util.List[? <: org.eclipse.lsp4j.Location], java.util.List[? <: LocationLink]]] = {
    CompletableFuture.supplyAsync { () =>
      val uri = params.getTextDocument.getUri
      val position = params.getPosition
      val state = documents.get(uri)

      val locations = new java.util.ArrayList[org.eclipse.lsp4j.Location]()

      if (state != null) {
        val word = LspAnalysis.answer(a => a.wordAt(a.lineAt(state.content, position.getLine), position.getCharacter))
        if (word.nonEmpty) {
          // First, look for definitions in the current document, then in all documents
          val localDefs = symbolTable.lookupInUri(word, uri)
          val defs = if (localDefs.nonEmpty) localDefs else symbolTable.lookup(word)
          defs.foreach(d => locations.add(d.toLocation))
        }
      }

      LspEither.forLeft(locations)
    }
  }

  override def signatureHelp(params: SignatureHelpParams): CompletableFuture[SignatureHelp] = {
    CompletableFuture.supplyAsync { () =>
      val uri = params.getTextDocument.getUri
      val position = params.getPosition
      val state = documents.get(uri)
      if (state == null) null
      else LspAnalysis.answer { a =>
        val line = a.lineAt(state.content, position.getLine)
        val methodName = a.methodNameBefore(line, position.getCharacter)
        if (methodName.isEmpty) null
        else a.signatureHelp(line, position.getCharacter, symbolTable.lookupInUri(methodName, uri).asJava)
      }
    }
  }

  override def documentSymbol(params: DocumentSymbolParams): CompletableFuture[java.util.List[LspEither[SymbolInformation, DocumentSymbol]]] = {
    CompletableFuture.supplyAsync { () =>
      val state = documents.get(params.getTextDocument.getUri)
      val symbols = new java.util.ArrayList[LspEither[SymbolInformation, DocumentSymbol]]()
      if (state != null)
        LspAnalysis.answer(_.documentSymbols(state.content)).forEach(s => symbols.add(LspEither.forRight(s)))
      symbols
    }
  }

  /**
   * Rename is file-local and not scope-aware: it rewrites every *code* occurrence of the
   * identifier in the open document. It does not distinguish two unrelated locals that
   * happen to share a name, and it cannot see other files.
   *
   * What it will no longer do is edit comments and string literals. Renaming `count` used
   * to rewrite `"count of items"` and `// count starts at zero` along with the code — an
   * edit that changes a program's output while calling itself a rename, which the compiler
   * still accepts, so nothing catches it.
   *
   * A `#{ … }` interpolation is code, so the `count` in `"n=#{count}"` is renamed with the
   * rest; skipping everything between quotes would have broken the file the other way.
   */
  override def rename(params: RenameParams): CompletableFuture[WorkspaceEdit] = {
    CompletableFuture.supplyAsync { () =>
      val uri = params.getTextDocument.getUri
      val state = documents.get(uri)
      val newName = params.getNewName

      if (state == null || newName == null || newName.isEmpty) null
      else {
        val position = params.getPosition
        val edits = LspAnalysis.answer(_.renameEdits(state.content, position.getLine, position.getCharacter, newName))
        if (edits == null) null
        else {
          val changes = new java.util.HashMap[String, java.util.List[TextEdit]]()
          changes.put(uri, edits)
          val edit = new WorkspaceEdit()
          edit.setChanges(changes)
          edit
        }
      }
    }
  }

  /**
   * Semantic tokens, which is the colouring the TextMate grammar cannot produce: it decides
   * what a word is from the shape of the line around it, so a class, a method, a field and
   * a local all look alike. This classifies each identifier by what the document declares
   * it to be.
   *
   * Identifiers the document does not declare produce no token at all, and the editor falls
   * back to the grammar for them. Semantic tokens override the grammar, so a guess here
   * would replace a right answer with a wrong one.
   */
  override def semanticTokensFull(
    params: SemanticTokensParams
  ): CompletableFuture[SemanticTokens] = {
    CompletableFuture.supplyAsync { () =>
      val uri = params.getTextDocument.getUri
      val state = documents.get(uri)
      if (state == null) new SemanticTokens(java.util.Collections.emptyList())
      else {
        val classifier = new SemanticClassifier {
          def kindOf(name: String): SymbolKind = symbolTable.lookupInUri(name, uri).headOption.map(_.kind).orNull
          def isDeclarationAt(name: String, line: Int, column: Int): Boolean =
            symbolTable.lookupInUri(name, uri).exists(symbol => symbol.line == line)
        }
        new SemanticTokens(LspAnalysis.answer(_.semanticTokens(state.content, classifier)))
      }
    }
  }

  /**
   * Formatting, sharing its implementation with `onion fmt` so the editor and the command
   * line can never disagree about what formatted means.
   *
   * The result is one edit replacing the whole document. A minimal diff would preserve the
   * editor's decorations better, but computing one from two strings risks producing an edit
   * that does not reconstruct the formatted text — and a formatter that corrupts a buffer on
   * save is worse than one that scrolls it.
   *
   * The formatted text is re-lexed and compared token for token before being offered. That
   * cannot fail for a whitespace-only formatter, which is precisely why it is checked here:
   * an editor applies this on every save, without anyone reading the result first.
   */
  override def formatting(
    params: DocumentFormattingParams
  ): CompletableFuture[java.util.List[? <: TextEdit]] = {
    CompletableFuture.supplyAsync { () =>
      val state = documents.get(params.getTextDocument.getUri)
      if (state == null) java.util.Collections.emptyList[TextEdit]()
      else {
        val result = onion.tools.format.OnionFormatter.format(state.content)
        val safe =
          result.changed &&
            onion.tools.format.OnionFormatter.signature(result.text) ==
              onion.tools.format.OnionFormatter.signature(state.content)
        if (!safe) java.util.Collections.emptyList[TextEdit]()
        else {
          val lines = state.content.split("\n", -1)
          val end = new Position(lines.length - 1, lines.last.length)
          java.util.Collections.singletonList(
            new TextEdit(new Range(new Position(0, 0), end), result.text))
        }
      }
    }
  }

  /**
   * Updates the symbol table with all definitions from the document: classes, interfaces,
   * methods, fields, local variables and parameters.
   */
  private def updateSymbolTable(uri: String, content: String): Unit = {
    symbolTable.clear(uri)
    LspAnalysis.answer(_.definitions(uri, content)).forEach(symbolTable.add)
  }

  /**
   * Search all indexed symbols (across all open documents) for workspace symbol
   * requests. Returns symbols whose names contain the query string.
   */
  def searchSymbols(query: String): Seq[SymbolDefinition] = {
    val lowerQuery = query.toLowerCase
    symbolTable.allSymbols.filter(_.name.toLowerCase.contains(lowerQuery))
  }

  /** Validates the document's current text again, if it is still open. */
  private def revalidate(uri: String): Unit = synchronized {
    val state = documents.get(uri)
    if (state != null) validateDocument(uri, state.content)
  }

  /**
   * Synchronized because a background dependency resolution revalidates too (see
   * [[revalidate]]): without the lock it could publish diagnostics for older text after
   * the listener thread had published them for newer.
   */
  private def validateDocument(uri: String, content: String): Unit = synchronized {
    val fileName = extractFileName(uri)
    val path = extractPath(uri)

    val diagnostics = scriptDependencies(uri, path, content) match {
      case ScriptPlan.Hold(notes) => notes
      case ScriptPlan.Compile(jars, notes) =>
        LspProjectClasspath.lookup(path, onProjectSettled) match {
          case LspProjectClasspath.Lookup.Pending =>
            notes :+ projectPendingDiagnostic()
          case LspProjectClasspath.Lookup.Ready(classpath) =>
            val compiler = new OnionCompiler(OnionTextDocumentService.validationConfig(classpath, jars))
            notes ++ (
              try {
                val result = compiler.compileDetailed(Seq(new StreamInputSource(() => new StringReader(content), fileName)))
                result.diagnostics.errors.map(e => LspAnalysis.answer(_.errorDiagnostic(e, content))) ++
                  result.diagnostics.warnings.map(w => LspAnalysis.answer(_.warningDiagnostic(w, content)))
              } catch {
                case e: Throwable =>
                  // Compiler crashes should never bring down the LSP server.
                  Seq(LspAnalysis.answer(_.internalErrorDiagnostic(e)))
              })
        }
    }

    client.publishDiagnostics(new PublishDiagnosticsParams(uri, diagnostics.asJava))
  }

  /** Validates again every open document of the project whose dependencies have just resolved. */
  private def onProjectSettled(root: java.nio.file.Path): Unit =
    documents.keySet.asScala.toSeq.foreach { uri =>
      if (extractPath(uri).flatMap(LspProjectClasspath.projectRoot).contains(root)) revalidate(uri)
    }

  /** Held diagnostics: the compiler would report every type a dependency provides as not found. */
  private def projectPendingDiagnostic(): Diagnostic = LspAnalysis.answer(_.projectPendingDiagnostic())

  /** What a document's `//> using` directives mean for validating it now. */
  private enum ScriptPlan {
    /** Compile with these extra jars, and publish `notes` with the compiler's diagnostics. */
    case Compile(jars: Seq[String], notes: Seq[Diagnostic])
    /** Do not compile yet (dependencies are resolving); publish only `notes`. */
    case Hold(notes: Seq[Diagnostic])
  }

  /**
   * A file inside a project takes its dependencies from `onion.toml`, as `onion build`
   * does, so its directives are not resolved; a warning says so, since otherwise the
   * dependency's types would be underlined with no hint why. A standalone script's
   * directives are parsed exactly as `onion script.on` parses them: a malformed one is an
   * error at its line with the CLI's message, and a well-formed set is resolved in the
   * background (see [[LspScriptClasspath]]). Until it is, diagnostics are held: the
   * compiler would otherwise report every type the dependency provides as not found.
   */
  private def scriptDependencies(uri: String, path: Option[java.nio.file.Path], content: String): ScriptPlan = {
    def noDirectives(): ScriptPlan = {
      scriptKeys.remove(uri)
      lastScriptJars.remove(uri)
      ScriptPlan.Compile(Seq.empty, Seq.empty)
    }
    path.flatMap(LspProjectClasspath.projectRoot) match {
      case Some(root) =>
        val lines = ScriptDirectives.directiveLines(content)
        if (lines.isEmpty) noDirectives()
        else {
          scriptKeys.remove(uri)
          lastScriptJars.remove(uri)
          ScriptPlan.Compile(Seq.empty, Seq(directiveBlockDiagnostic(content, lines, DiagnosticSeverity.Warning,
            "`//> using` directives are not used inside a project: `onion build` (and this editor) take " +
              s"dependencies from ${root.resolve("onion.toml")}. Declare them under [dependencies] there; " +
              "`onion` and `onionc` still read these directives when given this file directly.")))
        }
      case None =>
        ScriptDirectives.parse(content) match {
          case Left(error) =>
            ScriptPlan.Compile(
              Option(lastScriptJars.get(uri)).getOrElse(Seq.empty),
              Seq(directiveErrorDiagnostic(content, error)))
          case Right(directives) if directives.isEmpty => noDirectives()
          case Right(directives) =>
            scriptKeys.put(uri, scriptClasspath.keyOf(directives))
            scriptClasspath.lookup(directives) match {
              case LspScriptClasspath.Lookup.Ready(jars) =>
                lastScriptJars.put(uri, jars)
                ScriptPlan.Compile(jars, Seq.empty)
              case LspScriptClasspath.Lookup.Pending =>
                ScriptPlan.Hold(Seq(directiveBlockDiagnostic(content, ScriptDirectives.directiveLines(content),
                  DiagnosticSeverity.Information,
                  "Resolving the `//> using` dependencies; this file is checked once they are on the classpath")))
              case LspScriptClasspath.Lookup.Failed(message) =>
                lastScriptJars.remove(uri)
                ScriptPlan.Compile(Seq.empty, Seq(directiveBlockDiagnostic(content,
                  ScriptDirectives.directiveLines(content), DiagnosticSeverity.Error, message)))
            }
        }
    }
  }

  private def directiveErrorDiagnostic(content: String, error: ScriptDirectives.DirectiveError): Diagnostic =
    LspAnalysis.answer(_.directiveErrorDiagnostic(content, error.line, error.column, error.message))

  private def directiveBlockDiagnostic(content: String, lines: Seq[Int], severity: DiagnosticSeverity, message: String): Diagnostic =
    LspAnalysis.answer(_.directiveBlockDiagnostic(content, lines.map(Integer.valueOf).asJava, severity, message))

  private[lsp] def locationToRange(location: onion.compiler.Location, content: String): Range =
    LspAnalysis.answer(_.locationToRange(location, content))

  /** The document as a filesystem path, when the client gave a `file:` URI. */
  private def extractPath(uri: String): Option[java.nio.file.Path] =
    try Option(java.nio.file.Paths.get(new URI(uri)))
    catch { case _: Exception => None }

  private def extractFileName(uri: String): String = {
    try {
      val path = new URI(uri).getPath
      if (path != null) path.split("/").last else "unknown.on"
    } catch {
      case _: Exception => "unknown.on"
    }
  }

  private case class DocumentState(content: String, version: Int)
}
