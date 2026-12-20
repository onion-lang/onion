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
