# Self-hosting: the parsing glue

The code around the two parsers, written in Onion. The parsers themselves were ported
earlier: the handwritten one is `OnionFastParser.on`, and the JavaCC grammar stays the
specification. Each part is a late source (`src/main/onion-late/onion/compiler/`), and has no
Scala copy.

| Part | Onion source | Reached from Scala through |
|---|---|---|
| One file parsed: the fast parser, its recovery pass, or JavaCC; a leading `#!` line dropped; every syntax error rendered with its hint | `OnionSourceParsing.on` | `Parsing` |
| The parser's AST factory: operators, literals and declarations as nodes | `OnionAstFactory.on` | `DefaultASTBuilder` |

`Parsing.on` calls the per-file parser with the error limit (`-maxErrorReport`).
`ASTBuilder.on` defines the construction hooks. `DefaultASTBuilder` inherits
the standard implementation from `OnionAstFactory`, so subclasses can override
individual hooks. `parser/ASTBuilderAdapter.on` retains the convenience methods
used by the alternative `JJOnionParserRefactored.jj` grammar. The build generates
the JavaCC fallback from `JJOnionParser.jj`.

Neither part needs a Scala host. They call the Scala and Java pieces directly:

- the fast parser's loader (`OnionParser`), its give-up exception and its error list,
  turned into a Java list;
- a unit's `copy`, with every field passed;
- AST nodes and `CompileError`, with the values of their Scala default parameters written
  out (`Nil`, `None`, `false`, `null`).

The syntax hints come from `SyntaxHintRules.on`, called directly. A message with no
arguments is the bundle text as it is; one with arguments goes through `MessageFormat`.

The seed compiler (stage 0) builds the late sources, so every compiler built from this
repository has both parts. One without them stops with an internal error.

## History

- #3740 ported both parts, with the Scala code kept as a stand-in (`-Donion.parsing=scala`,
  `-Donion.astfactory=scala`). `-Donion.standins=check` found no difference over the whole
  suite.
- The stand-ins were deleted once the seed compiler built the late sources (#3757, #3773).
- The two Scala hosts (`ParsingHost`, `AstFactoryHost`) were folded into the Onion parts.
