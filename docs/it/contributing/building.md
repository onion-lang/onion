<!-- en: 5688e59e83 -->
# Compilare dai sorgenti

Ti servono Git e un JDK, versione 17 o successiva. Non c'è altro da installare.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

La build è `build.on`, uno script Onion. Lo esegue il compilatore seme incluso nel repository, `bootstrap/seed/onion-seed.jar`.

Su Windows, avviala tramite Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Attività

Esegui `./build.on <task>` dalla radice della tua copia del repository.

| Attività | Che cosa fa | Risultato in `target/standalone/` |
|---|---|---|
| `build` | Costruisce il compilatore, la libreria e gli strumenti | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Esegue `test-onion`, `test-llm` e `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Prova il compilatore, la libreria e gli strumenti | `onion-tests.xml` |
| `test-bootstrap` | Controlla soltanto che il compilatore riproduca sé stesso byte per byte. È già compreso in `test-onion` |  |
| `test-llm` | Costruisce e prova la [libreria aggiuntiva LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Prova gli script del repository e costruisce questo sito |  |
| `assembly` | Riunisce il compilatore e le sue dipendenze in un solo JAR | `onion-assembly.jar` |
| `dist` | Prepara la distribuzione | `onion-dist.zip` |
| `maven` | Dispone ciò che un rilascio pubblica su Maven Central | `maven/` |
| `release` | Esegue insieme `test`, `assembly` e `dist` | tutto quanto sopra tranne `maven/` |
| `update-seed` | Sostituisce il seme con il compilatore appena costruito | `bootstrap/seed/onion-seed.jar` |

Una build richiede circa 15 secondi. La suite di test completa richiede circa 8 minuti su 4 core.

| Opzione | Significato |
|---|---|
| `--language en` o `--language ja` | Le impostazioni locali con cui girano i test. Il valore predefinito è quello della macchina |
| `--offline` | Fallisce invece di scaricare una dipendenza mancante |
| `--with-maven` | Con `test`, fa anche ciò che fa `maven` |
| `--version X.Y.Z` | La versione che `maven` scrive, `0.0.0-local` come valore predefinito |

La prima build scarica le dipendenze da Maven Central. `project/dependencies.lock` fissa ciascuna con la sua somma di controllo.

Ogni build parte dai sorgenti, quindi non c'è nulla da ripulire. Elimina `target` per rimuovere tutti i risultati, comprese le dipendenze scaricate.

<!-- en: c7fed0a915 -->
## Come funziona la build

1. Il seme compila `src/main/onion`.
2. Il seme compila `src/main/onion-late` in base a quelle classi.
3. Il nuovo compilatore ricompila entrambi gli alberi. Il risultato contiene solo queste classi.

I due alberi Onion devono usare solo la sintassi che il seme capisce. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) spiega l'ordine.

<!-- en: df42b71eff -->
## Usare il risultato

`target/standalone/dist` è un'installazione completa:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` funziona da solo. `java -jar` avvia il compilatore, `onionc`. Per eseguire uno script, indica il punto di ingresso:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Eseguire una sola suite di test {#one-suite}

Prima costruisci. Poi compila una volta le classi di supporto comuni ed esegui qualsiasi file di test come uno script:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Eseguilo da `src/test/onion`; i test trovano il repository a partire da lì.
- Dopo una modifica al compilatore, esegui di nuovo `./build.on build` dalla radice.
- Per le impostazioni locali giapponesi, imposta `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` richiede anche il driver del database H2. Imposta `CLASSPATH` sul file `h2-*.jar` in `target/standalone/dependencies`, che viene scaricato da `./build.on test-onion`.

<!-- en: 6e1d173384 -->
## Misure delle prestazioni

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Il rapporto finisce in `target/readiness/benchmark-v3.json`. Per controllare in fretta che la misura funzioni, usa le impostazioni minime:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

Vengono misurati:

- la compilazione di `run/Hello.on`, `run/TodoManager.on` e `run/StatsApp.on` in una JVM già calda;
- un nuovo processo `onion run/Hello.on`, compresi l'avvio e la chiusura della JVM;
- gli inserimenti in una sessione della REPL che continua a crescere;
- la compilazione congiunta dei 20 file in `benchmarks/fixtures/automation-project/`.

Ogni misura si ripete 25 volte con un limite di 30 secondi. Il nuovo processo ha 3 riscaldamenti e gli altri 8; `--warmups N` li cambia tutti. Il rapporto conserva i tempi grezzi, la mediana e il p95, oltre alle impostazioni e alla macchina usate per la misura.

Questi limiti sono il primo traguardo pratico:

| Misura | Mediana | p95 |
|---|---:|---:|
| Nuovo processo `onion Hello.on` | 1.5 s | 2.5 s |
| Compilare `Hello.on`, a caldo | 150 ms | 300 ms |
| Compilare `StatsApp.on`, a caldo | 750 ms | 1.2 s |
| Inserimento successivo nella REPL | 100 ms | 250 ms |
| Progetto di 20 file e circa 2.000 righe | 2.0 s | 3.0 s |

Valgono solo sulla macchina di riferimento: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, due processori, 4 GiB di memoria, un heap massimo di 2 GiB e G1. Lì, un risultato oltre un limite fa fallire la misura. Altrove il rapporto dice `informational`.

Per vedere dove una compilazione spende il suo tempo, usa `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` misura invece il codice generato. Confronta il modo naturale di scrivere qualcosa con un ciclo scritto a mano; un rapporto vicino a 1 significa che il modo naturale non costa nulla:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Il server web ha script propri, per confrontarne la velocità con nginx e per tenerlo ore sotto carico: vedi [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) confronta piccoli programmi con gli stessi in Go e Rust.

<!-- en: b0d46fb087 -->
## Risoluzione dei problemi

| Messaggio | Che cosa fare |
|---|---|
| `run this from the root of the checkout` | Entra con `cd` nella directory che contiene `build.on` |
| `Missing offline dependency` | Esegui una volta senza `--offline` |
| `HTTP 429 fetching ...` | Maven Central sta limitando il tuo indirizzo; riprova più tardi |
| `Unexpected contents: ...` | Elimina il file indicato e ripeti la build |
| `UnsupportedClassVersionError` | `java -version` mostra un JDK precedente al 17; su macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Prossimi passi

- [Guida allo sviluppo](development.md) - Contribuire a Onion
- [Architettura del compilatore](../reference/compiler-architecture.md) - Il funzionamento interno
- [Test](development.md#testing-strategy) - Scrivere i test
