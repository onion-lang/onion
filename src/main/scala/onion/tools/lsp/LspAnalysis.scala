package onion.tools.lsp

import onion.compiler.{CompileError, CompileWarning, StandIns, WarningCategory}
import org.eclipse.lsp4j._

import scala.jdk.CollectionConverters._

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
 * [[LspStandIn]] (with [[SourceRegions]] and [[OnionSemanticTokens]]) is the Scala stand-in
 * for a build without the Onion class (docs/design/self-hosting-tools.md). The server itself,
 * the protocol wiring and the classpath lookups stay in Scala.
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
  private val chosen: LspAnalysis =
    if (System.getProperty("onion.lsp", "onion") == "scala") null
    else
      try Class.forName("onion.tools.lsp.OnionLspAnalysis").getConstructor().newInstance().asInstanceOf[LspAnalysis]
      catch { case _: ClassNotFoundException => null }

  /** The Onion code; null in a build without it, with `-Donion.lsp=scala` and inside [[StandIns.run]]. */
  def inOnion: LspAnalysis = if (chosen == null || StandIns.forced) null else chosen

  /** The analysis to use: the Onion code, or the stand-in. */
  def current: LspAnalysis = { val onion = inOnion; if (onion == null) LspStandIn else onion }

  /** The answer of the Onion code, held to the stand-in's under `-Donion.standins=check`. */
  def answer[A](question: LspAnalysis => A): A = {
    val onion = inOnion
    if (onion == null) question(LspStandIn)
    else {
      val result = question(onion)
      if (StandIns.checking) {
        val expected = StandIns.run(question(LspStandIn))
        if (!java.util.Objects.deepEquals(result, expected))
          throw new IllegalStateException(
            s"the parts written in Onion and their Scala stand-ins disagree: the language server gave\n$result\nagainst\n$expected")
      }
      result
    }
  }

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

/** The Scala stand-in for the Onion analysis. */
object LspStandIn extends LspAnalysis {
  // Onion keywords for completion
  private[lsp] val keywords = Array(
    "class", "interface", "abstract", "final", "static", "public", "private", "protected",
    "def", "var", "val", "if", "else", "while", "for", "return", "break", "continue",
    "new", "this", "super", "null", "true", "false", "import", "package",
    "try", "catch", "finally", "throw", "throws", "enum", "record", "sealed",
    "select", "case", "otherwise", "extends", "implements"
  )

  // Built-in types
  private[lsp] val builtinTypes = Array(
    "Int", "Long", "Short", "Byte", "Float", "Double", "Boolean", "Char", "String",
    "Unit", "Void", "Object", "Array", "List", "Map", "Set", "Option", "Result"
  )

  // Common standard library classes
  private[lsp] val stdLibClasses = Array(
    "IO", "Strings", "Files", "DateTime", "Http", "Json", "Regex", "Math"
  )

  def codeMask(source: String): Array[Boolean] = SourceRegions.standInCodeMask(source)

  def semanticTokens(content: String, classifier: SemanticClassifier): java.util.List[Integer] =
    OnionSemanticTokens.encode(content, name => Option(classifier.kindOf(name)), classifier.isDeclarationAt)

  def completions(lineText: String, character: Int, symbols: java.util.List[SymbolDefinition]): java.util.List[CompletionItem] = {
    val items = new java.util.ArrayList[CompletionItem]()
    val line = lineText
    val prefix = getWordBeforeCursor(line, character)

    keywords.filter(_.startsWith(prefix)).foreach { kw =>
      val item = new CompletionItem(kw)
      item.setKind(CompletionItemKind.Keyword)
      item.setDetail("keyword")
      items.add(item)
    }

    builtinTypes.filter(_.toLowerCase.startsWith(prefix.toLowerCase)).foreach { t =>
      val item = new CompletionItem(t)
      item.setKind(CompletionItemKind.Class)
      item.setDetail("type")
      items.add(item)
    }

    stdLibClasses.filter(_.toLowerCase.startsWith(prefix.toLowerCase)).foreach { c =>
      val item = new CompletionItem(c)
      item.setKind(CompletionItemKind.Module)
      item.setDetail("standard library")
      items.add(item)
    }

    // IO method completions when typing "IO::"
    if (line.contains("IO::") || prefix.startsWith("IO::")) {
      val ioMethods = Array(
        ("println", "Prints a line to stdout"),
        ("print", "Prints to stdout without newline"),
        ("readLine", "Reads a line from stdin")
      )
      ioMethods.foreach { case (name, doc) =>
        val item = new CompletionItem(s"IO::$name")
        item.setKind(CompletionItemKind.Method)
        item.setDetail("IO method")
        item.setDocumentation(doc)
        items.add(item)
      }
    }

    // User-defined symbols
    symbols.asScala.foreach { symbol =>
      if (symbol.name.toLowerCase.startsWith(prefix.toLowerCase)) {
        val item = new CompletionItem(symbol.name)
        item.setKind(symbolKindToCompletionItemKind(symbol.kind))
        item.setDetail(symbolKindLabel(symbol.kind))
        items.add(item)
      }
    }
    items
  }

