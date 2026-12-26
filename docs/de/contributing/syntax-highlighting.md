<!-- en: ca492e4406 -->
# Syntaxhervorhebung

Zwei Programme färben Onion-Code ein. Beide richten sich nach dem Parser des Compilers.

| Was | Datei | Woher die Schlüsselwörter kommen |
|---|---|---|
| **Maßgebliche Quelle** | `TokenKinds.on` und der Parser (`src/main/onion-late/onion/compiler/parser/`) | der Compiler |
| Diese Dokumentations-Website | `tools/site/src/Highlighter.on` | feste Schlüsselwörter und Literale aus dem Lexer des Compilers; kontextabhängige Schlüsselwörter von Hand aufgeführt |
| TextMate-Grammatik für VS Code und andere Editoren | `vscode-onion/syntaxes/onion.tmLanguage.json` | von Hand aufgeführt |

- Ein **festes Schlüsselwort** ist ein Wort, das der Scanner immer als Schlüsselwort liest, etwa `class`.
- Ein **kontextabhängiges Schlüsselwort** ist nur an einer bestimmten Stelle ein Schlüsselwort, etwa `tool` oder `shape`. Überall sonst ist es ein gewöhnlicher Name.

<!-- en: d0aca29e08 -->
## Ein Schlüsselwort hinzufügen

1. Tragen Sie ein festes Schlüsselwort in `TokenKinds.on` ein, ein kontextabhängiges in die Parserdatei, die es liest.
2. Tragen Sie es in `vscode-onion/syntaxes/onion.tmLanguage.json` ein.
3. Tragen Sie ein kontextabhängiges Schlüsselwort auch bei `isSoftKeyword` in `tools/site/src/Highlighter.on` ein.
4. Bauen Sie und [führen Sie](building.md#one-suite) dann `SyntaxHighlightingDrift_test.on` aus.

Färben Sie ein kontextabhängiges Schlüsselwort nur dort ein, wo der Parser es annimmt: `val shape = 1` muss ohne Farbe bleiben. Verwenden Sie in der TextMate-Grammatik eine Vorausschau wie `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Halten Sie in der TextMate-Grammatik die Regeln für Schlüsselwörter vor der Regel für Zeichenketten mit Präfix. Der Compiler liest `return"x"` als Schlüsselwort und Zeichenkette, nicht als Aufruf von `return`.

Die Website verwendet den Lexer im Seed. Ein neues festes Schlüsselwort wird dort erst nach dem nächsten `./build.on update-seed` eingefärbt.

<!-- en: 459d8782f4 -->
## Der Abweichungstest

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` liest die Schlüsselwörter aus dem Parser und schlägt fehl, wenn:

- der TextMate-Grammatik ein Schlüsselwort fehlt oder sie noch eines enthält, das der Parser nicht mehr kennt;
- der TextMate-Grammatik rohe Zeichenketten, `|>` oder Namen in Backticks fehlen;
- der Website ein kontextabhängiges Schlüsselwort fehlt.

<!-- en: 3f9c037110 -->
## Die Dokumentation bauen

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Das schreibt die Website nach `site/`. Zur Vorschau verwenden Sie den Webserver ab JDK 18:

```bash
jwebserver -d "$PWD/site"
```

Der Build scheitert und nennt die Datei, wenn er Folgendes findet:

- einen defekten Link;
- eine Seite, die in der Navigation in `docs/site.json` fehlt;
- einen `onion`-Codeblock, den der Lexer des Compilers nicht lesen kann;
- einen Codeblock mit unbekanntem Sprachnamen.

`./build.on test-scripts` und `.github/workflows/docs.yml` führen dieselben Prüfungen aus.

<!-- en: d0a68d1d7a -->
## GitHub

`onion`-Codeblöcke haben auf github.com keine Farbe, und dieses Repository kann das nicht ändern. GitHub hebt nur Sprachen aus [github-linguist](https://github.com/github-linguist/linguist) hervor, und dort sind mindestens 2000 Dateien in vielen Repositorys verlangt.

`.on`-Dateien sind dagegen farbig. `.gitattributes` weist GitHub an, sie als Scala anzuzeigen, dessen Syntax ähnlich ist, und nimmt sie aus der Sprachstatistik heraus:

```
*.on linguist-language=Scala linguist-detectable=false
```

Gemeinsame Wörter wie `def`, `val` und `class` erscheinen richtig. Wörter, die es nur in Onion gibt, etwa `conforms` und `foreach`, bleiben ohne Farbe.

Behalten Sie die Kennzeichnung `onion` an Codeblöcken bei. Die Tests, die die Beispiele der Dokumentation kompilieren, finden sie daran.
