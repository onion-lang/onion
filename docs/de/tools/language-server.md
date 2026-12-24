<!-- en: 2fb110bd4e -->
# Language Server (`onion-lsp`)

Der Language Server von Onion bietet IDE-Funktionen für `.on`-Dateien. Die VSCode-Erweiterung (`vscode-onion/`) nutzt ihn, und er lässt sich in jeden Editor einbinden, der das Language Server Protocol unterstützt.

<!-- en: c19d43c8e5 -->
## Den Server starten

```bash
onion-lsp
```

Der Server kommuniziert per LSP über stdin/stdout.

<!-- en: 417a3a7431 -->
## Unterstützte Funktionen

| Funktion | Beschreibung |
|---------|-------------|
| Diagnosen | Übersetzungsfehler und Warnungen beim Tippen, für das ganze Projekt |
| Hover | Deklaration, abgeleiteter Typ und Dokumentationskommentar eines Namens; Dokumentation zu Schlüsselwörtern und eingebauten Typen |
| Gehe zur Definition | Springt zu dem, was ein Name bezeichnet, in jeder Datei des Projekts |
| Referenzen suchen | Jede Verwendung eines Namens im Projekt, Tests eingeschlossen |
| Hervorhebungen | Die anderen Verwendungen des Namens unter dem Cursor in der Datei |
| Codevervollständigung | Member nach `.`, `?.` und `::`; sonst Schlüsselwörter, Eingebautes, Module und eigene Symbole |
| Dokumentsymbole | Gliederung mit Klassen, Interfaces, Methoden, Enums, Records und Feldern |
| Arbeitsbereichssymbole | Sucht Symbole in den offenen Dokumenten und ihren Projekten |
| Signaturhilfe | Methodensignaturen beim Tippen eines Aufrufs |
| Symbol umbenennen | Benennt das, was unter dem Cursor steht, in jeder Datei des Projekts um |
| Schnellkorrekturen | Korrekturen für einen Fehler, etwa einen Import hinzufügen |
| Inlay-Hinweise | Abgeleitete Typen und Parameternamen, im Text angezeigt |
| Formatierung | Vereinheitlicht Leerraum, mit derselben Implementierung wie `onion fmt` |
| Semantische Tokens | Färbt jeden Bezeichner nach dem, als was das Dokument ihn deklariert |

<!-- en: c9dce5a45a -->
### Projektdiagnosen

Eine Datei mit einer `onion.toml` in einem übergeordneten Verzeichnis wird zusammen mit allen Dateien in `src/` geprüft, so wie `onion build` sie übersetzt. Sie müssen vorher nichts speichern oder bauen.

- Ein im Editor offenes Dokument zählt mit seinem ungespeicherten Text, auch neue Dateien.
- Benennen Sie eine Methode in einer Datei um, zeigen die Dateien den Fehler, die noch den alten Namen verwenden. Das gilt auch für Dateien, die Sie nicht geöffnet haben.
- Geschlossene Dateien zeigen nur Fehler. Offene Dateien zeigen auch Warnungen.
- Solange eine Datei nicht geparst werden kann, zeigt sie ihre Syntaxfehler. Die übrigen Dateien verwenden weiter ihren letzten parsbaren Stand.
- Eine Datei in `tests/` wird gegen `src/` geprüft, solange sie offen ist.

Die Prüfung läuft im Hintergrund, sie bremst das Tippen also nie.

<!-- en: e590ca1843 -->
### Member vervollständigen

Nach `.`, `?.` oder `::` enthält die Liste die Member dessen, was davor steht, und sonst nichts.

| Sie tippen | Sie erhalten |
|---|---|
| `s.` bei einem `String` | seine Methoden und die Erweiterungsmethoden für `String` |
| `xs.map { x -> x.` | die Member des Elementtyps |
| `this.` | auch private Member |
| `IO::`, `Color::` | statische Methoden, statische Felder, Enum-Konstanten |

