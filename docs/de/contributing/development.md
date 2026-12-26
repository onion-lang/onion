<!-- en: 3e830ef17f -->
# Entwicklungsleitfaden

So ändern Sie den Compiler, die Bibliothek oder die Dokumentation, und so prüfen Sie die Änderung.

<!-- en: c6144136c5 -->
## Erste Schritte

<!-- en: 7d19e7915b -->
### Voraussetzungen

- JDK 17 oder neuer
- Git
- Ein Texteditor. Die VS-Code-Erweiterung in `vscode-onion/` hebt `.on`-Dateien farbig hervor

<!-- en: f915ecbf92 -->
### Das Repository klonen

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Das Projekt bauen

```bash
./build.on build
```

Das lädt die Abhängigkeiten herunter und baut den Compiler nach `target/standalone/dist`. Unter Windows führen Sie `java -jar bootstrap/seed/onion-seed.jar build.on build` aus. [Aus dem Quellcode bauen](building.md) führt alle Aufgaben auf.

<!-- en: 0beceb94d8 -->
## Projektstruktur

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Arbeitsablauf

<!-- en: 36218d9ec0 -->
### 1. Einen Feature-Branch anlegen

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Änderungen vornehmen

Schreiben Sie Änderungen am Compiler und Tests in Onion. Fügen Sie einen Test hinzu, der ohne Ihre Änderung fehlschlägt.

<!-- en: febd6eea24 -->
### 3. Bauen

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Tests ausführen

