# Self-hosting: the tools

The tools written in Onion, besides the compiler parts in [self-hosting.md](self-hosting.md).

The tools use the [two bootstrap source sets](self-hosting-bootstrap.md).
The launchers and tests can call the compiled Onion classes directly.

## `oniondoc`: the documentation generator

`src/main/onion-late/onion/tools/doc/OnionDocGeneration.on` parses doc comments
into summaries, descriptions and tags. It builds a model of the file's types, members,
signatures and comments, then renders Markdown, `index.html` and one page per type.

`OnionDoc.on` contains the CLI, records for files, types, members and comments, and
`HtmlWriter`, which writes the rendered pages to the output directory.

| Check | Result |
|---|---|
| Model and pages of every `.on` file in the repository, against the Scala code (#3693) | identical |
| The `oniondoc` specs (`OnionDocSpec`, `MarkdownSpec`, `DocCommentSpec`, `ProjectDocSpec`) | pass |

## Formatting

`format/FormatCommand.on` contains `onion fmt` and the `OnionFormatter` API used by
the language server. `OnionSourceFormatting.on` computes whitespace changes and the
token and comment signatures used to verify every edit. `onion migrate` shares the
directory walk through `FormatCommand.expand`.

## The language server

The whole language server is written in Onion, in `src/main/onion-late/onion/tools/lsp/`:

| File | What it does |
|---|---|
| `OnionLanguageServer.on` | `main`, the JSON-RPC wiring, the capabilities, the workspace service |
| `OnionTextDocumentService.on` | open documents, validation through the compiler, every request handler |
| `OnionLspAnalysis.on` | symbols, outline, completion, hover, signature help, rename, semantic tokens, diagnostic ranges |
| `LspSymbols.on` | the symbol table, the semantic token legend, code regions |
| `LspClasspaths.on` | the classpath of a project document (`onion.toml`) and of a script (`//> using dep`), resolved in the background |

`CompilerConfig.forEditor` builds the editor's compiler settings. The `onion-lsp` launcher still starts `onion.tools.lsp.OnionLanguageServer`.

The compiler shares `org.eclipse.lsp4j.` between its own classes and the program it compiles,
as it does ASM, so an LSP4J type named on both sides is one type.

| Check | Result |
|---|---|
| Every question the server asks, over every `.on` file in the repository and edge cases, against the Scala code (#3701) | identical |
| The language server specs | pass |