  private def symbolKindToCompletionItemKind(kind: SymbolKind): CompletionItemKind = kind match {
    case SymbolKind.Class => CompletionItemKind.Class
    case SymbolKind.Interface => CompletionItemKind.Interface
    case SymbolKind.Enum => CompletionItemKind.Enum
    case SymbolKind.Struct => CompletionItemKind.Struct
    case SymbolKind.Method => CompletionItemKind.Method
    case SymbolKind.Field => CompletionItemKind.Field
    case SymbolKind.Variable => CompletionItemKind.Variable
    case _ => CompletionItemKind.Text
  }

  private def symbolKindLabel(kind: SymbolKind): String = kind match {
    case SymbolKind.Class => "class"
    case SymbolKind.Interface => "interface"
    case SymbolKind.Enum => "enum"
    case SymbolKind.Struct => "record"
    case SymbolKind.Method => "method"
    case SymbolKind.Field => "field"
    case SymbolKind.Variable => "variable"
    case _ => "symbol"
  }

  def signatureHelp(lineText: String, character: Int, definitions: java.util.List[SymbolDefinition]): SignatureHelp = {
    val methodDefs = definitions.asScala.toSeq.filter(d => d.kind == SymbolKind.Method && d.signature.nonEmpty)
    if (methodDefs.isEmpty) null
    else {
      val signatures = methodDefs.map { d =>
        val sigInfo = new SignatureInformation(d.signature)
        sigInfo.setParameters(countParameters(d.signature).map(p => new ParameterInformation(p)).asJava)
        sigInfo
      }
      val help = new SignatureHelp()
      help.setSignatures(signatures.asJava)
      help.setActiveSignature(0)
      help.setActiveParameter(activeParameter(lineText, character))
      help
    }
  }

  def methodNameBefore(line: String, char: Int): String = {
    var parenDepth = 0
    var i = math.min(char, line.length) - 1
    while (i >= 0) {
      val c = line(i)
      if (c == ')') parenDepth += 1
      else if (c == '(') {
        if (parenDepth == 0) {
          // Find the identifier immediately before '('
          var j = i - 1
          while (j >= 0 && line(j).isWhitespace) j -= 1
          var start = j
          while (start >= 0 && (line(start).isLetterOrDigit || line(start) == '_')) start -= 1
          return line.substring(start + 1, j + 1).trim
        } else {
          parenDepth -= 1
        }
      }
      i -= 1
    }
    ""
  }

  private def countParameters(signature: String): Seq[String] = {
    val parenIdx = signature.indexOf('(')
    if (parenIdx < 0) return Seq.empty
    val closeIdx = signature.indexOf(')', parenIdx)
    if (closeIdx < 0) return Seq.empty
    val params = signature.substring(parenIdx + 1, closeIdx).trim
    if (params.isEmpty) Seq.empty
    else params.split(',').map(_.trim).toSeq
  }

  private def activeParameter(line: String, char: Int): Integer = {
    var depth = 0
    var count = 0
    var i = math.min(char, line.length) - 1
    while (i >= 0) {
      val c = line(i)
      if (c == ')') depth += 1
      else if (c == '(') {
        if (depth == 0) return count
        else depth -= 1
      } else if (c == ',' && depth == 0) {
        count += 1
      }
      i -= 1
    }
    count
  }

