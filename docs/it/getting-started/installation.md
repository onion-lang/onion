<!-- en: 046cef0142 -->
# Installazione

Questa guida ti aiuta a installare e configurare il linguaggio di programmazione Onion sul tuo sistema.

<!-- en: baa24277b8 -->
## Installare

Un solo comando. Non servono né Java né un amministratore, e funziona anche su una macchina vuota.

**Linux e macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Apri un nuovo terminale e provalo:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Che cosa fa il programma di installazione:

- **Onion:** scarica l'ultima versione e la confronta con i checksum di quella versione. Ottieni `onion`, `onionc`, `onion-repl`, e `onion-lsp` per gli editor.
- **Java:** usa il tuo JDK 17 o successivo. Se non c'è, scarica un JDK ([Eclipse Temurin](https://adoptium.net/)) che solo Onion usa. Il tuo Java resta com'è.
- **PATH:** aggiunge i comandi al `PATH`, nel file di avvio della shell o nelle impostazioni utente di Windows.

|  | Linux e macOS | Windows |
|---|---|---|
| Dove si installa | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Aggiornare | Esegui di nuovo il comando | Esegui di nuovo il comando |
| Un altro posto | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Una certa versione | `--version=0.170.0` | `-Version 0.170.0` |
| Senza scaricare il JDK | `--no-jdk` | `-NoJdk` |
| Aggiungere l'estensione per VS Code | `--vscode` | `-VSCode` |
| Non toccare il `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Rimuovere Onion | `--uninstall` | `-Uninstall` |

Le opzioni vanno alla fine:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Altri modi di installare

<!-- en: 8dae5e9d9c -->
### Scaricare lo ZIP

Serve un JDK 17 o successivo.

1. Scarica `onion-dist-<version>.zip` dalla [pagina dei rilasci](https://github.com/onion-lang/onion/releases).
2. Estrai l'archivio:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Aggiungi la sua cartella `bin` al tuo `PATH`.

<!-- en: d096ce56f4 -->
### Compilare dai sorgenti

Serve un JDK 17 o successivo, e nient'altro.

1. Clona il repository:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Costruisci la distribuzione. La prima esecuzione scarica le dipendenze a versione fissa.
   ```bash
   ./build.on dist
   ```

   Su Windows esegui invece `java -jar bootstrap/seed/onion-seed.jar build.on dist`.

   L'archivio è `target/standalone/onion-dist.zip`. Puoi anche aggiungere direttamente `target/standalone/dist/bin` al PATH.

3. Per impacchettare il compilatore e le dipendenze in un unico JAR, esegui
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Esegui il programma di installazione locale se vuoi i comandi in `~/.local/bin`:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Verificare l'installazione

Controlla che Onion sia installato correttamente:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## Tempo di avvio e opzioni della JVM

Onion avvia una JVM a ogni esecuzione, e caricare il compilatore prende gran parte di quel tempo. Onion conserva quelle classi in un archivio di avvio ([class-data sharing](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)), che riduce il tempo per eseguire `run/Hello.on` da circa 0,32 s a 0,15 s (JDK 21).

Non devi fare nulla:

- La prima esecuzione crea l'archivio in background. Ci vogliono circa due secondi.
- Dopo un aggiornamento di Onion o del JDK, l'esecuzione successiva ne crea uno nuovo.
- È `lib/onion.jsa` (circa 20 MB), accanto a `onion.jar`. Se non puoi scrivere lì, finisce nella cartella di cache di Onion (`$ONION_CACHE_DIR`, oppure `~/.cache/onion` su Linux).

`ONION_CDS_ARCHIVE=<path>` mette l'archivio altrove, e `ONION_CDS_ARCHIVE=off` lo disattiva.

Le opzioni aggiuntive della JVM vanno in `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

Con `ONION_DEBUG_STARTUP=1` il programma di avvio non nasconde più i messaggi della JVM sulla condivisione delle classi. Così puoi scoprire perché un archivio viene ignorato.

<!-- en: 994d935ab4 -->
### Codifica della console (Windows)

Su Windows, `onion`, `onionc`, `onion repl` e i comandi dei progetti scrivono output e diagnostica in UTF-8 quando l'uscita non è una console di Windows: una pipe, un file, o un terminale come Git Bash (mintty). Una vera console (cmd.exe, PowerShell, Windows Terminal, il terminale di VS Code) mantiene la propria code page, che mostra già correttamente. stdout e stderr sono valutati separatamente, quindi `onion script.on > out.txt` scrive UTF-8 nel file mentre la diagnostica sulla console resta leggibile. Sulle altre piattaforme conta solo un locale mancante: in un container o sotto cron, Java trasformerebbe ogni `é` in `?`, nell'output, negli argomenti e nei nomi dei file. Lì Onion usa UTF-8. I sorgenti sono letti come UTF-8, salvo diversa indicazione di `-encoding`.

