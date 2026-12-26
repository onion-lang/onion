<!-- en: ca492e4406 -->
# Evidenziazione della sintassi

Due strumenti colorano il codice Onion. Entrambi seguono il parser del compilatore.

| Che cosa | File | Da dove vengono le parole chiave |
|---|---|---|
| **Fonte di riferimento** | `TokenKinds.on` e il parser (`src/main/onion-late/onion/compiler/parser/`) | il compilatore |
| Questo sito di documentazione | `tools/site/src/Highlighter.on` | parole chiave rigide e letterali dall'analizzatore lessicale del compilatore; parole chiave contestuali elencate a mano |
| Grammatica TextMate, per VS Code e altri editor | `vscode-onion/syntaxes/onion.tmLanguage.json` | elencate a mano |

- Una **parola chiave rigida** è una parola che lo scanner legge sempre come parola chiave, come `class`.
- Una **parola chiave contestuale** è una parola chiave in una sola posizione, come `tool` o `shape`. In qualsiasi altro punto è un nome comune.

<!-- en: d0aca29e08 -->
## Aggiungere una parola chiave

1. Aggiungi una parola chiave rigida a `TokenKinds.on`, o una contestuale al file del parser che la legge.
2. Aggiungila a `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Aggiungi una parola chiave contestuale anche a `isSoftKeyword` in `tools/site/src/Highlighter.on`.
4. Costruisci, poi [esegui](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Colora una parola chiave contestuale solo dove il parser la accetta: `val shape = 1` deve restare senza colore. Nella grammatica TextMate, usa un controllo in avanti come `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Tieni le regole delle parole chiave di TextMate prima di quella delle stringhe con prefisso. Il compilatore legge `return"x"` come una parola chiave e una stringa, non come una chiamata a `return`.

Il sito usa l'analizzatore lessicale del seme. Una nuova parola chiave rigida prende colore lì dopo il prossimo `./build.on update-seed`.

<!-- en: 459d8782f4 -->
## Il test di disallineamento

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` legge le parole chiave dal parser e fallisce quando:

- alla grammatica TextMate manca una parola chiave, oppure ne conserva una che il parser ha abbandonato;
- alla grammatica TextMate mancano le stringhe grezze, `|>` o i nomi tra apici inversi;
- al sito manca una parola chiave contestuale.

<!-- en: 3f9c037110 -->
## Costruire la documentazione

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Il sito viene scritto in `site/`. Per vederlo in anteprima, usa il server web del JDK 18 o successivo:

```bash
jwebserver -d "$PWD/site"
```

La build fallisce, e indica il file, quando trova:

- un link non funzionante;
- una pagina assente dalla navigazione in `docs/site.json`;
- un blocco di codice `onion` che l'analizzatore lessicale del compilatore non riesce a leggere;
- un blocco di codice con un nome di linguaggio sconosciuto.

`./build.on test-scripts` e `.github/workflows/docs.yml` eseguono gli stessi controlli.

<!-- en: d0a68d1d7a -->
## GitHub

I blocchi di codice `onion` non hanno colore su github.com, e questo repository non può farci nulla. GitHub colora solo i linguaggi presenti in [github-linguist](https://github.com/github-linguist/linguist), che richiede almeno 2000 file distribuiti in molti repository.

I file `.on`, invece, sono colorati. `.gitattributes` dice a GitHub di mostrarli come Scala, la cui sintassi è simile, e li esclude dalle statistiche dei linguaggi:

```
*.on linguist-language=Scala linguist-detectable=false
```

Le parole in comune, come `def`, `val` e `class`, risultano corrette. Quelle solo di Onion, come `conforms` e `foreach`, restano senza colore.

Mantieni l'etichetta `onion` sui blocchi di codice. I test che compilano gli esempi della documentazione li trovano grazie a essa.