  def documentSymbols(content: String): java.util.List[DocumentSymbol] = {
    val symbols = new java.util.ArrayList[DocumentSymbol]()
    val classPattern = """(?:abstract\s+)?(?:sealed\s+)?(?:final\s+)?class\s+(\w+)""".r
    val interfacePattern = """interface\s+(\w+)""".r
    val enumPattern = """enum\s+(\w+)""".r
    val recordPattern = """record\s+(\w+)""".r
    val methodPattern = """def\s+(\w+)\s*[\[(]""".r
    val fieldPattern = """(?:static\s+)?(?:val|var)\s+(\w+)\s*:""".r

    val lines = content.split("\n")
    lines.zipWithIndex.foreach { case (line, lineNum) =>
      classPattern.findFirstMatchIn(line).foreach { m =>
        symbols.add(createSymbol(m.group(1), SymbolKind.Class, lineNum, m.start(1), m.end(1)))
      }
      interfacePattern.findFirstMatchIn(line).foreach { m =>
        symbols.add(createSymbol(m.group(1), SymbolKind.Interface, lineNum, m.start(1), m.end(1)))
      }
      enumPattern.findFirstMatchIn(line).foreach { m =>
        symbols.add(createSymbol(m.group(1), SymbolKind.Enum, lineNum, m.start(1), m.end(1)))
      }
      recordPattern.findFirstMatchIn(line).foreach { m =>
        symbols.add(createSymbol(m.group(1), SymbolKind.Struct, lineNum, m.start(1), m.end(1)))
      }
      methodPattern.findFirstMatchIn(line).foreach { m =>
        symbols.add(createSymbol(m.group(1), SymbolKind.Method, lineNum, m.start(1), m.end(1)))
      }
      // Class-level fields only (heuristic: 2-space indentation inside a class)
      if (line.matches("""^\s{2,3}(?:static\s+)?(?:val|var)\s+.*""")) {
        fieldPattern.findFirstMatchIn(line).foreach { m =>
          symbols.add(createSymbol(m.group(1), SymbolKind.Field, lineNum, m.start(1), m.end(1)))
        }
      }
    }
    symbols
  }

  def renameEdits(content: String, line: Int, character: Int, newName: String): java.util.List[TextEdit] = {
    val word = extractWordAt(lineAt(content, line), character)
    val mask = SourceRegions.standInCodeMask(content)
    val lineStarts = lineStartOffsets(content)

    // Refuse when the cursor is on a comment or a literal rather than on a name.
    val cursorOffset = offsetOf(lineStarts, line, character)
    if (word.isEmpty || !SourceRegions.isCode(mask, cursorOffset)) null
    else {
      val edits = new java.util.ArrayList[TextEdit]()
      val lines = content.split("\n")
      val wordPattern = ("""(?<![A-Za-z0-9_])""" + java.util.regex.Pattern.quote(word) + """(?![A-Za-z0-9_])""").r
      lines.zipWithIndex.foreach { case (lineText, lineNum) =>
        wordPattern.findAllMatchIn(lineText).foreach { m =>
          if (SourceRegions.isCode(mask, offsetOf(lineStarts, lineNum, m.start)))
            edits.add(new TextEdit(new Range(new Position(lineNum, m.start), new Position(lineNum, m.end)), newName))
        }
      }
      if (edits.isEmpty) null else edits
    }
  }

  /** Byte-free offset of the first character of each line. */
  private def lineStartOffsets(content: String): Array[Int] = {
    val starts = scala.collection.mutable.ArrayBuffer(0)
    var i = 0
    while (i < content.length) {
      if (content.charAt(i) == '\n') starts += (i + 1)
      i += 1
    }
    starts.toArray
  }

  private def offsetOf(lineStarts: Array[Int], line: Int, character: Int): Int =
    if (line < 0 || line >= lineStarts.length) -1 else lineStarts(line) + character

  private def extractWordAt(line: String, char: Int): String = {
    if (char < 0 || char >= line.length) ""
    else if (!line(char).isLetterOrDigit && line(char) != '_') ""
    else {
      var start = char
      while (start > 0 && (line(start - 1).isLetterOrDigit || line(start - 1) == '_')) start -= 1
      var end = char
      while (end < line.length && (line(end).isLetterOrDigit || line(end) == '_')) end += 1
      line.substring(start, end)
    }
  }

  private def createSymbol(name: String, kind: SymbolKind, line: Int, startChar: Int, endChar: Int): DocumentSymbol = {
    val range = new Range(new Position(line, startChar), new Position(line, endChar))
    new DocumentSymbol(name, kind, range, range)
  }

