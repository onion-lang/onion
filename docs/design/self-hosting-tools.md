# Self-hosting: the tools

The tools written in Onion, besides the compiler parts in [self-hosting.md](self-hosting.md).
Each keeps its Scala code as the stand-in, so the build step that compiles the late sources
still has a working tool.

## `oniondoc`: the documentation generator

`src/main/onion-late/onion/tools/doc/OnionDocGeneration.on` does all of `oniondoc`'s work:

- reads a doc comment into its summary, body and tags;
- builds the model of a file: its types, members, signatures and the comment of each;
- renders markdown;
- writes `index.html` and the page of each type.

Scala reaches it through the `DocGeneration` interface. `DocComment`, `DocModel`,
`SignatureRenderer`, `Markdown` and `HtmlWriter` keep their bodies as the stand-in.
`OnionDoc` (the command line) and the file writing stay in Scala.

| Switch | Effect |
|---|---|
| `-Donion.doc=scala` | use the Scala stand-in |
| `-Donion.standins=check` | compute each answer both ways and fail when they differ |

| Check | Result |
|---|---|
| `DocGenerationParitySpec`: model and pages of every `.on` file in the repository, both ways | identical |
| The `oniondoc` specs (`OnionDocSpec`, `MarkdownSpec`, `DocCommentSpec`, `ProjectDocSpec`) | pass on the Onion code |

## The language server's analysis

`src/main/onion-late/onion/tools/lsp/OnionLspAnalysis.on` works out everything the language
server reads from a document's text:

- the symbols it declares (definition, workspace symbols) and its outline;
- completion, hover and signature help;
- rename edits, skipping comments and string literals;
- semantic tokens;
- the range and text of each diagnostic.

Scala reaches it through the `LspAnalysis` interface. `LspStandIn`, `SourceRegions` and
`OnionSemanticTokens` keep their bodies as the stand-in. The server, the protocol wiring and
the classpath lookups stay in Scala.

The interface names LSP4J types, so the compiler shares `org.eclipse.lsp4j.` between its own
classes and the program it compiles, as it does ASM: otherwise `Range` in the interface and
`Range` in the Onion class would be two types.

| Switch | Effect |
|---|---|
| `-Donion.lsp=scala` | use the Scala stand-in |
| `-Donion.standins=check` | compute each answer both ways and fail when they differ |

| Check | Result |
|---|---|
| `LspAnalysisParitySpec`: every question the server asks, over every `.on` file in the repository and edge cases | identical |
| The language server specs | pass on the Onion code |
