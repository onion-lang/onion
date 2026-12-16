package onion.compiler.parser

private[compiler] final case class SyntaxHint(
  messageKey: String,
  arguments: Seq[String] = Seq.empty
)

/**
 * Classifies common foreign-syntax mistakes without parser or locale state.
 *
 * Rule order is observable: several specific mistakes also match a broader
 * fallback. Keep the priority cases covered by SyntaxHintClassifierSpec before
 * their broader neighbors when adding a rule.
 */
private[compiler] object SyntaxHintClassifier {
  private val ParenthesizedTrailingLambdaHead = """\A\{\s*\(([^()]*)\)\s*->""".r
  private val OldArrowTrailingLambdaHead = """\A\{\s*(?:\(?[^(){}=]*\)?)\s*=>""".r
  // Text just before the offending `(` ends in `)`: a second call suffix after a call.
  private val CallResultCall = """\)\s*\z""".r
  // The keywords that open a declaration header (`def f(a: Int)(`, `case A(x: Int)(`).
  private val DeclarationKeyword = """\b(def|case|class|record|enum|tool|interface|extension|trait)\b""".r
  private val NotOperatorCondition = """^\s*(?:if|while|else\s+if)\s+not\b""".r
  private val TypeofCondition =
    """^\s*(?:if|while|else\s+if)\s+typeof\s+([A-Za-z_][\w.]*)""".r
  private val PythonStyleColonBlockHeader =
    """^\s*(if|while|else\s+if)\s+(.+?):\s*$""".r
  // A Python-style `class Foo:` (or `class Foo(x: Int):`) header, where the colon
  // terminates the whole line -- unlike the old `class Foo: Bar` extends-colon
  // mistake below, where a superclass name follows the colon on the same line.
  private val PythonStyleColonBlockClassHeader =
    """^\s*class\s+(.+?):\s*$""".r
  private val LeadingLetDeclaration = """^\s*let\s+[A-Za-z_]\w*\b""".r
  // A C++/C#-style `auto x = expr;` type-inferred declaration -- `auto` isn't
  // a reserved word, so it parses as a bare identifier and the rest reads as
  // a stray second statement, same failure mode as LeadingLetDeclaration above.
  private val LeadingAutoDeclaration = """^\s*auto\s+[A-Za-z_]\w*\s*=""".r
  private val RustStyleMutDeclaration =
    """^\s*(val|var)\s+mut\s+([A-Za-z_]\w*)""".r
  private val IfWhileLetBinding =
    """^\s*(if|while)\s+let\s+(?:[A-Za-z_]\w*\s*\(\s*([A-Za-z_]\w*)\s*\)|([A-Za-z_]\w*))\s*=\s*(.+?)\s*\{?\s*$""".r
  private val GuardLetElseBinding =
    """^\s*guard\s+let\s+(?:[A-Za-z_]\w*\s*\(\s*([A-Za-z_]\w*)\s*\)|([A-Za-z_]\w*))\s*=\s*(.+?)\s*else\b.*$""".r
  // A Swift-style bare `guard <condition> else { ... }` early exit, with no
  // `let` binding -- tried only after GuardLetElseBinding above, so a `let`
  // form is never misread as a plain condition.
  private val GuardElseBinding =
    """^\s*guard\s+(.+?)\s*else\b.*$""".r
  private val GoStyleShortVarDecl =
    """^\s*([A-Za-z_]\w*)\s*:=\s*(.+?)\s*$""".r
  private val UsingResourceStatement =
    """^\s*using\s+([A-Za-z_]\w*)\s*=\s*(.+?)\s*\{?\s*$""".r
  private val CSharpStyleUsingImport =
    """^\s*using\s+([A-Za-z_]\w*(?:\.[A-Za-z_]\w*)*)\s*;\s*$""".r
  // A Java/Kotlin/C#/Go-style `package foo.bar;` (or bare Go `package main`) source-file
  // header -- `package` isn't a reserved word, so it parses as a bare identifier and the
  // dotted path (or the next token) reads as a stray second statement, same failure mode
  // as CSharpStyleUsingImport above. Onion's own file-header declaration is `module`.
  private val PackageDeclaration =
    """^\s*package\s+([A-Za-z_]\w*(?:\.[A-Za-z_]\w*)*)\s*;?\s*$""".r
  private val PythonStyleFromImport =
    """^\s*from\s+([A-Za-z_][\w.]*)\s+import\s+(.+?)\s*;?\s*$""".r
  private val DataClassDeclaration =
    """^\s*data\s+class\s+([A-Za-z_]\w*)\s*\(([^)]*)\)""".r
  // A Scala-style `case class Point(x: Int, y: Int)` declaration -- unlike `data`
  // above, `case` IS an Onion reserved word (used by `select` patterns), so this
  // fails immediately at the `case` token itself rather than parsing as a bare
  // identifier followed by a stray `class`.
  private val CaseClassDeclaration =
    """^\s*case\s+class\s+([A-Za-z_]\w*)\s*\(([^)]*)\)""".r
  // A Python-style `lambda x: expr` (or `lambda x, y: expr`) expression --
  // `lambda` isn't a reserved word, so it parses as a bare identifier and the
  // rest reads as a stray second statement with nothing connecting it back to
  // the actual mistake. The `\s+` before the parameter list requires at least
  // one space, which a real Onion identifier named `lambda` followed by its
  // own type annotation (`lambda: Int`, no space before the colon) never has,
  // so this can't misfire on that.
  private val PythonStyleLambdaExpression =
    """\blambda\s+([A-Za-z_]\w*(?:\s*,\s*[A-Za-z_]\w*)*)\s*:\s*(.+?)\s*$""".r
  private val RustStyleStructDeclaration =
    """^\s*struct\s+([A-Za-z_]\w*)\b""".r
  private val KotlinScalaStyleObjectDeclaration =
    """^\s*object\s+([A-Za-z_]\w*)\b""".r
  // A Kotlin-style `companion object { ... }` nested inside a class body -- unlike
  // the top-level singleton `object` above, `companion` isn't a reserved word either,
  // so it parses as a bare identifier statement with `object` reading as a stray
  // second token, same failure mode as the other bare-leading-keyword mistakes here.
  private val CompanionObjectDeclaration =
    """^\s*companion\s+object\b""".r
  private val ValVarParamPrefix = """^(?:val|var)\s+""".r
  private val FunDeclaration = """\b(?:fun|func|fn|function)\s+[A-Za-z_]\w*\s*\(""".r
  private val FunExtensionDeclaration =
    """\b(?:fun|func|fn|function)\s+([A-Za-z_]\w*)\.([A-Za-z_]\w*)\s*\(""".r
  private val ParenthesizedCatchClause = """\bcatch\s*\(""".r
  private val CStyleForLoop = """^\s*for\s*\(""".r
  private val ForEachDestructureMistake =
    """^\s*for\s*\(?\s*([A-Za-z_]\w*(?:\s*,\s*[A-Za-z_]\w*)+)\s*\)?\s*in\s+([^{]+?)\s*\{?\s*$""".r
  // The whole `for (vars in coll)` clause wrapped in one outer paren pair: unlike
  // ForEachDestructureMistake's optional parens around the vars alone, the closing
  // paren here belongs to the wrapper, not to the collection expression, so it must
  // be matched explicitly -- otherwise it leaks into the captured collection text
  // (e.g. "entries)" instead of "entries").
  private val ForEachDestructureWrappedMistake =
    """^\s*for\s*\(\s*([A-Za-z_]\w*(?:\s*,\s*[A-Za-z_]\w*)+)\s*in\s+([^{]+?)\)\s*\{?\s*$""".r
  private val JavaStyleEnhancedForLoop =
    """^\s*for\s*\(\s*(?:final\s+)?([A-Za-z_][\w.\[\],\s]*\??)\s+([A-Za-z_]\w*)\s*:\s*(.+?)\s*\)\s*\{?\s*$""".r
  // A JavaScript/TypeScript-style `for (const x of arr)` (or `let`/`var`, or no
  // declarator at all) -- unlike JavaStyleEnhancedForLoop's `Type name : expr` shape,
  // `of` isn't followed by a colon, so it never collides with that rule, but it still
  // matches the generic CStyleForLoop fallback below (which assumes the C-style
  // three-clause counting loop and would suggest adding semicolons that don't belong
  // here), so this must be tried first.
  private val JsStyleForOfLoop =
    """^\s*for\s*\(\s*(?:const|let|var)?\s*([A-Za-z_]\w*)\s+of\s+(.+?)\s*\)\s*\{?\s*$""".r
  private val ForeachParenMistake = """\bforeach\s*\(""".r
  private val JavaStyleImport = """^\s*import\s+(?!\{)\S""".r
  private val JavaStyleImportAlias =
    """^\s*([A-Za-z_$][\w$]*)\s*=\s*([A-Za-z_$][\w$]*(?:\.[A-Za-z_$][\w$]*)*(?:\.\*)?)\s*;?\s*$""".r
  private val JavaStyleConstructor =
    """^\s*(?:public|private|protected)?\s*[A-Z][A-Za-z0-9_]*\s*\(""".r
  // A Java/Kotlin-style `this(...)` / `super(...)` call as a statement in a constructor
  // body: `this`/`super` parse as the start of a member access, so the error lands on `(`.
  private val ConstructorDelegationCall = """(?:^|[{;])\s*(this|super)\s*$""".r
  private val JsStyleConstructorDeclaration = """^\s*constructor\s*\(""".r
  private val JavaStyleMethodDeclaration =
    """^\s*(?:public|private|protected)?\s*(?!public\b|private\b|protected\b|def\b)[A-Za-z_]\w*\s+[A-Za-z_]\w*\s*\(""".r
  // A Java/Kotlin/C#-style access modifier written directly before `def`, e.g.
  // `private def foo(): Int { ... }`. Onion's `public`/`private`/`protected` are
  // section labels (`public:` on its own line), never per-member prefixes, so each
  // parses as the start of an access-section header, and the grammar then wants
  // that header's `:` right where `def` sits. JavaStyleMethodDeclaration above
  // deliberately excludes this `modifier def` shape (its own `(?!...|def\b)`
  // lookahead), since a declaration with `def` is never the Java-style "Type
  // name(...)" mistake it catches -- so this is the one case it never reaches.
  private val ModifierBeforeDefDeclaration =
    """^\s*(public|private|protected)\s+def\s+([A-Za-z_]\w*)""".r
  private val MissingParameterType =
    """\bdef\s+[A-Za-z_]\w*(?:\[[^\]]*\])?\s*\(\s*(?:(?:val|var)\s+)?([A-Za-z_]\w*)\s*[,)]""".r
  private val JavaStyleFieldDeclaration =
    """^\s*(?:public|private|protected)?\s*([A-Z][A-Za-z0-9_]*(?:\[[^\]]*\])?\??)\s+([A-Za-z_]\w*)\s*(?:=|;|$)""".r
  // `final` is itself a valid Onion modifier (for classes/methods, via `modifiers()`
  // in the grammar), so this must require a capitalized type name right after it --
  // that shape never appears for a legitimate `final class ...`/`final def ...`/
  // `final override ...` (all lowercase keywords), only for the Java mistake of a
  // `final`-qualified local variable, which Onion has no grammar production for at all.
  private val JavaStyleFinalLocalDeclaration =
    """^\s*final\s+([A-Z][A-Za-z0-9_]*(?:\[[^\]]*\])?\??)\s+([A-Za-z_]\w*)\s*(?:=|;|$)""".r
  private val JavaStyleTypeCase =
    """^\s*case\s+[a-z_]\w*\s*:\s*[A-Z][\w.\[\]]*\??\s*:""".r
  private val JavaStyleGenericAngleBrackets =
    """\b([A-Z][A-Za-z0-9_]*)<([A-Za-z_][\w\s,\[\]?]*)>""".r
  // A Java-style generic constructor call, e.g. `new ArrayList<String>()` or the
  // empty-diamond `new ArrayList<>()`. Unlike JavaStyleGenericAngleBrackets above
  // (a type-annotation position, where `<` is never valid and is itself the found
  // token), `<` here parses as a valid less-than operator: `new ArrayList` reads as
  // a value, then `<String>` as a comparison chain, so the real syntax error only
  // surfaces later in the line (typically at the trailing `(` or `)`) with no token
  // connecting it back to the angle brackets. Match on the source line directly,
  // independent of the found token, to still catch it.
  private val JavaStyleGenericConstructorCall =
    """\bnew\s+([A-Za-z_][\w.]*)\s*<\s*([^<>]*?)\s*>\s*\(""".r
  // Kept in sync with typing.NameResolver's own copy via the shared
  // onion.compiler.PrimitiveTypeNames -- see its doc comment.
  private val PrimitiveTypeNames = onion.compiler.PrimitiveTypeNames.all.toSet
  private val DotAfterPrimitiveTypeName = """\A[A-Za-z]+\s*\.\s*([A-Za-z_]\w*)""".r
  private val JavaStyleRecordBody =
    """^\s*record\s+([A-Za-z_]\w*)(?:\[[^\]]*\])?\s*\{""".r
  // Java's anonymous class, `new Runnable { ... }` or `new Comparator[String]() { ... }`:
  // the constructor call parses, then its `{` cannot follow. Matched on the text before
  // that `{`, so a `new T()` earlier in a line that later opens a block never fires.
  // The brackets match balanced (two levels of nesting), never across `]...[`, and must
  // hold type arguments, not an array size: `new Int[3] {` is not an anonymous class.
  private val AnonymousClassBody =
    """\bnew\s+([A-Za-z_][\w.]*)(\[(?:[^\[\]]|\[(?:[^\[\]]|\[[^\[\]]*\])*\])*\])?\s*(?:\([^()]*\))?\s*$""".r
  // One type argument: a (qualified) type name whose last segment is capitalized, with
  // optional type arguments and `?`, or a function type. `3`, `n`, `n + 1` are sizes.
  private val TypeArgument = """(?:[A-Za-z_]\w*\.)*[A-Z]\w*(?:\[.*\])?\??|.*->.*""".r

  private def anonymousClassType(textBeforeBrace: String): Option[String] =
    AnonymousClassBody.findFirstMatchIn(textBeforeBrace).collect {
      case m if m.group(2) == null => m.group(1)
      // A primitive takes no type arguments: `new Int[MAX] {` is an array whatever the size.
      case m if !PrimitiveTypeNames.contains(m.group(1)) && isTypeArguments(m.group(2).drop(1).dropRight(1)) =>
        m.group(1) + m.group(2)
    }

  private def isTypeArguments(inside: String): Boolean = {
    val parts = topLevelCommaSplit(inside).map(_.trim)
    parts.nonEmpty && parts.forall(part => TypeArgument.matches(part))
  }

  private def topLevelCommaSplit(text: String): List[String] = {
    val parts = List.newBuilder[String]
    var depth = 0
    var start = 0
    for (i <- text.indices) text(i) match {
      case '[' | '(' => depth += 1
      case ']' | ')' => depth -= 1
      case ',' if depth == 0 =>
        parts += text.substring(start, i)
        start = i + 1
      case _ =>
    }
    parts += text.substring(start)
    parts.result()
  }
  private val JavaStyleTryResource =
    """\btry\s*\(\s*([A-Z][A-Za-z0-9_]*(?:\[[^\]]*\])?\??)\s+([A-Za-z_]\w*)\s*=""".r
  private val JavaStyleImplements =
    """^\s*class\s+([A-Za-z_]\w*)\s*(?:\([^)]*\))?\s*(?:extends\s+[A-Za-z_][\w.\[\]]*(?:\([^)]*\))?\s*)?implements\s+([A-Za-z_][\w.\[\], ]*?)\s*\{?\s*$""".r
  private val JavaStyleAnnotatedMethod =
    """\A@([A-Za-z_]\w*)\s+(?:public|private|protected)?\s*(?!public\b|private\b|protected\b)[A-Za-z_]\w*\s+[A-Za-z_]\w*\s*\(""".r
  // The grammar requires `[modifiers] [annotations] "def"` in that exact order --
  // an annotation must sit immediately before `def`, after any `static`/`final`/...
  // Writing them in the natural Java/Kotlin order (`@Ann static def foo()`) fails
  // right at the annotation with a generic "expecting one of the modifier keywords"
  // error that never mentions annotations at all. Distinct from JavaStyleAnnotatedMethod
  // above, which has no `def` in its shape (a whole Java-style method with no `def`).
  private val ModifierWord = "static|final|override|abstract|synchronized|volatile|internal|sealed"
  private val AnnotationBeforeModifierMethod =
    s"""\\A@([A-Za-z_]\\w*)\\s+((?:$ModifierWord)(?:\\s+(?:$ModifierWord))*)\\s+def\\b""".r
  private val ReservedWords = Set(
    "abstract", "and", "as", "Boolean", "break", "Byte", "case", "catch", "Char", "class",
    "const", "continue", "def", "do", "Double", "else", "enum", "extends", "extension",
    "false", "final", "finally", "Float", "for", "foreach", "forward", "goto", "if",
    "import", "instance", "interface", "internal", "Int", "is", "Long", "module", "new",
    "null", "or", "override", "private", "protected", "public", "record", "return",
    "select", "self", "Short", "static", "super", "sealed", "synchronized", "this", "throw",
    "throws", "trait", "true", "try", "type", "Unit", "val", "var", "void", "volatile",
    "when", "while", "yield"
  )
  // `yield expr` past the start of its line (`def f(): Int { yield 1 }`,
  // `{ x -> yield x }`), which ControlFlowSyntaxHints' line-anchored rule misses.
  // `context` starts at `yield`. A line end, or a following `=`, `:`, `->`, `{`, `.`,
  // closing token or infix operator (`val r = yield`, `val yield = 1`,
  // `{ yield -> yield * 2 }`, `1 + yield + 2`, `if yield {`) means `yield` was meant
  // as a name, which the reserved-word hint below covers; `yield -1` (no space after
  // `-`) is still an expression. So is a following keyword unless it can start an
  // expression (`yield as String`, `class yield extends`, `case yield when`), and so is
  // a `yield` that a declaration names (`class yield Foo`, `class B[yield ...]`).
  private val YieldExpression =
    """\Ayield[ \t]+(?!->|-\s|!=)[^\s=:)\],;{}.+*/%<>&|?^]""".r
  private val WordAfterYield = """\Ayield[ \t]+([A-Za-z_]\w*)""".r
  private val ExpressionKeywords = Set(
    "Boolean", "Byte", "Char", "do", "Double", "false", "Float", "if", "Int", "Long", "new",
    "null", "select", "self", "Short", "super", "this", "true", "try"
  )
  private val DeclarationBeforeYield =
    """(?:\b(?:class|interface|record|enum|trait|case|def|val|var|foreach)|\w\[)\s*\z""".r
  // A Python/Rust-style receiver parameter, `def greet(self)` or `def greet(self, n: Int)`.
  // Onion has no receiver parameter: `this` is implicit, and `self` is retired (RFC #2788).
  private val SelfReceiverParameter =
    """\bdef\s+\w+\s*(?:\[[^\]]*\])?\s*\(\s*self\s*[,)]""".r
  private val NullableUnionType =
    """:\s*([A-Za-z_][\w.\[\]]*)\s*\|\s*null\b""".r
  private val CStyleCast =
    """\(\s*([A-Z][\w.\[\]]*\??)\s*\)\s*[A-Za-z_$(]""".r
  private val InstanceofExpression =
    """\b([A-Za-z_][\w.]*(?:\([^()]*\))?)\s+instanceof\s+([A-Za-z_][\w.\[\]]*)""".r
  private val PythonStyleReturnArrow =
    """\bdef\s+([A-Za-z_]\w*)\s*(?:\[[^\]]*\])?\s*\([^()]*\)\s*->\s*([A-Za-z_][\w.\[\]?]*)""".r
  private val DanglingReturnTypeColon =
    """\bdef\s+([A-Za-z_]\w*)\s*(?:\[[^\]]*\])?\s*\([^()]*\)\s*:\s*$""".r
  // A Rust-style `name!(...)` macro call (`println!`, `vec!`, `assert_eq!`, ...) --
  // `!` is Onion's prefix logical-not operator, never a postfix one, so this parses
  // the identifier as a complete statement on its own and then hits the trailing `!`
  // where only end-of-statement is expected. Requires the `(` right after `!` so a
  // real (if unusual) `foo ! bar` typo -- not a macro call -- doesn't misfire.
  private val RustStyleMacroCall = """^\s*([A-Za-z_]\w*)!\s*\(""".r
  private val BareAdjacentTokens = """^\s*([A-Za-z_]\w*)\s+\S""".r
  // `context` starts exactly at the found token, so a lone `?` found immediately
  // followed by a second `?` is the two-token spelling of `??` -- distinguish it
  // from the unrelated `cond ? a : b` ternary mistake below, which also matches
  // on a bare `?` but has a differently-shaped fix (`?:`, not `if`/`else`).
  private val NullishCoalescing = """\A\?\?""".r
  // A TypeScript-style optional field/parameter, e.g. `name?: Type`. Onion's Elvis
  // operator `?:` lexes as a single token, so this never reaches the parser as the
  // separate `?` and `:` a TypeScript reader intended -- it reports the whole `?:`
  // as the found token where a plain `:` was expected, a shape that's otherwise
  // impossible to reach (a real Elvis expression is never followed by a bare colon).
  // Onion attaches nullability to the type instead: `name: Type?`.
  private val TypeScriptStyleOptionalAnnotation =
    """\b([A-Za-z_]\w*)\s*\?:\s*([A-Za-z_][\w.\[\]]*)""".r
  // A homogeneous/data-carrying enum's constants need a literal `,` between them --
  // one per line, as every other brace-delimited list in Onion allows, fails right
  // at the next constant's name with nothing but "}" expected (enum_decl's comma-only
  // separator, grammar/JJOnionParser.jj:1991-1999 / OnionParser.scala:1201-1206). The
  // classifier gets no backward-looking context to confirm the previous line really
  // was a constant, so this is scoped as tightly as the parser state allows: nothing
  // but "}" is expected right here, and the found token looks like another constant
  // (a bare identifier immediately followed by `(args)`).
  private val EnumConstantMissingComma =
    """^\s*([A-Za-z_]\w*)\s*\([^()]*\)\s*$""".r
  // An ADT enum's `case Name(fields)` line takes nothing after its field list, so
  // a `{ body }`, `derive!(...)` or `from re"..."` there fails with only "}"
  // expected (RFC #2250). Matched against the text before the error token, so on
  // a `;`-separated line the hint names the case the clause was attached to.
  private val EnumCaseWithClause =
    """(?:^|[;{])\s*case\s+([A-Za-z_]\w*)\s*(?:\(([^;]*)\))?\s*$""".r

  // A record body's clauses end at a newline or a space, so `shape a = json; shape b = ...`
  // fails at the `;`. Anchored to the end of the text before the `;`: a `shape` clause
  // (`shape name = json` / `re"..."`).
  private val RecordClauseBeforeSemicolon =
    """(?:^|[{;\s])(?:shape\s+[A-Za-z_]\w*\s*=\s*(?:re"[^"]*"|[A-Za-z_]\w*))\s*$""".r

  // A statement that starts with the contract keyword `requires` or `ensures` and an operand.
  private val ContractClauseStatement =
    """^\s*(requires|ensures)\s+\S""".r

  def classify(
    found: String,
    expected: String,
    context: String,
    sourceLine: String,
    precedingText: String = "",
    followingText: String = ""
  ): Option[SyntaxHint] = {
    lazy val controlFlowHint = ControlFlowSyntaxHints.classify(found, sourceLine)

    found match {
      case "<:" =>
        hint("error.parsing.hint.old_conforms")
      // A block statement (`while c { ... }`, `if`, `foreach`, `def`) takes no `;`
      // terminator, so `while c { ... }; next()` fails at the `;` with an
      // expected-token list for whatever may start the next declaration. An
      // expression ending in `}` (a trailing lambda, a map literal) does take
      // one and never reaches here.
      case ";" if RecordClauseBeforeSemicolon.findFirstIn(textBefore(context, sourceLine)).isDefined =>
        hint("error.parsing.hint.semicolon_between_record_clauses")
      case ";" if textBefore(context, sourceLine).trim.endsWith("}") =>
        hint("error.parsing.hint.semicolon_after_block")
      // A JS/TS `for (const x of arr)` fails right at `const` itself (`for (`
      // parses as the start of a C-style clause, which never accepts `const`),
      // so the generic const-declaration hint below would otherwise win before
      // the sourceLine-based JsStyleForOfLoop case further down ever runs.
      case "const" if JsStyleForOfLoop.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JsStyleForOfLoop.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.js_style_for_of", matched.group(1), matched.group(2).trim)
      case "const" =>
        hint("error.parsing.hint.js_style_const")
      case "$" =>
        hint("error.parsing.hint.dollar_sigil")
      // `law`/`example` parse only directly inside a record's own body (the
      // `record_body` grammar production). Anywhere else -- a class/enum body,
      // top level, ... -- they are ordinary identifiers that the current
      // declaration-start production doesn't accept, so without this case
      // `law name(...) { ... }` fell through to the unrelated Java-style-method
      // fallback below (it has the same `Type name(...)` shape) and a bare
      // `example { ... }` got no hint at all.
      case "law" | "example" =>
        hint("error.parsing.hint.law_example_outside_record", found)
      // `requires e` / `ensures e` written as a class member (#2605 item 7): both are clauses
      // of a method signature, so the class body's member list fails at the keyword itself.
      // A condition on the object's state is an `invariant`, which a class body does take.
      case "requires" | "ensures" if expected.contains("\"def\"") =>
        hint("error.parsing.hint.contract_clause_in_class_body", found)
      // The same clause as a record or enum member: those bodies hold access sections (and, in
      // a record, `invariant`/`shape`), whose starts are all soft keywords, so the only expected
      // token left is `}`. Methods there live under a section, which the example shows.
      // An interface body expects only `}` there too, but takes no `public:` section and no
      // method body, so the hint is given only once the enclosing body is a record or enum.
      case "requires" | "ensures"
          if expected.trim == "\"}\"" &&
            enclosingTypeKeyword(precedingText + textBefore(context, sourceLine)).exists(k => k == "record" || k == "enum") =>
        hint("error.parsing.hint.contract_clause_in_type_body", found)
      case "instanceof" if InstanceofExpression.findFirstMatchIn(sourceLine).isDefined =>
        val matched = InstanceofExpression.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.instanceof_not_supported", matched.group(1), matched.group(2))
      // A Java/C#/Kotlin-style access modifier written before a type declaration
      // (`public class Foo`, `private record Point(...)`, ...). None of the three
      // words are reserved (they only mean something after `:` inside a class body),
      // so each parses as a bare leading token with the declaration keyword landing
      // in the same "expecting class/record/..." token set this fires from -- keep
      // this ahead of the generic reserved-word-as-identifier case below, which
      // never applies here since a declaration keyword isn't `<ID>`.
      case ("public" | "private" | "protected") if expected.contains("\"class\"") =>
        hint("error.parsing.hint.access_modifier_before_declaration", found)
      // An `extension`/`instance` body is a flat list of `def` members
      // (extension_decl/instance_decl: `([modifiers()] method_decl(mset))*`), unlike a
      // class/record/enum body, which always has an `access_section()` alternative the
      // parser falls back to instead of ever reaching this error. So whenever `expected`
      // lands on exactly `def` for one of these three words, we're inside one of those
      // two flat bodies -- never a class/record/enum, which never fails this way.
      case ("public" | "private" | "protected") if expected.contains("\"def\"") =>
        hint("error.parsing.hint.extension_instance_no_access_section", found)
      case "self" if SelfReceiverParameter.findFirstIn(sourceLine).isDefined =>
        hint("error.parsing.hint.self_receiver_parameter")
      case _ if JavaStyleImplements.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleImplements.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_implements", matched.group(1), matched.group(2).trim)
      case _ if found.startsWith("@") && AnnotationBeforeModifierMethod.findFirstMatchIn(context).isDefined =>
        val matched = AnnotationBeforeModifierMethod.findFirstMatchIn(context).get
        hint("error.parsing.hint.annotation_before_modifier", matched.group(1), matched.group(2).trim)
      case _ if found.startsWith("@") && JavaStyleAnnotatedMethod.findFirstMatchIn(context).isDefined =>
        val matched = JavaStyleAnnotatedMethod.findFirstMatchIn(context).get
        hint("error.parsing.hint.java_style_annotated_method", matched.group(1))
      case ":" if JavaStyleTypeCase.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.case_type_colon")
      case "<" if JavaStyleGenericAngleBrackets.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleGenericAngleBrackets.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_generics", matched.group(1), matched.group(2).trim)
      case _ if JavaStyleGenericConstructorCall.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleGenericConstructorCall.findFirstMatchIn(sourceLine).get
        val className = matched.group(1)
        val typeArgs = matched.group(2).trim
        if (typeArgs.isEmpty)
          hint("error.parsing.hint.java_style_diamond_operator", className)
        else
          hint("error.parsing.hint.java_style_generic_constructor_call", className, typeArgs)
      // A Python-style `class Foo:` header also lands here (the parser wants
      // `extends`/`{` right where the trailing `:` sits), but it's a missing-brace
      // mistake, not the old colon-extends syntax -- keep it ahead of that case.
      case ":" if expected.contains("extends") && PythonStyleColonBlockClassHeader.findFirstMatchIn(sourceLine).isDefined =>
        val matched = PythonStyleColonBlockClassHeader.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.python_style_colon_block", "class", matched.group(1).trim)
      case ":" if expected.contains("extends") =>
        hint("error.parsing.hint.old_extends")
      case "(" if expected.contains("\"this\"") && !expected.contains("<ID>") =>
        hint("error.parsing.hint.old_super_init")
      // `def this(cap: Int): super(16, 0.75f, true)`: the header may only delegate to `this(...)` (#2515).
      case "super" if expected.contains("\"this\"") && !expected.contains("<ID>") =>
        hint("error.parsing.hint.old_super_init")
      case "(" if ConstructorDelegationCall.findFirstMatchIn(textBefore(context, sourceLine)).exists(_.group(1) == "this") =>
        hint("error.parsing.hint.constructor_body_this_call")
      case "(" if ConstructorDelegationCall.findFirstMatchIn(textBefore(context, sourceLine)).exists(_.group(1) == "super") =>
        hint("error.parsing.hint.constructor_body_super_call")
      case "(" if expected.contains("<ID>") && ParenthesizedCatchClause.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.catch_parens")
      // Specific foreach syntax must win over the generic removed `for ... in` form.
      case "in" if ForeachParenMistake.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.foreach_parens")
      case "in" =>
        hint("error.parsing.hint.old_for_in")
      // Keep this family before declarations and the generic missing-block fallback.
      case _ if controlFlowHint.isDefined =>
        controlFlowHint
      case _ if LeadingLetDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.js_style_let")
      case _ if LeadingAutoDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.cpp_style_auto")
      case _ if RustStyleMutDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = RustStyleMutDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.rust_style_mut", matched.group(1), matched.group(2))
      case _ if DataClassDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = DataClassDeclaration.findFirstMatchIn(sourceLine).get
        val params = matched.group(2).split(",").map { p =>
          ValVarParamPrefix.replaceFirstIn(p.trim, "")
        }.mkString(", ")
        hint("error.parsing.hint.data_class_declaration", matched.group(1), params)
      case "case" if CaseClassDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = CaseClassDeclaration.findFirstMatchIn(sourceLine).get
        val params = matched.group(2).split(",").map { p =>
          ValVarParamPrefix.replaceFirstIn(p.trim, "")
        }.mkString(", ")
        hint("error.parsing.hint.case_class_declaration", matched.group(1), params)
      case _ if PythonStyleLambdaExpression.findFirstMatchIn(sourceLine).isDefined =>
        val matched = PythonStyleLambdaExpression.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.python_style_lambda", matched.group(1).trim, matched.group(2).trim)
      case _ if RustStyleStructDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = RustStyleStructDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.struct_declaration", matched.group(1))
      case _ if KotlinScalaStyleObjectDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = KotlinScalaStyleObjectDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.object_declaration", matched.group(1))
      case _ if CompanionObjectDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.companion_object_declaration")
      case _ if GoStyleShortVarDecl.findFirstMatchIn(sourceLine).isDefined =>
        val matched = GoStyleShortVarDecl.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.go_style_short_var_decl", matched.group(1), matched.group(2).trim)
      case _ if UsingResourceStatement.findFirstMatchIn(sourceLine).isDefined =>
        val matched = UsingResourceStatement.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.using_resource_statement", matched.group(1), matched.group(2).trim)
      case _ if CSharpStyleUsingImport.findFirstMatchIn(sourceLine).isDefined =>
        val matched = CSharpStyleUsingImport.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.csharp_style_using_import", matched.group(1))
      case _ if PackageDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = PackageDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.package_declaration", matched.group(1))
      case _ if PythonStyleFromImport.findFirstMatchIn(sourceLine).isDefined =>
        val matched = PythonStyleFromImport.findFirstMatchIn(sourceLine).get
        val module = matched.group(1)
        val names = matched.group(2)
        val imports = names.split(",").map(_.trim).filter(_.nonEmpty).map { n =>
          if (n == "*") s"$module.*" else s"$module.$n"
        }.mkString("; ")
        hint("error.parsing.hint.python_style_from_import", imports, module, names)
      // Also resembles `Int.member`; extension-declaration advice is more useful.
      case _ if FunExtensionDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = FunExtensionDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.fun_extension_declaration", matched.group(1), matched.group(2))
      case _ if FunDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.fun_declaration")
      case name if PrimitiveTypeNames.contains(name) && DotAfterPrimitiveTypeName.findFirstMatchIn(context).isDefined =>
        val member = DotAfterPrimitiveTypeName.findFirstMatchIn(context).get.group(1)
        hint("error.parsing.hint.primitive_dot_static", name, member)
      // The parenthesized form also matches CStyleForLoop, so keep this first.
      // Try the whole-clause-wrapped form first: ForEachDestructureMistake's optional
      // parens around the vars alone would otherwise also match it, but leak the
      // wrapper's closing paren into the collection capture (see its comment above).
      case _ if ForEachDestructureWrappedMistake.findFirstMatchIn(sourceLine).isDefined =>
        val matched = ForEachDestructureWrappedMistake.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.for_each_destructure", matched.group(1), matched.group(2).trim)
      case _ if ForEachDestructureMistake.findFirstMatchIn(sourceLine).isDefined =>
        val matched = ForEachDestructureMistake.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.for_each_destructure", matched.group(1), matched.group(2).trim)
      // A Java enhanced-for (`for (Type name : expr)`) also matches CStyleForLoop, so keep this first.
      case _ if JavaStyleEnhancedForLoop.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleEnhancedForLoop.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_enhanced_for", matched.group(2), matched.group(1).trim, matched.group(3).trim)
      // A JS/TS `for (const x of arr)` also matches CStyleForLoop, so keep this first.
      case _ if JsStyleForOfLoop.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JsStyleForOfLoop.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.js_style_for_of", matched.group(1), matched.group(2).trim)
      case _ if CStyleForLoop.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.c_style_for")
      case _ if JavaStyleImport.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.java_style_import")
      case "=" if expected == "\".\"" && JavaStyleImportAlias.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleImportAlias.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_import_alias", matched.group(2), matched.group(1))
      case "def" if expected == "\":\"" && ModifierBeforeDefDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = ModifierBeforeDefDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.modifier_before_def", matched.group(1), matched.group(2))
      case _ if (expected == "\":\"" || expected.contains("\"def\"")) && JavaStyleMethodDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.java_style_method")
      case "constructor" if expected.contains("\"def\"") && JsStyleConstructorDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.js_style_constructor")
      case _ if (expected == "\":\"" || expected.contains("\"def\"")) && JavaStyleConstructor.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.java_style_constructor")
      case (")" | ",") if expected == "\":\"" && MissingParameterType.findFirstMatchIn(sourceLine).isDefined =>
        val matched = MissingParameterType.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.missing_parameter_type", matched.group(1))
      case _ if JavaStyleFinalLocalDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleFinalLocalDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_final_local", matched.group(1), matched.group(2))
      case _ if JavaStyleFieldDeclaration.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleFieldDeclaration.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_field", matched.group(1), matched.group(2))
      case "{" if expected.contains("\"(\"") && JavaStyleRecordBody.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleRecordBody.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_record_body", matched.group(1))
      case "{" if anonymousClassType(textBefore(context, sourceLine)).isDefined =>
        val typeName = anonymousClassType(textBefore(context, sourceLine)).get
        val simpleName = typeName.takeWhile(_ != '[').split('.').last
        hint("error.parsing.hint.anonymous_class", typeName, simpleName + "Impl")
      case "(" if expected.contains("{") && JavaStyleTryResource.findFirstMatchIn(sourceLine).isDefined =>
        val matched = JavaStyleTryResource.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.java_style_try_resource", matched.group(1), matched.group(2))
      case "|" if NullableUnionType.findFirstMatchIn(sourceLine).isDefined =>
        val matched = NullableUnionType.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.nullable_union_type", matched.group(1))
      case _ if CStyleCast.findFirstMatchIn(sourceLine).isDefined =>
        val matched = CStyleCast.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.c_style_cast", matched.group(1))
      case "->" if PythonStyleReturnArrow.findFirstMatchIn(sourceLine).isDefined =>
        val matched = PythonStyleReturnArrow.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.python_style_return_arrow", matched.group(1), matched.group(2))
      case ("\n" | "\r\n" | "\r") if DanglingReturnTypeColon.findFirstMatchIn(sourceLine).isDefined =>
        val matched = DanglingReturnTypeColon.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.dangling_return_type_colon", matched.group(1))
      case "?:" if expected == "\":\"" && TypeScriptStyleOptionalAnnotation.findFirstMatchIn(sourceLine).isDefined =>
        val matched = TypeScriptStyleOptionalAnnotation.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.typescript_style_optional_annotation", matched.group(1), matched.group(2))
      case "?" if NullishCoalescing.findFirstMatchIn(context).isDefined =>
        hint("error.parsing.hint.nullish_coalescing")
      case "{" | "derive" | "from"
          if expected == "\"}\"" && EnumCaseWithClause.findFirstMatchIn(textBefore(context, sourceLine)).isDefined =>
        val before = textBefore(context, sourceLine)
        val matched = EnumCaseWithClause.findFirstMatchIn(before).get
        val (enumName, typeParams) = enclosingEnum(precedingText + before).getOrElse(("<enum>", Nil))
        val recordParams = if (typeParams.isEmpty) "" else typeParams.mkString("[", ", ", "]")
        val enumRef =
          if (typeParams.isEmpty) enumName
          else typeParams.map(_.takeWhile(c => c.isLetterOrDigit || c == '_')).mkString(s"$enumName[", ", ", "]")
        hint(
          "error.parsing.hint.enum_case_body",
          matched.group(1),
          Option(matched.group(2)).getOrElse("").trim,
          recordParams,
          enumRef
        )
      case _ if expected == "\"}\"" && EnumConstantMissingComma.findFirstMatchIn(sourceLine).isDefined =>
        val matched = EnumConstantMissingComma.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.enum_constant_missing_comma", matched.group(1))
      // Onion has no grouped type `(T)` -- type_impl()'s `(` branch always reads a
      // function-type parameter list and then requires `->`, so a `?` placed right
      // after that closing paren (trying to nullable-mark the whole parenthesized
      // type, e.g. `(String)?` or `((Int) -> Int)?`) lands exactly here, with
      // nothing else in play. Catch it ahead of the ternary fallback below, which
      // would otherwise misdiagnose it as a `cond ? a : b` mistake.
      case "?" if expected == "\"->\"" =>
        hint("error.parsing.hint.nullable_grouped_type")
      case "?" =>
        hint("error.parsing.hint.ternary")
      case "else" =>
        hint("error.parsing.hint.dangling_else")
      // The parentheses rule below recognizes only the current `->` arrow.
      case "{" if OldArrowTrailingLambdaHead.findFirstMatchIn(context).isDefined =>
        hint("error.parsing.hint.old_trailing_arrow")
      // A standalone (non-trailing) lambda with the old `=>` arrow: `found` lands on
      // the `=` and `context` (which starts exactly there) sees the rest, `=> ...`.
      // A map/array literal's Ruby-style `key => value` mistake hits the same token,
      // but the parser still wants `:` there, so let that reading win instead.
      case "=" if context.startsWith("=>") && !expected.contains("\":\"") =>
        hint("error.parsing.hint.old_lambda_arrow")
      case "{" if ParenthesizedTrailingLambdaHead.findFirstMatchIn(context).isDefined =>
        val params = ParenthesizedTrailingLambdaHead.findFirstMatchIn(context).get.group(1).trim
        hint("error.parsing.hint.trailing_lambda_parens", params)
      // A compilation unit has one `import { ... }` block; a second one is rejected at
      // the `import` keyword, which the generic reserved-word rule below would
      // misread as an identifier slot.
      case "import" if sourceLine.trim.startsWith("import") =>
        hint("error.parsing.hint.duplicate_import_block")
      case "val" | "var" if enclosingDoBlockMonad(precedingText + textBefore(context, sourceLine)).isDefined =>
        doBlockLetHint(enclosingDoBlockMonad(precedingText + textBefore(context, sourceLine)).get, context)
      case "yield" if YieldExpression.findFirstMatchIn(context).isDefined && !yieldNamed(expected, context, sourceLine) =>
        hint("error.parsing.hint.yield_not_supported")
      case word if ReservedWords.contains(word) && (expected.contains("<ID>") || expected.contains("<QUOTED_ID>")) =>
        hint("error.parsing.hint.reserved_word_identifier", word)
      case _ if expected.contains("{") && NotOperatorCondition.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.not_operator")
      case _ if expected.contains("{") && TypeofCondition.findFirstMatchIn(sourceLine).isDefined =>
        val matched = TypeofCondition.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.typeof_not_supported", matched.group(1))
      // A Rust-Option-style `if let Some(x) = ...` pattern also matches the
      // plain-identifier alternative below it, so keep this ahead of the
      // generic block-expected fallback.
      case _ if expected.contains("{") && IfWhileLetBinding.findFirstMatchIn(sourceLine).isDefined =>
        val matched = IfWhileLetBinding.findFirstMatchIn(sourceLine).get
        val name = Option(matched.group(2)).getOrElse(matched.group(3))
        hint("error.parsing.hint.if_let_binding", matched.group(1), name, matched.group(4).trim)
      // A Python-style `if cond:` / `while cond:` header also matches the generic
      // block-expected fallback below, so keep this ahead of it.
      case ":" if expected.contains("{") && PythonStyleColonBlockHeader.findFirstMatchIn(sourceLine).isDefined =>
        val matched = PythonStyleColonBlockHeader.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.python_style_colon_block", matched.group(1), matched.group(2).trim)
      // `mk()()`: a call's result cannot be called in the same expression. It sits below every
      // source-line rule, so `switch (x)(1)`, `unless (x)(...)` keep their own hints; and it is
      // not given where a block is expected (`if (c) (`), for a C-style cast (`(String)(o)`),
      // where the line starts with a bare call missing its parentheses (`print (x) (y)` keeps
      // `missing_call_parens`) or inside a declaration header (#2789's rule). The hint quotes
      // the first call as written (`obj.f()`, `adder(1)`) and carries the second call's
      // arguments. A header that wraps onto earlier lines is still a header; the `val` it
      // suggests is named with a name the file does not use, so typing the advice in never
      // calls an existing method instead. Every scan reads the text with literals and comments
      // masked (`maskLiterals`), so no bracket or keyword inside one is ever counted.
      case "(" if !expected.contains("{") && CStyleCast.findFirstMatchIn(sourceLine).isEmpty &&
          !missingCallParens(expected, sourceLine) &&
          CallResultCall.findFirstIn(maskedLineBefore(precedingText, textBefore(context, sourceLine))).isDefined &&
          !inDeclarationHeader(statementBefore(precedingText, textBefore(context, sourceLine))) =>
        val args = callResultArguments(context)
        val name = unusedBindingName(precedingText + sourceLine + followingText)
        val lineBefore = textBefore(context, sourceLine)
        callResultFirstCall(lineBefore, maskedLineBefore(precedingText, lineBefore)) match {
          case Some(firstCall) =>
            val call = if (firstCall.contains("?.")) "?.call" else ".call"
            hint("error.parsing.hint.call_result_call", firstCall, args, name, call)
          case None => hint("error.parsing.hint.call_result_call_unnamed", args, name)
        }
      case _ if expected.contains("{") && !Set(";", "<EOL>", "<EOF>").exists(expected.contains) =>
        hint("error.parsing.hint.block_expected")
      // A Swift-style `guard let x = expr else { ... }` early exit reads as a bare
      // `guard` statement followed by a stray `let`, which also matches the generic
      // missing-call-parens fallback below -- keep this ahead of it.
      case _
          if expected.contains("<EOL>") && expected.contains(";") && expected.contains("<EOF>") &&
            GuardLetElseBinding.findFirstMatchIn(sourceLine).isDefined =>
        val matched = GuardLetElseBinding.findFirstMatchIn(sourceLine).get
        val name = Option(matched.group(1)).getOrElse(matched.group(2))
        hint("error.parsing.hint.guard_let_else", name, matched.group(3).trim)
      // A Swift-style bare `guard <condition> else { ... }` early exit (no
      // `let` binding) reads the same way -- keep it ahead of the generic
      // missing-call-parens fallback below, same as the `let` form above.
      case _
          if expected.contains("<EOL>") && expected.contains(";") && expected.contains("<EOF>") &&
            GuardElseBinding.findFirstMatchIn(sourceLine).isDefined =>
        val matched = GuardElseBinding.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.guard_else", matched.group(1).trim)
      // A Rust-style `name!(...)` macro call -- keep this ahead of the generic
      // bare-adjacent-tokens fallback below, which would otherwise misread the `!`
      // as an unrelated second statement with no diagnostic naming the actual mistake.
      case "!"
          if expected.contains("<EOL>") && expected.contains(";") && expected.contains("<EOF>") &&
            RustStyleMacroCall.findFirstMatchIn(sourceLine).isDefined =>
        val matched = RustStyleMacroCall.findFirstMatchIn(sourceLine).get
        hint("error.parsing.hint.rust_style_macro_call", matched.group(1))
      // `requires e` / `ensures e` as a statement in a body: the clauses belong after the
      // signature, so the generic call-parentheses hint below would send the user the wrong way.
      case _
          if expected.contains("<EOL>") && expected.contains(";") && expected.contains("<EOF>") &&
            ContractClauseStatement.findFirstMatchIn(sourceLine).isDefined =>
        hint("error.parsing.hint.contract_clause_in_body", ContractClauseStatement.findFirstMatchIn(sourceLine).get.group(1))
      // A complete statement was expected right where a second bare token follows its
      // leading identifier with nothing in between -- most often a call whose arguments
      // were written without parentheses (a Python 2 `print "x"` or Ruby `puts x` habit).
      case _ if missingCallParens(expected, sourceLine) =>
        val name = BareAdjacentTokens.findFirstMatchIn(sourceLine).get.group(1)
        hint("error.parsing.hint.missing_call_parens", name)
      case _ =>
        None
    }
  }

  // Where no expression can start, `yield` cannot begin `yield expr` whatever follows
  // it: a name slot (`k.yield ()`, `import { java.util.yield (x) }`) or a lone `)`
  // (`def f(yield x: Int)`). Every expression start admits a literal, so `<INTEGER>`
  // in the expected set marks one.
  private def yieldNamed(expected: String, context: String, sourceLine: String): Boolean =
    !expected.split(""",\s*|\s+or\s+""").contains("<INTEGER>") ||
    WordAfterYield.findFirstMatchIn(context).exists { m =>
      ReservedWords.contains(m.group(1)) && !ExpressionKeywords.contains(m.group(1))
    } || DeclarationBeforeYield.findFirstMatchIn(textBefore(context, sourceLine)).isDefined

  /**
   * The part of `sourceLine` before the error token, recovered from `context`
   * (which starts at the token). Empty when `context` was truncated mid-line.
   */
  private val EnumHeader = """\benum\s+([A-Za-z_]\w*)\s*""".r

  /**
   * The name and type parameters (each with its bound, as written) of the last
   * `enum` header in `text`, which for a `case` line is the enum it belongs to.
   * The parameter list is split at top-level commas, so `[K, V extends Comparable[V]]`
   * gives `K` and `V extends Comparable[V]`.
   */
  private val DoBlockOpen = """\bdo\s*\[([^\]\n]*)\]\s*\{""".r
  private val LetStatement = """^(?:val|var)\s+([A-Za-z_]\w*)\s*(?::[^=]*)?=\s*(.+)$""".r

  // The `M` of `do[M] {` when the innermost unclosed `{` before the error opens that block.
  private def enclosingDoBlockMonad(text: String): Option[String] =
    DoBlockOpen.findAllMatchIn(text).toList.lastOption.filter { m =>
      var depth = 1
      text.substring(m.end).foreach {
        case '{' => depth += 1
        case '}' => depth -= 1
        case _   =>
      }
      depth == 1
    }.map(_.group(1).trim)

  // `text` without `//` and `/* */` comments (an unterminated `/*` runs to the end);
  // a comment marker inside a string literal is text, not a comment (#2669).
  private def stripComments(text: String): String = {
    val out = new StringBuilder
    var i = 0
    var quote = ' '
    while (i < text.length) {
      val c = text.charAt(i)
      val next = if (i + 1 < text.length) text.charAt(i + 1) else ' '
      if (quote != ' ') {
        out += c
        if (c == '\\' && i + 1 < text.length) { out += next; i += 1 }
        else if (c == quote) quote = ' '
        i += 1
      } else if (c == '"' || c == '\'') { quote = c; out += c; i += 1 }
      else if (c == '/' && next == '/') i = text.length
      else if (c == '/' && next == '*') {
        val end = text.indexOf("*/", i + 2)
        i = if (end < 0) text.length else end + 2
        out += ' '
      } else { out += c; i += 1 }
    }
    out.toString
  }

  // A `val y = e` in a do block (#2465). Computing `e` inside the `yield` works for every
  // monad; a bind form is named only for the monads whose unit infers there (`Option::some`,
  // `Future::successful`, a one-element list). `Result::successful(e)` cannot pin the error
  // type, so `do[Result]` and a user monad get the `yield` advice alone.
  private def doBlockLetHint(monad: String, context: String): Option[SyntaxHint] = {
    val statement = stripComments(context.takeWhile(c => c != ';' && c != '\n' && c != '\r' && c != '}')).trim
    val (name, expr) = statement match {
      case LetStatement(n, e) => (n, e.trim)
      case _ => ("y", "expr")
    }
    val simple = monad.substring(monad.lastIndexOf('.') + 1)
    val bind = simple match {
      case "Option" => Some(s"$name <- $monad::some($expr)")
      case "Future" => Some(s"$name <- $monad::successful($expr)")
      case "List" => Some(s"$name <- [$expr]")
      case _ => None
    }
    bind match {
      case Some(b) => hint("error.parsing.hint.do_block_let", monad, b)
      case None => hint("error.parsing.hint.do_block_let_yield", monad)
    }
  }

  private def enclosingEnum(text: String): Option[(String, List[String])] =
    EnumHeader.findAllMatchIn(text).toList.lastOption.map { m =>
      val params =
        if (m.end >= text.length || text.charAt(m.end) != '[') Nil
        else {
          val parts = scala.collection.mutable.ListBuffer[String]()
          val current = new StringBuilder
          var depth = 0
          var i = m.end
          var closed = false
          while (i < text.length && !closed) {
            val c = text.charAt(i)
            c match {
              case '[' =>
                if (depth > 0) current += c
                depth += 1
              case ']' =>
                depth -= 1
                if (depth == 0) closed = true else current += c
              case ',' if depth == 1 =>
                parts += current.toString.trim
                current.clear()
              case _ => current += c
            }
            i += 1
          }
          if (closed) (parts += current.toString.trim).toList.filter(_.nonEmpty) else Nil
        }
      (m.group(1), params)
    }

  private val TypeKeyword = """\b(class|interface|record|enum)\b""".r

  /** The keyword (`class`, `interface`, `record`, `enum`) declaring the innermost unclosed brace
   * in `text`, if that brace opens a type body; braces in strings or comments are not skipped. */
  private def enclosingTypeKeyword(text: String): Option[String] = {
    var depth = 0
    var i = text.length - 1
    var open = -1
    while (i >= 0 && open < 0) {
      text.charAt(i) match {
        case '}' => depth += 1
        case '{' => if (depth == 0) open = i else depth -= 1
        case _   =>
      }
      i -= 1
    }
    if (open < 0) None
    else {
      // The header runs back from the brace to the previous `{`, `}` or `;`.
      val header = text.substring(0, open).reverse.takeWhile(c => c != '{' && c != '}' && c != ';').reverse
      TypeKeyword.findAllMatchIn(header).toList.lastOption.map(_.group(1))
    }
  }

  // The generic `missing_call_parens` fallback applies: a complete statement was expected
  // right where a second bare token follows the line's leading identifier.
  private def missingCallParens(expected: String, sourceLine: String): Boolean =
    expected.contains("<EOL>") && expected.contains(";") && expected.contains("<EOF>") &&
      BareAdjacentTokens.findFirstMatchIn(sourceLine).exists(m => !ReservedWords.contains(m.group(1)))

  // `s` with the inside of every string literal (`"…"`, `"""…"""`), char literal (`'…'`) and
  // comment (`//…`, `/*…*/`) replaced by spaces, keeping its length and line breaks. The
  // call-result scans read only this text, so a bracket, quote or keyword inside a literal or
  // comment is never counted (#2789's rule); the hint quotes the original text at the same
  // offsets. A literal or comment still open at the end masks to the end.
  private def maskLiterals(s: String): String = maskLiteralsWithState(s)._1

  // `maskLiterals`, and whether a literal or comment is still open at the end of `s`. A
  // `"…"` string's `#{…}` interpolation is read the way the lexer reads it: its body is code,
  // so a nested string literal inside it (`"#{g("(x")}"`) does not end the outer string. The
  // whole interpolation is masked with the string that holds it.
  private def maskLiteralsWithState(s: String): (String, Boolean) = {
    val out = s.toCharArray
    def blank(k: Int): Unit = if (k < out.length && out(k) != '\n' && out(k) != '\r') out(k) = ' '
    // After `#{` at `from`: the index after the interpolation's closing `}` on this line, or -1.
    def interpolationEnd(from: Int): Int = {
      var j = from
      var depth = 0
      while (j < s.length) {
        s(j) match {
          case '}' =>
            if (depth == 0) return j + 1
            depth -= 1
            j += 1
          case '{' => depth += 1; j += 1
          case '"' =>
            j += 1
            while (j < s.length && s(j) != '"') {
              if (s(j) == '\n' || s(j) == '\r') return -1
              j += (if (s(j) == '\\') 2 else 1)
            }
            if (j >= s.length) return -1
            j += 1
          case '\n' | '\r' => return -1
          case _ => j += 1
        }
      }
      -1
    }
    var open = false
    var i = 0
    while (i < s.length) {
      val c = s(i)
      if (s.startsWith("\"\"\"", i)) {
        i += 3
        while (i < s.length && !s.startsWith("\"\"\"", i)) { blank(i); i += 1 }
        if (i >= s.length) open = true
        i += 3
      } else if (c == '"' || c == '\'') {
        i += 1
        var closed = false
        while (!closed && i < s.length && s(i) != '\n') {
          if (s(i) == c) closed = true
          else if (s(i) == '\\' && i + 1 < s.length) { blank(i); blank(i + 1); i += 2 }
          else if (c == '"' && s.startsWith("#{", i) && interpolationEnd(i + 2) >= 0) {
            val end = interpolationEnd(i + 2)
            while (i < end) { blank(i); i += 1 }
          } else { blank(i); i += 1 }
        }
        if (!closed) open = true
        i += 1
      } else if (s.startsWith("//", i)) {
        while (i < s.length && s(i) != '\n') { blank(i); i += 1 }
      } else if (s.startsWith("/*", i)) {
        while (i < s.length && !s.startsWith("*/", i)) { blank(i); i += 1 }
        if (i < s.length) { blank(i); blank(i + 1) } else open = true
        i += 2
      } else i += 1
    }
    (new String(out), open)
  }

  // A callee the hint may quote: read on its own, every literal in it closes and its brackets
  // balance. The last check before quoting, so a literal form the masking misreads falls back
  // to the unnamed `(...).call(...)` form instead of quoting a broken callee (#2789's rule).
  private def quotableCallee(call: String): Boolean = {
    val (masked, open) = maskLiteralsWithState(call)
    !open && masked.foldLeft(0) { (depth, c) =>
      if (depth < 0) depth
      else c match {
        case '(' | '[' => depth + 1
        case ')' | ']' => depth - 1
        case _ => depth
      }
    } == 0
  }

  // `lineBefore` (the current line up to the offending `(`) masked as part of the whole file
  // before it, so a `"""` string or `/*` comment opened on an earlier line is still masked.
  private def maskedLineBefore(precedingText: String, lineBefore: String): String =
    maskLiterals(precedingText + lineBefore).substring(precedingText.length)

  // The first call of `mk()()` as written, scanned back from the `)` that ends `text`:
  // `obj.f()`, `Strings::id(1)`, `new Foo()`, `adder(1)`, `(mk())`. None when no name is in
  // it (`(1 + 2)`) or its brackets do not balance on the line. The walk reads only `masked`
  // (`text` with literals and comments masked) and moves back at least one character per
  // step; the result is the original `text` at the same offsets.
  private def callResultFirstCall(text: String, masked: String): Option[String] = {
    val m = masked.reverse.dropWhile(_.isWhitespace).reverse
    val s = text.substring(0, m.length)
    def isWord(c: Char) = c.isLetterOrDigit || c == '_'
    var i = m.length
    var scanning = true
    while (scanning && i > 0) {
      val c = m(i - 1)
      if (c == ')' || c == ']') {
        var depth = 0
        var closed = false
        while (!closed && i > 0) {
          m(i - 1) match {
            case ')' | ']' => depth += 1
            case '(' | '[' => depth -= 1; if (depth == 0) closed = true
            case _ =>
          }
          i -= 1
        }
        if (!closed) return None
      } else if (isWord(c)) {
        while (i > 0 && isWord(m(i - 1))) i -= 1
      } else if (c == '.') {
        i -= 1
        if (i > 0 && m(i - 1) == '?') i -= 1
      } else if (c == ':' && i > 1 && m(i - 2) == ':') {
        i -= 2
      } else scanning = false
    }
    val newPrefix = """(?:^|[^\w])(new\s+)\z""".r.findFirstMatchIn(m.substring(0, i)).map(_.group(1)).getOrElse("")
    val call = newPrefix + s.substring(i)
    val head = s.substring(i).headOption
    if (head.exists(c => c.isLetter || c == '_' || c == '(') && call.exists(_.isLetter) && quotableCallee(call)) Some(call)
    else None
  }

  // The masked text of the statement that ends at `lineBefore` (the current line up to the
  // offending `(`): the current line, extended back over earlier lines while a bracket opened
  // on an earlier line is still open, so `def f(a: Int,\n      b: Int)(` reaches back to
  // `def f(`. At most 50 earlier lines. Literals and comments are masked across lines.
  private def statementBefore(precedingText: String, lineBefore: String): String = {
    def unclosed(text: String): Int = text.foldLeft(0) { (depth, c) =>
      c match {
        case '(' | '[' => depth - 1
        case ')' | ']' => depth + 1
        case _ => depth
      }
    }
    val masked = maskLiterals(precedingText + lineBefore)
    val maskedLine = masked.substring(precedingText.length)
    val earlier = masked.substring(0, precedingText.length).split("\n", -1).toVector.dropRight(1)
    var depth = unclosed(maskedLine)
    var taken = List.empty[String]
    var i = earlier.length - 1
    while (depth > 0 && i >= 0 && taken.length < 50) {
      depth += unclosed(earlier(i))
      taken = earlier(i) :: taken
      i -= 1
    }
    (taken :+ maskedLine).mkString("\n")
  }

  // A `val` name for the call-result hint that appears nowhere in the file as a word, so the
  // advice cannot shadow or call the user's own `f` (#3138's block: `def g(): Int = mk()()`
  // with the old fixed `val g` advice loops forever).
  private def unusedBindingName(source: String): String = {
    val words = """\w+""".r.findAllIn(source).toSet
    val candidates = Iterator("f", "fn", "callee") ++ Iterator.from(1).map(n => s"f$n")
    candidates.find(name => !words.contains(name)).get
  }

  // #2789's rule: `text` (the masked statement before the offending `(`) ends inside a
  // declaration header when, scanning from the nearest declaration keyword, no body starts at
  // bracket depth 0: `=` (not `==`/`!=`/`<=`/`>=`/`=>`), `{`, `->`, or `:` after `case`.
  // Brackets in type parameters, default arguments and function types sit at depth 1 or more,
  // so `def f[T extends Comparable[T]](a: T)(`, `def f(a: Int = g(1))(` and
  // `def apply(f: (Int) -> Int)(` are headers, while `def g(): Int = mk()(` is a body. A
  // keyword inside a literal or comment is already masked out.
  private def inDeclarationHeader(text: String): Boolean =
    DeclarationKeyword.findAllMatchIn(text).toSeq.lastOption match {
      case None => false
      case Some(m) =>
        val rest = text.substring(m.end)
        val isCase = m.group(1) == "case"
        var depth = 0
        var i = 0
        while (i < rest.length) {
          val c = rest(i)
          val prev = if (i > 0) rest(i - 1) else ' '
          val next = if (i + 1 < rest.length) rest(i + 1) else ' '
          c match {
            case '(' | '[' => depth += 1
            case ')' | ']' => depth -= 1
            case '{' if depth == 0 => return false
            case '=' if depth == 0 && !"=!<>".contains(prev) && next != '=' && next != '>' => return false
            case '-' if depth == 0 && next == '>' => return false
            case ':' if depth == 0 && isCase && next != ':' && prev != ':' => return false
            case _ =>
          }
          i += 1
        }
        true
    }

  // The second call's arguments, from the `(` that starts `context`; `...` when they do not
  // close on the same line. A `)` inside a string or char literal or a comment does not close
  // them.
  private def callResultArguments(context: String): String = {
    val line = context.takeWhile(c => c != '\n' && c != '\r')
    val masked = maskLiterals(line)
    var depth = 0
    var idx = 0
    while (idx < masked.length) {
      masked(idx) match {
        case '(' => depth += 1
        case ')' =>
          depth -= 1
          if (depth == 0) return line.substring(1, idx).trim
        case _ =>
      }
      idx += 1
    }
    "..."
  }

  private def textBefore(context: String, sourceLine: String): String = {
    val rest = context.takeWhile(c => c != '\n' && c != '\r')
    if (sourceLine.stripSuffix("\r").endsWith(rest)) sourceLine.stripSuffix("\r").dropRight(rest.length)
    else ""
  }

  private def hint(messageKey: String, arguments: String*): Option[SyntaxHint] =
    Some(SyntaxHint(messageKey, arguments))
}