  def definitions(uri: String, content: String): java.util.List[SymbolDefinition] = {
    val out = new java.util.ArrayList[SymbolDefinition]()
    val lines = content.split("\n")

    val classPattern = """(?:abstract\s+)?(?:sealed\s+)?(?:final\s+)?class\s+(\w+)""".r
    val interfacePattern = """interface\s+(\w+)""".r
    val enumPattern = """enum\s+(\w+)""".r
    val recordPattern = """record\s+(\w+)""".r
    val methodPattern = """def\s+(\w+)\s*[\[(]""".r
    val fieldPattern = """(?:static\s+)?(?:val|var)\s+(\w+)\s*:""".r
    val argumentPattern = """def\s+\w+\s*\(\s*([^)]+)\)""".r
    val localVarPattern = """^\s*(?:val|var)\s+(\w+)\s*:""".r

    lines.zipWithIndex.foreach { case (line, lineNum) =>
      val trimmedLine = line.trim
      classPattern.findAllMatchIn(line).foreach { m =>
        out.add(SymbolDefinition(m.group(1), SymbolKind.Class, uri, lineNum, m.start(1), m.end(1), trimmedLine))
      }
      interfacePattern.findAllMatchIn(line).foreach { m =>
        out.add(SymbolDefinition(m.group(1), SymbolKind.Interface, uri, lineNum, m.start(1), m.end(1), trimmedLine))
      }
      enumPattern.findAllMatchIn(line).foreach { m =>
        out.add(SymbolDefinition(m.group(1), SymbolKind.Enum, uri, lineNum, m.start(1), m.end(1), trimmedLine))
      }
      recordPattern.findAllMatchIn(line).foreach { m =>
        out.add(SymbolDefinition(m.group(1), SymbolKind.Struct, uri, lineNum, m.start(1), m.end(1), trimmedLine))
      }
      methodPattern.findAllMatchIn(line).foreach { m =>
        out.add(SymbolDefinition(m.group(1), SymbolKind.Method, uri, lineNum, m.start(1), m.end(1), trimmedLine, trimmedLine))
      }
      // Field definitions (heuristic: 2-3 spaces of indentation)
      if (line.matches("""^\s{2,3}(?:static\s+)?(?:val|var)\s+.*""")) {
        fieldPattern.findAllMatchIn(line).foreach { m =>
          out.add(SymbolDefinition(m.group(1), SymbolKind.Field, uri, lineNum, m.start(1), m.end(1), trimmedLine))
        }
      }
      // Local variable definitions (inside methods - more indentation)
      if (line.matches("""^\s{4,}(?:val|var)\s+.*""")) {
        localVarPattern.findAllMatchIn(line).foreach { m =>
          out.add(SymbolDefinition(m.group(1), SymbolKind.Variable, uri, lineNum, m.start(1), m.end(1), trimmedLine))
        }
      }
      // Method arguments: name: Type
      argumentPattern.findAllMatchIn(line).foreach { m =>
        val argPattern = """(\w+)\s*:""".r
        argPattern.findAllMatchIn(m.group(1)).foreach { argMatch =>
          val argStart = m.start(1) + argMatch.start(1)
          val argEnd = m.start(1) + argMatch.end(1)
          out.add(SymbolDefinition(argMatch.group(1), SymbolKind.Variable, uri, lineNum, argStart, argEnd, trimmedLine))
        }
      }
    }
    out
  }

  def directiveErrorDiagnostic(content: String, errorLine: Int, errorColumn: Int, message: String): Diagnostic = {
    val line = Math.max(0, errorLine - 1)
    val lineText = lineAt(content, line).stripSuffix("\r")
    val start = Math.min(Math.max(0, errorColumn - 1), lineText.length)
    val diagnostic = new Diagnostic()
    diagnostic.setRange(new Range(new Position(line, start), new Position(line, Math.max(start, lineText.length))))
    diagnostic.setSeverity(DiagnosticSeverity.Error)
    diagnostic.setSource("onion")
    diagnostic.setMessage(message)
    diagnostic
  }

  def directiveBlockDiagnostic(
    content: String,
    lines: java.util.List[Integer],
    severity: DiagnosticSeverity,
    message: String
  ): Diagnostic = {
    val first = Math.max(0, (if (lines.isEmpty) 1 else lines.get(0).intValue) - 1)
    val last = Math.max(first, (if (lines.isEmpty) 1 else lines.get(lines.size - 1).intValue) - 1)
    val firstText = lineAt(content, first).stripSuffix("\r")
    val diagnostic = new Diagnostic()
    diagnostic.setRange(new Range(
      new Position(first, firstText.length - firstText.stripLeading().length),
      new Position(last, lineAt(content, last).stripSuffix("\r").length)))
    diagnostic.setSeverity(severity)
    diagnostic.setSource("onion")
    diagnostic.setMessage(message)
    diagnostic
  }