- Die Typen kommen vom Compiler, Typableitung und null-Prüfungen zählen also mit.
- Jeder Eintrag zeigt seine Parameter und seinen Typ: `map((Int) -> U): List[U]`.
- Eine überladene Methode erscheint einmal, mit der Zahl der weiteren Überladungen.
- Die Zeile darf unfertig sein, ebenso die Blöcke um sie herum.
- Ist der Typ unbekannt, greift die Liste auf die Methoden und Felder zurück, die die offenen Dokumente deklarieren.

<!-- en: 013fe79784 -->
### Definition und Hover

Beide fragen den Compiler, was ein Name bezeichnet, statt nach demselben Wort zu suchen.

- `a.run()` führt zum `run` der Klasse von `a`, und zu der Überladung, die die Argumente auswählen.
- Eine lokale Variable, ein Parameter oder ein Typparameter führt zur Deklaration im eigenen Gültigkeitsbereich.
- In einem Projekt kann die Definition in einer Datei stehen, die Sie nicht geöffnet haben.
- Ein Name aus einer Bibliothek hat keine Definition, zu der man springen könnte. Der Hover zeigt seine Signatur.
- Der Hover über einer Variable ohne Typangabe zeigt den Typ, den der Compiler abgeleitet hat.
- Der Hover zeigt den Kommentar `/** … */` über einer Klasse, einer Methode oder einem Feld.

In Code, den der Compiler noch nicht auflösen kann, greifen beide auf Deklarationen mit demselben Namen zurück.

<!-- en: 4d595d9cc9 -->
### Referenzen

Die Referenzsuche listet die Stellen auf, die dasselbe bezeichnen, nicht dasselbe Wort.

- Sie durchsucht `src/` und `tests/`, ob offen oder nicht. Bei einem Skript durchsucht sie das Skript.
- Die Methode eines Interface, ihre Implementierungen und deren Überschreibungen zählen als eine.
- Kommentare und Strings bleiben außen vor; Code in einer Interpolation `#{ … }` zählt.

<!-- en: 5a79cc8bb9 -->
### Umbenennen

Umbenennen ändert einen Namen überall, wo er dasselbe bezeichnet, in jeder Datei des Projekts, Tests eingeschlossen.

- Eine andere Variable, ein anderes Feld oder eine andere Methode mit demselben Namen behält ihren.
- Die Methode eines Interface wird zusammen mit ihren Implementierungen und Überschreibungen umbenannt.
- Kommentare und Strings bleiben, wie sie sind. Code in einer Interpolation `#{ … }` wird umbenannt.
- Ein reserviertes Wort wird in Backticks geschrieben: `` `class` ``.

**Das Ergebnis wird übersetzt, bevor Sie es sehen.** Jeder Name muss noch dasselbe bedeuten. Andernfalls wird das Umbenennen abgelehnt, und die Meldung sagt, warum:

| Abgelehnt, wenn | Beispiel |
|---|---|
| der neue Name kollidiert oder eingefangen würde | `a` in `b` umbenennen, wo `b` ein Parameter ist |
| eine Bibliothek den Namen deklariert oder eine Methode, die er überschreibt | `toString` |
| eine Datei nicht geparst werden kann | beheben Sie zuerst den Syntaxfehler |
| Code mit Fehlern den Namen auf unbekannte Weise verwendet | beheben Sie zuerst den Fehler |

Umbenennen sieht keine Namen außerhalb des Codes. Prüfen Sie selbst einen JSON- oder YAML-Schlüssel, den `derive!` aus einer Record-Komponente nimmt, und eine Befehlszeilenoption, die aus einem Parameter stammt.

<!-- en: c61ecfbc0d -->
### Schnellkorrekturen

Setzen Sie den Cursor auf einen Fehler und öffnen Sie die Glühbirne (`Ctrl+.` in VS Code).

| Fehler | Korrektur |
|---|---|
| ein falsch geschriebener Name | ihn durch den ähnlichen Namen aus der Meldung ersetzen |
| E0003, ein unbekannter Typ | ihn importieren, aus dem Projekt, seinen Abhängigkeiten, der Standardbibliothek oder dem JDK |
| `readText(p)`, das nicht standardmäßig importiert ist | `Files::readText(p)` schreiben |
| E0070, ein Wert, der null sein kann | `?.`, `?[` oder `!!` |
| E0042, ein `match`, dem Fälle fehlen | die Fälle ergänzen |
| E0067, ein letzter Ausdruck, der nicht zurückgegeben wird | `return` ergänzen |
| E0037, nicht implementierte abstrakte Methoden | sie schreiben, mit ihren Typen und Importen |

