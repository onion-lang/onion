# Self-hosting: the parsing glue

The seed builds `parser/OnionLexer.on` and `parser/Interpolation.on` before
JavaCC. The lexer tracks the token manager's lexical state and reads tokens
from `OnionScanner.on`. Both parsers use `Interpolation` to lower string fields
with a width to the same padding calls.

`parser/OnionParser.on` and `parser/OnionFastParser.on` build after JavaCC so
the handwritten parser reads this checkout's token kinds. `OnionParser.create`
constructs it directly. A stackless `OnionParser.Fail` signals a fallback to
JavaCC. Recovery keeps the expected token kinds at the deepest point of failure.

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

## Parsed syntax

Both parsers construct the same nested types in
`src/main/onion/onion/compiler/AST.on`. These records and interfaces are
built before Scala so that the handwritten parser, JavaCC and the remaining
Scala passes can share them. The two nodes with mutable parser annotations,
`ClosureExpression` and `CurrentInstance`, keep those annotations out of
structural equality.

A node stores Java lists and sets. Both parsers build the lists directly.
A field like `argsList()` returns the list supplied by the parser. Optional
components use null, as in `defaultSectionOrNull()`. Imports, map entries,
catch clauses and select branches use `AST.Pair`. Scala tests that use structured
patterns define their own extractors in the rewriting suite.

Tree scans visit `Tree.components()` in constructor order. The record copy
helpers are defined alongside the records so Onion can resolve their named
arguments and preserve every field a rewrite leaves unchanged. The fast
parser's loader, its give-up exception and collected error type remain in
`OnionParser`.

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

`FastParser.getCollectedErrors()` returns an immutable Java list of the recovered
errors in source order. The Scala-list override regression uses a test-only
interface so the parser can run without the Scala library.
