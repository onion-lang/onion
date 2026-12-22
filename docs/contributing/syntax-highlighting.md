# Syntax Highlighting

Two highlighters color Onion code. Both follow the compiler's parser.

| What | File | Where the keywords come from |
|---|---|---|
| **Source of truth** | `TokenKinds.on` and the parser (`src/main/onion-late/onion/compiler/parser/`) | the compiler |
| This documentation site | `tools/site/src/Highlighter.on` | hard keywords and literals from the compiler's own lexer; soft keywords listed by hand |
| TextMate grammar, for VS Code and other editors | `vscode-onion/syntaxes/onion.tmLanguage.json` | listed by hand |

- A **hard keyword** is a word the scanner always reads as a keyword, such as `class`.
- A **soft keyword** is a keyword in one position only, such as `tool` or `shape`.
  Everywhere else it is an ordinary name.

## Adding a Keyword

1. Add a hard keyword to `TokenKinds.on`, or a soft one to the parser file that reads it.
2. Add it to `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Add a soft keyword to `isSoftKeyword` in `tools/site/src/Highlighter.on` too.
4. Build, then [run](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Color a soft keyword only where the parser accepts it: `val shape = 1` must stay plain.
In the TextMate grammar, use a lookahead such as `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Keep the TextMate keyword rules before the rule for prefixed strings. The compiler reads
`return"x"` as a keyword and a string, not as a call to `return`.

The site uses the lexer in the seed. A new hard keyword is colored there after the next
`./build.on update-seed`.

## The Drift Test

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` reads the keywords from the parser and
fails when:

- the TextMate grammar lacks a keyword, or still has one the parser dropped;
- the TextMate grammar lacks raw strings, `|>` or backtick-quoted names;
- the site lacks a soft keyword.

## Building the Docs

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

This writes the site to `site/`. To preview it, use the web server in JDK 18 or later:

```bash
jwebserver -d "$PWD/site"
```

The build fails, and names the file, when it finds:

- a broken link;
- a page missing from the navigation in `docs/site.json`;
- an `onion` code block the compiler's lexer cannot read;
- a code block with an unknown language name.

`./build.on test-scripts` and `.github/workflows/docs.yml` run the same checks.

## GitHub

`onion` code blocks have no color on github.com, and this repository cannot change that.
GitHub only highlights languages in
[github-linguist](https://github.com/github-linguist/linguist), which requires at least 2000
files across many repositories.

`.on` files do get color. `.gitattributes` tells GitHub to show them as Scala, whose syntax
is close, and keeps them out of the language statistics:

```
*.on linguist-language=Scala linguist-detectable=false
```

Shared words such as `def`, `val` and `class` come out right. Onion-only words such as
`conforms` and `foreach` stay plain.

Keep code blocks tagged `onion`. The tests that compile the documentation's examples find
them by that tag.