- Ein Import kommt alphabetisch in das `import { … }` der Datei, oder es wird eines angelegt.
- Eine Klasse hat eine Import-Korrektur für jedes Paket, das diesen Namen enthält. Die alltäglichen Pakete stehen zuerst.
- Ergänzte Fälle und Methoden werfen `UnsupportedOperationException`, bis Sie sie schreiben.

<!-- en: ea6c7a9559 -->
### Inlay-Hinweise

Der Editor zeigt, was der Code weglässt. Der graue Text ist nicht Teil der Datei.

| Sie schreiben | Sie sehen |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Ein Typ, den die Zeile schon zeigt, bekommt keinen Hinweis: `val n = 1`, `val b = new StringBuilder()`.
- Nur Literale als Argumente bekommen einen Parameternamen. Ein Name aus einem Buchstaben entfällt.
- Auch der Name eines einzigen Parameters entfällt, außer das Literal ist `true`, `false` oder `null`.
- Eine Zahl aus einer Map oder einer Java-Methode erscheint als `Int`, obwohl sie null sein kann.

In VS Code schalten Sie die Hinweise mit `"editor.inlayHints.enabled": "off"` ab.

<!-- en: cefc433f2e -->
### Semantische Tokens

Die eigene Färbung eines Editors richtet sich nach dem Aussehen eines Worts, `Greeter`, `greet` und `count` sehen also gleich aus. Der Server färbt jeden Namen nach dem, als was das Dokument ihn deklariert: Klasse, Interface, Enum, Record, Methode, Feld oder lokale Variable.

- **Ein Name, bei dem er nicht sicher ist, behält die Farbe des Editors.** Dazu gehört ein Wort, das nur an manchen Stellen ein Schlüsselwort ist, etwa `conforms`.
- **Ihr Farbschema muss das unterstützen.** In VS Code schaltet `"editor.semanticHighlighting.enabled": true` es für jedes Farbschema ein.

<!-- en: d3d3738f47 -->
### Formatierung

Der Editor formatiert eine Datei genau wie `onion fmt`, ein Editor und eine CI-Prüfung sind sich also immer einig.

