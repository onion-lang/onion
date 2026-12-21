# Self-hosting: the parsing glue

The code around the two parsers, written in Onion. The parsers themselves were ported
earlier: the handwritten one is `OnionFastParser.on`, and the JavaCC grammar stays the
specification. Each part is a late source (`src/main/onion-late/onion/compiler/`). Each keeps
its Scala code as the stand-in, and `-Donion.standins=check` compares the two.

| Part | Onion source | Scala stand-in | Forces the stand-in |
|---|---|---|---|
| One file parsed: the fast parser, its recovery pass, or JavaCC; a leading `#!` line dropped; every syntax error rendered with its hint | `OnionSourceParsing.on` | `Parsing` | `-Donion.parsing=scala` |
| The parser's AST factory: operators, literals and declarations as nodes | `OnionAstFactory.on` | `DefaultASTBuilder` | `-Donion.astfactory=scala` |

Scala reaches each one by name. The file parser takes `ParsingHost`, through the
`SourceFileParsing` interface. The AST factory takes `AstFactoryHost`, and implements the
existing `ASTBuilder` interface.

A host answers what Onion cannot read from Scala directly:

- the fast parser's give-up exception, and its error list (a Scala `List`);
- a unit's `copy` with its file name;
- the AST nodes whose constructors have Scala default parameters.

The syntax hints come from `SyntaxHintRules.on`, called directly. The message bundle is read
the same way as in the stand-in: a message with no arguments is the bundle text as it is, and
one with arguments goes through `MessageFormat`.

The compiler that builds the late sources has no Onion classes yet, so it parses them with the
stand-in.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-in | the whole suite with `-Donion.standins=check`: no difference |
| Test suite in English and Japanese locales | `testFull` passes in both |
