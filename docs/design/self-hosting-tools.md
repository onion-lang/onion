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

## The language server's analysis

`src/main/onion-late/onion/tools/lsp/OnionLspAnalysis.on` works out everything the language
server reads from a document's text:

- the symbols it declares (definition, workspace symbols) and its outline;
- completion, hover and signature help;
- rename edits, skipping comments and string literals;
- semantic tokens;
- the range and text of each diagnostic.

Scala reaches it through the `LspAnalysis` interface. The server, the protocol wiring, the
semantic token legend and the classpath lookups stay in Scala.

The interface names LSP4J types, so the compiler shares `org.eclipse.lsp4j.` between its own
classes and the program it compiles, as it does ASM: otherwise `Range` in the interface and
`Range` in the Onion class would be two types.

| Check | Result |
|---|---|
| Every question the server asks, over every `.on` file in the repository and edge cases, against the Scala code (#3701) | identical |
| The language server specs | pass |