- Er strafft den Leerraum um Satzzeichen. Er ändert keine Einrückung, verschiebt keinen Zeilenumbruch und rührt keine Tabulatoren an. [Warum](project-cli.md#onion-fmt)
- Bevor er die Datei ändert, prüft er, dass der neue Text dieselben Tokens hat wie der alte. Wenn nicht, bleibt die Datei, wie sie ist.

<!-- en: 16588c2b2a -->
### Klassenpfad und Abhängigkeiten eines Skripts (`//> using`)

Eine Datei mit einer `onion.toml` in einem übergeordneten Verzeichnis wird so geprüft, wie `onion build` sie übersetzt: mit den anderen Quelldateien des Projekts und den in `onion.toml` deklarierten Abhängigkeiten. Eine Datei ohne sie ist ein eigenständiges Skript, das gegen `.` und die Jars geprüft wird, zu denen seine [`//> using dep`-Direktiven](script-runner.md) aufgelöst werden: derselbe Parser, dieselbe Auflösung und derselbe Cache wie bei `onion script.on` und `onionc`, der Editor sieht also denselben Klassenpfad wie ein Lauf.

- **Ein Download blockiert den Editor nie.** Bis die Bibliotheken da sind, sagt das ein Hinweis an den Zeilen der Direktiven, und die Fehler des Skripts werden zurückgehalten. Danach wird die Datei erneut geprüft.
- **Eine fehlerhafte Direktive** ist ein Fehler an ihrer Zeile und Spalte, mit der Meldung, die `onion` und `onionc` ausgeben. Der Rest der Datei wird weiter geprüft, gegen die Jars, die das Skript zuletzt aufgelöst hat.
- **Eine Abhängigkeit, die sich nicht auflösen lässt,** ist ein Fehler an den Zeilen der Direktiven, mit der Meldung der Auflösung, und die Datei wird ohne sie geprüft. Der Fehlschlag wird gemerkt, statt es bei jedem Tastendruck neu zu versuchen; Speichern der Datei versucht es erneut.
- **In einem Projekt werden die Direktiven nicht verwendet**, weil `onion build` sie nicht verwendet; eine Warnung an ihren Zeilen sagt, dass Sie die Abhängigkeit in `onion.toml` deklarieren sollen. (`onion file.on` und `onionc file.on` lesen sie weiterhin, wenn sie die Datei direkt bekommen.)

<!-- en: f0f09cdc5b -->
## Debuggen

`onion-lsp --debug-adapter` ist ein Debugger für Editoren. Er spricht das [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) über stdin/stdout. Er braucht ein JDK; eine Java-Laufzeit ohne das Modul `jdk.jdi` genügt nicht.

| Sie können | Anmerkungen |
|---------|-------|
| An einer Zeile anhalten | auch nur, wenn eine Bedingung gilt (`count > 10`), oder ohne Anhalten eine Meldung schreiben (`count is {count}`) |
| Bei einer Ausnahme anhalten | standardmäßig bei einer nicht abgefangenen; auf Wunsch auch bei abgefangenen |
| Schrittweise gehen | darüber, hinein und heraus. Die Standardbibliothek und Java-Klassen werden ohne Halt durchlaufen, eine von ihnen aufgerufene Lambda nicht |
| Variablen ansehen | Records, Listen und Maps zeigen ihren Inhalt. Eine Lambda zeigt auch die Variablen, die sie mit der umgebenden Methode teilt |
| Einen Ausdruck auswerten | in der Überwachungsliste, im Hover oder in der Konsole: Felder, Methodenaufrufe, Operatoren, Indizes, `new`. Lambdas nicht |

Eine `launch`-Konfiguration kennt diese Schlüssel:

| Schlüssel | Wert |
|-----|-------|
| `program` | das auszuführende Skript |
| `command` | `"run"` oder `"test"` statt `program`: führt das Projekt oder seine Tests aus |
| `args` | Argumente, als Liste |
| `cwd` | das Verzeichnis, in dem ausgeführt wird; Standard ist das des Skripts |
| `env` | Umgebungsvariablen |
| `classpath` | zusätzliche Klassenpfad-Einträge für ein Skript, als Liste |
| `vmArgs` | Optionen für Java, als Liste |
| `console` | `"internalConsole"` zeigt die Ausgabe im Debugger. Standardmäßig öffnet ein Editor, der das kann, ein Terminal, in dem das Programm auch Eingaben lesen kann |

Eine `attach`-Konfiguration kennt `host` (`127.0.0.1`), `port` (`5005`) und `cwd`, das Verzeichnis des Projekts. Starten Sie das Programm so, dass es [auf einen Debugger wartet](../guide/debugging.md#with-jdb). Es läuft weiter, wenn Sie sich trennen.

Zum Beispiel in Neovim mit [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Unterstützte Symbole

Der Language Server erfasst diese Symbole aus den offenen Dokumenten:

- Klassen, Interfaces, Enums und Records
- Methoden (`def`)
- Felder von Klassen (`val` / `var`)
- Methodenargumente und lokale Variablen

Sie dienen der Vervollständigung, den Dokumentsymbolen und den Arbeitsbereichssymbolen. Letztere umfassen auch die Klassen, Methoden und Felder der übrigen Dateien im Projekt eines offenen Dokuments.

<!-- en: 9caa180455 -->
## Einbindung in VSCode

Installieren Sie die [Erweiterung Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Sie startet `onion-lsp`, wenn Sie eine `.on`-Datei öffnen, und debuggt die Datei, wenn Sie F5 drücken: das `src/` eines Projekts wie `onion run`, sein `tests/` wie `onion test` und jede andere Datei als Skript. Unter [Installation](../getting-started/installation.md#visual-studio-code) steht, wie Sie sie bekommen.