Während der Arbeit [führen Sie die betroffenen Suiten aus](building.md#one-suite). Bevor Sie einen PR öffnen, führen Sie alles aus:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Von Hand testen

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Den Stil einhalten

Richten Sie sich nach dem umgebenden Code: 2 Leerzeichen Einrückung, höchstens 120 Zeichen pro Zeile.

<!-- en: 4a5fb4daa1 -->
### 7. Änderungen committen

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Pushen und PR erstellen

```bash
git push origin feature/my-new-feature
```

Erstellen Sie dann auf GitHub einen Pull Request.

<!-- en: 93e0241dcd -->
## Häufige Entwicklungsaufgaben

<!-- en: 567ef6380b -->
### Den Parser ändern

Ändern Sie die Datei mit der Regel in `src/main/onion-late/onion/compiler/parser/`. Bauen Sie dann und führen Sie `FastPathParserParity_test.on` und `ErrorRecoveryParity_test.on` aus.

<!-- en: e15621b8b6 -->
### Ein Sprachmittel hinzufügen

1. Ändern Sie die Datei in `parser/`, in der die Regel steht.
2. Ändern Sie `AST.on` und, falls nötig, `TypedAST.on`.
3. Ändern Sie die Typprüfung unter `Typing.on` und `typing/`.
4. Ändern Sie die Bytecode-Erzeugung in `backend/BytecodeGenerationPhase.on` und `backend/asm/`.
5. Fügen Sie Tests hinzu und führen Sie `./build.on test-bootstrap` aus.

Bevor Sie neue Syntax im Compiler selbst verwenden, bauen Sie einen Compiler, der sie unterstützt, und erneuern Sie den Seed mit `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Einen Test hinzufügen

Legen Sie `src/test/onion/tests/MyFeature_test.on` an. Der Build führt dort jede Datei `*_test.on` aus.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Bauen Sie den Compiler und führen Sie dann den Test aus:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Den Compiler debuggen

Sehen Sie sich an, was eine Phase erzeugt hat:

| Befehl | Was er zeigt |
|---|---|
| `onionc --dump-ast file.on` | Den Baum nach dem Parsen |
| `onionc --dump-typed-ast file.on` | Eine Zusammenfassung des Baums nach der Typprüfung |
| `onionc --profile-compile file.on` | Die Zeit, die jede Phase gebraucht hat |
| `javap -c -p Name.class` | Den Bytecode |

Ein Fehler mit dem Code `I0000` ist ein Fehler im Compiler selbst. Die Meldung nennt die Phase, die gescheitert ist.

Sie können auch einen JVM-Debugger anschließen. Dieser Befehl wartet an Port 5005 auf einen:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Aufbau des Codes

[Aufbau des Compilers](../reference/compiler-architecture.md) geht die Phasen einzeln durch und nennt die Dateien jeder Phase.

<!-- en: 966372983f -->
## Teststrategie

Tests sind Onion-Klassen auf der Grundlage von `onion.test.FunSuite`. Die Hilfsklassen in `src/test/onion/src` erweitern sie:

| Erweitern Sie | Um zu testen |
|---|---|
| `ShellSuite` | Was ein Programm zurückgibt (`runScript`) oder ausgibt (`captureScript`) |
| `CompilerSuite` | Diagnosen: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Einen Hinweis in den englischen und japanischen Meldungen |
| `CliSuite` | Ein Kommandozeilenwerkzeug |
| `CorpusSuite` | Dateien in diesem Repository, etwa `run/` und `docs/` |

Fehlermeldungen richten sich nach der Spracheinstellung, und die CI führt die Tests auf Englisch und auf Japanisch aus. Prüfen Sie Fehlercodes wie `E0000`, nicht den Text der Meldung.

Der vollständige Lauf kompiliert auch die Beispielprogramme und die Beispiele in der Dokumentation.

<!-- en: 060d66a4f3 -->
## Dokumentation

<!-- en: db6d50f783 -->
### Dokumentation im Code

Verwenden Sie Dokumentationskommentare für öffentliche Onion-APIs.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Dokumentation für Benutzer

Ändern Sie die Seite in `docs/` und die japanische Seite in `docs/ja/` im selben PR. Geben Sie ein Codebeispiel an, wo es hilft; die Tests kompilieren es.

<!-- en: 966f6ea5e7 -->
### Übersetzungen

Bearbeiten Sie die englische und die japanische Seite und lassen Sie die anderen Sprachen unverändert. Diese folgen dem Englischen Abschnitt für Abschnitt:

- Jeder übersetzte Abschnitt nennt den englischen Text, aus dem er entstanden ist: `<!-- en: 0123456789 -->`.
- Ändert sich der englische Abschnitt, zeigt die Website dort den neuen englischen Text.
- Eine Übersetzung ist also nie veraltet und hält Ihren PR nie auf.

Kompilieren Sie das Werkzeug der Website einmal und verwenden Sie dann seinen Befehl `translate`:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` markiert jeden zu übersetzenden Abschnitt mit `todo`: `<!-- en: 0123456789 todo -->`.
2. Übersetzen Sie den Text unter der Markierung und löschen Sie dann das Wort `todo`. Den Rest der Markierung behalten Sie bei.
3. Lassen Sie Code, Links und Überschriftenebenen, wie sie sind. Kommentare im Code dürfen übersetzt werden. `site build` meldet jeden anderen Unterschied.

**Eine neue Sprache** braucht drei Dinge: ihren Code unter `translations` in `docs/site.json`, eine `docs/<code>/language.json` mit ihrem Namen, den Menüwörtern und den Seitentiteln und eine `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commits und Pull Requests

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) beschreibt, wie ein Commit benannt wird, was ein Pull Request braucht und was mit ihm geschieht. Melden Sie ein Sicherheitsproblem so, wie es in [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md) steht, niemals in einem Issue.

<!-- en: fe87a5f758 -->
## Release-Ablauf

[RELEASING.md](../RELEASING.md) führt die Schritte auf.

<!-- en: 28b031ee7a -->
## Nächste Schritte

- [Aus dem Quellcode bauen](building.md) - Ausführliche Bauanleitung
- [Aufbau des Compilers](../reference/compiler-architecture.md) - Das Innere des Compilers
- [Sprachspezifikation](../reference/specification.md) - Einzelheiten der Sprache
