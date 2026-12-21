# Self-hosting: the tools

The tools written in Onion, besides the compiler parts in [self-hosting.md](self-hosting.md).

A tool never runs while the compiler is built, so it needs no Scala stand-in: once its Onion
code has been checked against the Scala code it replaces, the Scala code goes. Scala keeps an
interface, loads the Onion class by name, and fails clearly if the class is missing.

## `oniondoc`: the documentation generator

`src/main/onion-late/onion/tools/doc/OnionDocGeneration.on` does all of `oniondoc`'s work:

- reads a doc comment into its summary, body and tags;
- builds the model of a file: its types, members, signatures and the comment of each;
- renders markdown;
- writes `index.html` and the page of each type.

Scala reaches it through the `DocGeneration` interface. Scala keeps the command line
(`OnionDoc`), the model's case classes and the file writing.

| Check | Result |
|---|---|
| Model and pages of every `.on` file in the repository, against the Scala code (#3693) | identical |
| The `oniondoc` specs (`OnionDocSpec`, `MarkdownSpec`, `DocCommentSpec`, `ProjectDocSpec`) | pass |

## The language server

The whole language server is written in Onion, in `src/main/onion-late/onion/tools/lsp/`:

| File | What it does |
|---|---|
| `OnionLanguageServer.on` | `main`, the JSON-RPC wiring, the capabilities, the workspace service |
| `OnionTextDocumentService.on` | open documents, validation through the compiler, every request handler |
| `OnionLspAnalysis.on` | symbols, outline, completion, hover, signature help, rename, semantic tokens, diagnostic ranges |
| `LspSymbols.on` | the symbol table, the semantic token legend, code regions |
| `LspClasspaths.on` | the classpath of a project document (`onion.toml`) and of a script (`//> using dep`), resolved in the background |

The only Scala left for it is `CompilerConfig.forEditor`, which builds the editor's compiler
settings. The `onion-lsp` launcher still starts `onion.tools.lsp.OnionLanguageServer`.

The compiler shares `org.eclipse.lsp4j.` between its own classes and the program it compiles,
as it does ASM, so an LSP4J type named on both sides is one type.

| Check | Result |
|---|---|
| Every question the server asks, over every `.on` file in the repository and edge cases, against the Scala code (#3701) | identical |
| The language server specs | pass |