Lo standard input segue la stessa regola: `IO::readLine` e gli altri lettori di `IO` decodificano una pipe o un file come UTF-8 (`echo 日本語 | onion script.on`), e una console di Windows nella sua code page, su JDK 17 come su JDK 18+. Le altre piattaforme leggono stdin come UTF-8, come JDK 18+ già faceva. `onion.Files` e `file"…"` leggono e scrivono sempre il testo in UTF-8, qualunque sia il charset della piattaforma; per ogni altra codifica, `Files::readText`/`writeText` accettano un `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` cambia questa scelta:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Non impostata, o `auto`, è il comportamento descritto sopra. Per fissare un'altra codifica, combina `native` con l'opzione propria della JVM in `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` e `-Dstderr.encoding=...` su JDK 19+, `-Dsun.stdout.encoding=...` e `-Dsun.stderr.encoding=...` su JDK 17 e 18. Lo standard input si fissa con `-Donion.stdin.encoding=...`, che i programmi di avvio lasciano com'è; con `native`, stdin è decodificato nel charset predefinito della JVM, come prima.

<!-- en: ba97e5b705 -->
### Il daemon di compilazione

Ogni esecuzione di `onionc` avvia una JVM, carica il compilatore e lo compila just-in-time prima di arrivare al tuo file. Con `ONION_DAEMON=1`, `onionc` passa invece la riga di comando a un processo compilatore residente e ne riporta l'output e il codice di uscita. Il processo parte al primo uso, uno per ogni utente, JDK e installazione di Onion. Il daemon tiene il compilatore già caldo tra un'esecuzione e l'altra, quindi la compilazione di un tipico file singolo richiede una frazione del tempo:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Il daemon si ferma da solo dopo 30 minuti senza lavoro; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (o `status`) lo controlla a mano. Ascolta su un socket di dominio Unix in una cartella che solo tu puoi leggere (`$XDG_RUNTIME_DIR` o la cartella temporanea; si cambia con `ONION_DAEMON_SOCKET`), e per questo richiede Java 16 o successivo. Quando non è raggiungibile o non si avvia, `onionc` compila nel proprio processo come prima. `ONION_DAEMON_JAVA_OPTS` aggiunge opzioni della JVM al daemon stesso. Lo usa anche `onion script.on`: il daemon compila e restituisce le classi, e il programma gira nel tuo processo, come sempre.

<!-- en: 663008ccfa -->
## Configurare l'IDE

<!-- en: 0ea7605785 -->
### Visual Studio Code

Cerca "Onion Language" nella vista Estensioni, oppure apri [la sua pagina sul Marketplace](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). VSCodium, Cursor e Windsurf la trovano su [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Quando apri un file `.on`, l'estensione propone di installare anche Onion.

Da un terminale, `--vscode` fa aggiungere all'installer anche l'estensione, in uno qualsiasi di questi editor.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Apri un file `.on`, fai clic a sinistra di un numero di riga per mettere un breakpoint, e premi F5. Hai errori, completamento, riferimenti e un debugger ([language server](../tools/language-server.md)).

- **Se Onion è altrove,** imposta `ONION_HOME` sulla cartella che contiene `bin`, oppure `onion.serverPath` in VS Code sul percorso di `onion-lsp`.
- **Per aggiungere l'estensione a mano,** prendi `editors/onion-lang.vsix` dalla distribuzione ed esegui `code --install-extension onion-lang.vsix`. I rilasci lo contengono dalla versione 0.171.0 in poi.

<!-- en: 2d5c74c8b5 -->
### Altri editor

Qualsiasi editor che parli il Language Server Protocol può avviare `onion-lsp`. Comunica tramite standard input e output. Vedi [Language Server](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Per sviluppare il compilatore Onion stesso:

Apri la radice del repository e configura un JDK. Esegui `./build.on test` nel terminale per scaricare le dipendenze, compilare ed eseguire i test di Onion.

<!-- en: 455dc78d44 -->
## Passi successivi

- [Tutorial Hello World](hello-world.md) - Scrivi il tuo primo programma Onion
- [Guida di avvio rapido](quick-start.md) - Impara le funzioni essenziali
- Se vieni da [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) o [Python](../guide/from-python.md)
