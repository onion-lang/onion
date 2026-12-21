# Self-hosting: the parsing glue

The code around the two parsers, written in Onion. The parsers themselves were ported
earlier: the handwritten one is `OnionFastParser.on`, and the JavaCC grammar stays the
specification. Each part is a late source (`src/main/onion-late/onion/compiler/`), and has no
Scala copy.

| Part | Onion source | Reached from Scala through |
|---|---|---|
| One file parsed: the fast parser, its recovery pass, or JavaCC; a leading `#!` line dropped; every syntax error rendered with its hint | `OnionSourceParsing.on` | `Parsing` |
| The parser's AST factory: operators, literals and declarations as nodes | `OnionAstFactory.on` | `DefaultASTBuilder` |

Scala reaches each one by name. The file parser takes `ParsingHost`, through the
`SourceFileParsing` interface. The AST factory takes `AstFactoryHost`, and implements the
existing `ASTBuilder` interface; `DefaultASTBuilder` forwards to it, so a subclass can still
override one factory method.

A host answers what Onion cannot read from Scala directly:

- the fast parser's give-up exception, and its error list (a Scala `List`);
- a unit's `copy` with its file name;
- the AST nodes whose constructors have Scala default parameters.

The syntax hints come from `SyntaxHintRules.on`, called directly. A message with no
arguments is the bundle text as it is; one with arguments goes through `MessageFormat`.

The seed compiler (stage 0) builds the late sources, so every compiler built from this
repository has both parts. One without them stops with an internal error.

## History

- #3740 ported both parts, with the Scala code kept as a stand-in (`-Donion.parsing=scala`,
  `-Donion.astfactory=scala`). `-Donion.standins=check` found no difference over the whole
  suite.
- The stand-ins were deleted once the seed compiler built the late sources (#3757).
