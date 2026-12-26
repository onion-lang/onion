<!-- en: 046cef0142 -->
# Installation

Diese Anleitung hilft Ihnen, die Programmiersprache Onion auf Ihrem System zu installieren und einzurichten.

<!-- en: baa24277b8 -->
## Installieren

Ein Befehl genügt. Er braucht weder Java noch Administratorrechte und funktioniert auch auf einem leeren Rechner.

**Linux und macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Öffnen Sie ein neues Terminal und probieren Sie es aus:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Was das Installationsprogramm macht:

- **Onion:** Es lädt die neueste Version herunter und vergleicht sie mit den Prüfsummen der Version. Sie erhalten `onion`, `onionc`, `onion-repl` und für Editoren `onion-lsp`.
- **Java:** Es verwendet Ihr JDK 17 oder neuer. Fehlt eines, lädt es ein JDK ([Eclipse Temurin](https://adoptium.net/)) herunter, das nur Onion benutzt. Ihr eigenes Java bleibt, wie es ist.
- **PATH:** Es nimmt die Befehle in den `PATH` auf, in der Startdatei Ihrer Shell oder in Ihren Windows-Benutzereinstellungen.

|  | Linux und macOS | Windows |
|---|---|---|
| Installationsort | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Aktualisieren | Den Befehl erneut ausführen | Den Befehl erneut ausführen |
| Anderer Ort | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Eine bestimmte Version | `--version=0.170.0` | `-Version 0.170.0` |
| Kein JDK herunterladen | `--no-jdk` | `-NoJdk` |
| Die VS-Code-Erweiterung hinzufügen | `--vscode` | `-VSCode` |
| Den `PATH` nicht ändern | `--no-modify-path` | `-NoModifyPath` |
| Onion entfernen | `--uninstall` | `-Uninstall` |

Optionen stehen am Ende:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Andere Wege zur Installation

<!-- en: 8dae5e9d9c -->
### Das ZIP herunterladen

Dafür brauchen Sie ein JDK 17 oder neuer.

1. Laden Sie `onion-dist-<version>.zip` von der [Release-Seite](https://github.com/onion-lang/onion/releases) herunter.
2. Entpacken Sie das Archiv:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Nehmen Sie dessen Verzeichnis `bin` in Ihren `PATH` auf.

<!-- en: d096ce56f4 -->
### Aus dem Quellcode bauen

Dafür brauchen Sie ein JDK 17 oder neuer, sonst nichts.

1. Klonen Sie das Repository:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Bauen Sie die Distribution. Beim ersten Lauf werden die Abhängigkeiten in festgelegten Versionen heruntergeladen.
   ```bash
   ./build.on dist
   ```

   Führen Sie unter Windows stattdessen `java -jar bootstrap/seed/onion-seed.jar build.on dist` aus.

   Das Archiv ist `target/standalone/onion-dist.zip`. Sie können auch `target/standalone/dist/bin` direkt in den PATH aufnehmen.

3. Um Compiler und Abhängigkeiten in ein einziges JAR zu packen, führen Sie aus:
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Führen Sie das lokale Installationsskript aus, wenn Sie die Befehle in `~/.local/bin` haben möchten:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Installation prüfen

Prüfen Sie, ob Onion richtig installiert ist:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## Startzeit und JVM-Optionen

Onion startet bei jedem Aufruf eine JVM, und ein großer Teil dieser Zeit entfällt auf das Laden des Compilers. Onion hält diese Klassen in einem Startarchiv bereit ([Class-Data Sharing](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)). Das verkürzt die Ausführung von `run/Hello.on` von etwa 0,32 s auf 0,15 s (JDK 21).

Sie müssen dafür nichts tun:

- Der erste Aufruf erstellt das Archiv im Hintergrund. Das dauert etwa zwei Sekunden.
- Nach einer Aktualisierung von Onion oder des JDK erstellt der nächste Aufruf ein neues.
- Es ist `lib/onion.jsa` (etwa 20 MB) neben `onion.jar`. Ist dort kein Schreiben möglich, landet es im Cache-Verzeichnis von Onion (`$ONION_CACHE_DIR`, unter Linux sonst `~/.cache/onion`).

`ONION_CDS_ARCHIVE=<path>` legt das Archiv an einem anderen Ort ab, und `ONION_CDS_ARCHIVE=off` schaltet es ab.

Weitere JVM-Optionen gehören in `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

Mit `ONION_DEBUG_STARTUP=1` unterdrückt das Startskript die Meldungen der JVM zum Teilen von Klassen nicht mehr. So finden Sie heraus, warum ein Archiv ignoriert wird.

<!-- en: 994d935ab4 -->
### Zeichenkodierung der Konsole (Windows)

Unter Windows schreiben `onion`, `onionc`, `onion repl` und die Projektbefehle ihre Ausgabe und ihre Diagnosen in UTF-8, wenn die Ausgabe keine Windows-Konsole ist: eine Pipe, eine Datei oder ein Terminal wie Git Bash (mintty). Eine echte Konsole (cmd.exe, PowerShell, Windows Terminal, das Terminal von VS Code) behält ihre eigene Codepage, die sie bereits richtig anzeigt. stdout und stderr werden getrennt beurteilt. `onion script.on > out.txt` schreibt also UTF-8 in die Datei, und die Diagnosen auf der Konsole bleiben lesbar. Auf anderen Plattformen spielt nur eine fehlende Locale eine Rolle: In einem Container oder unter cron würde Java jedes `é` in `?` verwandeln, in der Ausgabe, in Argumenten und in Dateinamen. Onion verwendet dort UTF-8. Quelldateien werden als UTF-8 gelesen, sofern `-encoding` nichts anderes angibt.

Für die Standardeingabe gilt dieselbe Regel: `IO::readLine` und die anderen Lesemethoden von `IO` dekodieren eine Pipe oder Datei als UTF-8 (`echo 日本語 | onion script.on`) und eine Windows-Konsole in deren Codepage, mit JDK 17 ebenso wie mit JDK 18+. Andere Plattformen lesen stdin als UTF-8, wie es JDK 18+ schon tat. `onion.Files` und `file"…"` lesen und schreiben Text immer in UTF-8, unabhängig vom Zeichensatz der Plattform. Für alles andere nehmen `Files::readText`/`writeText` einen `java.nio.charset.Charset` entgegen.

`ONION_CONSOLE_ENCODING` setzt diese Wahl außer Kraft:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Nicht gesetzt oder mit `auto` gilt das oben beschriebene Verhalten. Um eine andere Kodierung festzulegen, kombinieren Sie `native` mit der Option der JVM selbst in `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` und `-Dstderr.encoding=...` ab JDK 19, `-Dsun.stdout.encoding=...` und `-Dsun.stderr.encoding=...` mit JDK 17 und 18. Die Standardeingabe legen Sie mit `-Donion.stdin.encoding=...` fest, was die Startskripte unverändert lassen. Mit `native` wird stdin wie bisher im Standardzeichensatz der JVM dekodiert.

<!-- en: ba97e5b705 -->
### Der Compiler-Daemon

Jeder Aufruf von `onionc` startet eine JVM, lädt den Compiler und übersetzt ihn just in time, bevor Ihre Datei an die Reihe kommt. Mit `ONION_DAEMON=1` übergibt `onionc` die Kommandozeile stattdessen an einen residenten Compiler-Prozess und reicht dessen Ausgabe und Exit-Code weiter. Dieser Prozess startet bei der ersten Verwendung, je einer pro Benutzer, JDK und Onion-Installation. Der Daemon hält den warmgelaufenen Compiler zwischen den Aufrufen bereit, sodass eine einzelne Datei meist in einem Bruchteil der Zeit übersetzt ist:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Der Daemon beendet sich nach 30 Minuten ohne Arbeit selbst. Mit `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (oder `status`) steuern Sie ihn von Hand. Er lauscht an einem Unix-Domain-Socket in einem Verzeichnis, das nur Sie lesen können (`$XDG_RUNTIME_DIR` oder das temporäre Verzeichnis, änderbar mit `ONION_DAEMON_SOCKET`), und braucht dafür Java 16 oder neuer. Ist er nicht erreichbar oder lässt er sich nicht starten, kompiliert `onionc` einfach wie bisher im eigenen Prozess. `ONION_DAEMON_JAVA_OPTS` ergänzt JVM-Optionen für den Daemon selbst. Auch `onion script.on` nutzt ihn: Der Daemon kompiliert und gibt die Klassen zurück, und das Programm läuft wie immer in Ihrem eigenen Prozess.

<!-- en: 663008ccfa -->
## IDE einrichten

<!-- en: 0ea7605785 -->
### Visual Studio Code

Suchen Sie in der Ansicht „Extensions“ nach „Onion Language“, oder öffnen Sie [die Seite im Marketplace](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). VSCodium, Cursor und Windsurf finden sie auf [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Öffnen Sie eine `.on`-Datei, und die Erweiterung bietet an, auch Onion zu installieren.

Im Terminal sorgt `--vscode` dafür, dass das Installationsprogramm auch die Erweiterung hinzufügt, in jedem dieser Editoren.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Öffnen Sie eine `.on`-Datei, klicken Sie links neben eine Zeilennummer, um einen Haltepunkt zu setzen, und drücken Sie F5. Sie erhalten Fehler, Vervollständigung, Verweise und einen Debugger ([Language Server](../tools/language-server.md)).

- **Liegt Onion an einem anderen Ort,** setzen Sie `ONION_HOME` auf das Verzeichnis, das `bin` enthält, oder in VS Code `onion.serverPath` auf den Pfad von `onion-lsp`.
- **Um die Erweiterung von Hand hinzuzufügen,** nehmen Sie `editors/onion-lang.vsix` aus der Distribution und führen `code --install-extension onion-lang.vsix` aus. Releases enthalten sie ab 0.171.0.

<!-- en: 2d5c74c8b5 -->
### Andere Editoren

Jeder Editor, der das Language Server Protocol beherrscht, kann `onion-lsp` starten. Er kommuniziert über Standardein- und -ausgabe. Siehe [Language Server](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Für die Entwicklung des Onion-Compilers selbst:

Öffnen Sie das Wurzelverzeichnis des Repositorys und richten Sie ein JDK ein. Führen Sie im Terminal `./build.on test` aus. Das lädt die Abhängigkeiten, baut Onion und führt die Tests aus.

<!-- en: 455dc78d44 -->
## Nächste Schritte

- [Tutorial Hallo Welt](hello-world.md) - Ihr erstes Onion-Programm schreiben
- [Schnellstart](quick-start.md) - Das Wesentliche lernen
- Umstieg von [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) oder [Python](../guide/from-python.md)