  def projectPendingDiagnostic(): Diagnostic = {
    val diagnostic = new Diagnostic()
    diagnostic.setRange(new Range(new Position(0, 0), new Position(0, 0)))
    diagnostic.setSeverity(DiagnosticSeverity.Information)
    diagnostic.setSource("onion")
    diagnostic.setMessage(
      "Resolving the project's dependencies; this file is checked once they are on the classpath")
    diagnostic
  }

  def errorDiagnostic(error: CompileError, content: String): Diagnostic = {
    val diagnostic = new Diagnostic()
    diagnostic.setRange(locationToRange(error.location, content))
    diagnostic.setSeverity(DiagnosticSeverity.Error)
    diagnostic.setSource("onion")
    error.errorCode.foreach(diagnostic.setCode(_))
    diagnostic.setMessage(error.message)
    diagnostic
  }

  def warningDiagnostic(warning: CompileWarning, content: String): Diagnostic = {
    // A library jar's effect-table warning (W0017/W0018) is located in that jar's table,
    // not in this document: pin it to the top and say where it really is.
    val elsewhere = LspAnalysis.isLibraryTableWarning(warning)
    val range =
      if (elsewhere) new Range(new Position(0, 0), new Position(0, 0))
      else locationToRange(warning.location, content)
    val diagnostic = new Diagnostic()
    diagnostic.setRange(range)
    diagnostic.setSeverity(DiagnosticSeverity.Warning)
    diagnostic.setSource("onion")
    diagnostic.setCode(warning.category.code)
    diagnostic.setMessage(
      if (elsewhere) s"${warning.sourceFile}:${Option(warning.location).map(_.line).getOrElse(0)}: ${warning.message}"
      else warning.message)
    diagnostic
  }

  def internalErrorDiagnostic(error: Throwable): Diagnostic = {
    val diagnostic = new Diagnostic()
    diagnostic.setRange(new Range(new Position(0, 0), new Position(0, 0)))
    diagnostic.setSeverity(DiagnosticSeverity.Error)
    diagnostic.setSource("onion")
    diagnostic.setMessage(s"Internal compiler error: ${error.getClass.getSimpleName}: ${error.getMessage}")
    diagnostic
  }

  def locationToRange(location: onion.compiler.Location, content: String): Range = {
    val line = if (location != null) Math.max(0, location.line - 1) else 0
    val lineText = lineAt(content, line)
    // `location.column` is 1-based and TAB-EXPANDED (JavaCC SimpleCharStream,
    // tabSize 8); convert it to a 0-based character index into `lineText` so
    // diagnostics land on the right token on tab-indented lines (issue #293).
    val column = if (location != null) charColumnFromExpanded(lineText, location.column) else 0
    // Prefer the extent the parser recorded; scanning outward for identifier characters
    // is only a fallback for a location without a span (issue #347).
    val (start, end) = spanRange(location, lineText) match {
      case Some(range) => range
      case None        => tokenRangeAt(lineText, column)
    }
    new Range(new Position(line, start), new Position(line, end))
  }

  /** The parser-recorded extent as 0-based character indices, when it has one on this line. */
  private def spanRange(location: onion.compiler.Location, lineText: String): Option[(Int, Int)] =
    if (location == null || !location.hasSpan || !location.endLine.contains(location.line)) None
    else {
      val start = charColumnFromExpanded(lineText, location.column)
      // endColumn is inclusive; an LSP range end is exclusive.
      val end = charColumnFromExpanded(lineText, location.endColumn.get + 1)
      if (end > start) Some((start, end)) else None
    }

  /** Maps a 1-based tab-expanded column (tabSize 8) to a 0-based character index. */
  private def charColumnFromExpanded(lineText: String, expandedColumn1Based: Int): Int = {
    val target = Math.max(0, expandedColumn1Based - 1)
    var expanded = 0
    var charIdx = 0
    while (charIdx < lineText.length && expanded < target) {
      if (lineText.charAt(charIdx) == '\t') expanded += 8 - (expanded % 8) else expanded += 1
      charIdx += 1
    }
    charIdx
  }

  private def tokenRangeAt(line: String, column: Int): (Int, Int) = {
    if (line.isEmpty || column < 0 || column >= line.length) return (column, column)
    var start = column
    while (start > 0 && isIdentifierPart(line(start - 1))) start -= 1
    var end = column
    while (end < line.length && isIdentifierPart(line(end))) end += 1
    if (start == end) {
      // No identifier at the position; highlight a single non-whitespace character.
      if (line(column).isWhitespace) (column, column)
      else (column, column + 1)
    } else (start, end)
  }

