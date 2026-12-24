<!-- en: 046cef0142 -->
# Installation

Diese Anleitung hilft Ihnen, die Programmiersprache Onion auf Ihrem System zu installieren und einzurichten.

<!-- en: e5609ab74b -->
## Voraussetzungen

Onion läuft auf der JVM und benötigt:

- **Java Development Kit (JDK) 17 oder neuer**

Das Bauen aus dem Quellcode braucht nichts weiter.

<!-- en: 6973cad77b -->
## Installationsmethoden

<!-- en: 78980b4e37 -->
### Methode 1: fertige Binärdateien herunterladen (empfohlen)

1. Laden Sie die neueste Version von der [Release-Seite auf GitHub](https://github.com/onion-lang/onion/releases) herunter
2. Entpacken Sie das Archiv:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   cd onion-dist
   chmod +x bin/*    # Linux and macOS
   ```
3. Nehmen Sie das Verzeichnis `bin` in Ihren PATH auf:
   ```bash
   export PATH=$PATH:/path/to/onion-dist/bin
   ```

<!-- en: f890ea157c -->
### Methode 2: aus dem Quellcode bauen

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

<!-- en: 158625f527 -->
## Startzeit und JVM-Optionen

Onion startet bei jedem Aufruf eine JVM, und das Laden des Compilers macht den größten Teil dieser Zeit aus. Teilt man diese Klassen über ein [AppCDS](https://openjdk.org/jeps/350)-Archiv, halbiert sie sich ungefähr: Gemessen mit JDK 25 sinkt `onion run/Hello.on` von 0,73 s auf 0,38 s.

Das Installationsskript `curl | sh` legt das Archiv für Sie an. Haben Sie aus dem ZIP der Distribution installiert, erzeugen Sie es einmal nach dem Entpacken:

```bash
ONION_GENERATE_CDS=1 onion run/Hello.on
```

Das schreibt `lib/onion.jsa` (etwa 15 MB) neben `onion.jar`. Die Erzeugung läuft absichtlich über das Startskript: Ein Archiv ist nur brauchbar, wenn der Classpath mit dem bei der Erzeugung übereinstimmt. Erzeugen Sie es nach einem Update von Onion oder einem Wechsel des JDK neu. Bis dahin lehnt die JVM das veraltete Archiv stillschweigend ab und läuft normal, nur ohne den Zeitgewinn.

Weitere JVM-Optionen gehören in `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

Mit `ONION_DEBUG_STARTUP=1` unterdrückt das Startskript die Meldungen der JVM zum Teilen von Klassen nicht mehr. So finden Sie heraus, warum ein Archiv ignoriert wird.

<!-- en: d8a3ec02db -->
### Zeichenkodierung der Konsole (Windows)

Unter Windows schreiben `onion`, `onionc`, `onion repl` und die Projektbefehle ihre Ausgabe und ihre Diagnosen in UTF-8, wenn die Ausgabe keine Windows-Konsole ist: eine Pipe, eine Datei oder ein Terminal wie Git Bash (mintty). Eine echte Konsole (cmd.exe, PowerShell, Windows Terminal, das Terminal von VS Code) behält ihre eigene Codepage, die sie bereits richtig anzeigt. stdout und stderr werden getrennt beurteilt. `onion script.on > out.txt` schreibt also UTF-8 in die Datei, und die Diagnosen auf der Konsole bleiben lesbar. Auf anderen Plattformen ändert sich nichts. Quelldateien werden als UTF-8 gelesen, sofern `-encoding` nichts anderes angibt.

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

<!-- en: 2698772572 -->
### Visual Studio Code

Die Onion-Erweiterung färbt `.on`-Dateien ein und zeigt über den [Language Server](../tools/language-server.md) Fehler, Vervollständigung und Verweise an. Sie ist nicht im Marketplace. Bauen Sie sie einmal selbst; dafür brauchen Sie [Node.js](https://nodejs.org/) 20 oder neuer:

```bash
git clone https://github.com/onion-lang/onion.git
cd onion/vscode-onion
npm ci
npm run package                                     # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

- **Der Language Server** ist `bin/onion-lsp` aus der ZIP-Distribution oder aus einem Build aus dem Quellcode. Das Installationsskript `curl | sh` enthält ihn nicht. Ohne ihn bekommen Sie nur die Farben.
- **Damit die Erweiterung ihn findet**, setzen Sie `ONION_HOME` auf das Verzeichnis, das `bin` enthält, oder in VS Code `onion.serverPath` auf den Pfad von `onion-lsp`.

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