  private def isIdentifierPart(c: Char): Boolean =
    c.isLetterOrDigit || c == '_' || c == ':' || c == '.'

  def lineAt(content: String, lineNum: Int): String = {
    val lines = content.split("\n", -1)
    if (lineNum >= 0 && lineNum < lines.length) lines(lineNum) else ""
  }

  private def getWordBeforeCursor(line: String, column: Int): String = {
    if (column <= 0 || column > line.length) return ""
    val before = line.substring(0, column)
    """[\w:]+$""".r.findFirstIn(before).getOrElse("")
  }

  def wordAt(line: String, column: Int): String = {
    if (line.isEmpty || column < 0 || column >= line.length) return ""
    var start = column
    var end = column
    while (start > 0 && (line(start - 1).isLetterOrDigit || line(start - 1) == '_')) start -= 1
    while (end < line.length && (line(end).isLetterOrDigit || line(end) == '_')) end += 1
    if (start < end) line.substring(start, end) else ""
  }

  def hoverText(word: String, definition: SymbolDefinition): String = {
    if (keywords.contains(word)) {
      s"**Keyword**: `$word`\n\n${getKeywordDescription(word)}"
    } else if (builtinTypes.contains(word)) {
      s"**Type**: `$word`\n\n${getTypeDescription(word)}"
    } else if (stdLibClasses.contains(word)) {
      s"**Module**: `$word`\n\n${getModuleDescription(word)}"
    } else if (definition != null) {
      val line = if (definition.lineContent.nonEmpty) s"\n\n```onion\n${definition.lineContent}\n```" else ""
      s"**${symbolKindName(definition.kind)}**: `${definition.name}`$line"
    } else null
  }

  private def symbolKindName(kind: SymbolKind): String = kind match {
    case SymbolKind.Class => "Class"
    case SymbolKind.Interface => "Interface"
    case SymbolKind.Enum => "Enum"
    case SymbolKind.Struct => "Record"
    case SymbolKind.Method => "Method"
    case SymbolKind.Field => "Field"
    case SymbolKind.Variable => "Variable"
    case _ => "Symbol"
  }

  private def getKeywordDescription(keyword: String): String = keyword match {
    case "class" => "Declares a class type."
    case "interface" => "Declares an interface type."
    case "abstract" => "Marks a class or method as abstract."
    case "final" => "Prevents inheritance or overriding."
    case "static" => "Declares a static member."
    case "def" => "Declares a method or function."
    case "var" => "Declares a mutable variable."
    case "val" => "Declares an immutable variable."
    case "if" => "Conditional branching."
    case "else" => "Alternative branch in conditional."
    case "while" => "Loop construct."
    case "for" => "For loop construct."
    case "return" => "Returns a value from a method."
    case "new" => "Creates a new instance."
    case "enum" => "Declares an enumeration type."
    case "record" => "Declares a record type."
    case "sealed" => "Restricts subclassing."
    case "select" => "Pattern matching expression."
    case _ => "Onion language keyword."
  }

  private def getTypeDescription(typeName: String): String = typeName match {
    case "Int" => "32-bit signed integer."
    case "Long" => "64-bit signed integer."
    case "Short" => "16-bit signed integer."
    case "Byte" => "8-bit signed integer."
    case "Float" => "32-bit floating point."
    case "Double" => "64-bit floating point."
    case "Boolean" => "True or false value."
    case "Char" => "16-bit Unicode character."
    case "String" => "Immutable sequence of characters."
    case "Unit" => "No meaningful value (like void)."
    case "Option" => "Optional value: Some(value) or None."
    case "Result" => "Success or error: Ok(value) or Err(error)."
    case _ => "Built-in type."
  }

  private def getModuleDescription(module: String): String = module match {
    case "IO" => "Input/output operations.\n- `IO::println(msg)` - Print with newline\n- `IO::print(msg)` - Print without newline\n- `IO::readLine()` - Read line from stdin"
    case "Strings" => "String manipulation utilities."
    case "Files" => "File system operations."
    case "DateTime" => "Date and time utilities."
    case "Http" => "HTTP client operations."
    case "Json" => "JSON parsing and serialization."
    case "Regex" => "Regular expression operations."
    case "Math" => "Mathematical functions."
    case _ => "Standard library module."
  }
}
