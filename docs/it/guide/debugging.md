<!-- en: 6e6b808c1d -->
# Debug

Parti da ciò che dice il report di errore. Poi stampa, e solo alla fine ferma il programma con un debugger.

<!-- en: cd37de43b2 -->
## Leggere il report

Uno script indica la riga che ha fallito e la mostra. Lo fa anche `onion run`, con le chiamate che vi hanno portato:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Hai eseguito | Per la traccia completa |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | la riga che ha fallito è nel report; `--verbose` mostra anche ciò che i test hanno stampato |
| `java -jar app.jar` | viene sempre stampata |

In una traccia, cerca i tuoi file:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Le funzioni di `cart.on` sono nella classe `cartMain`. Il codice di una lambda ha una classe propria, come `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Stampare e registrare

- **`println(x)`** è veloce. Record, liste e map mostrano il loro contenuto.
- **`Log::debug("cache", ["size": n])`** può restare nel programma. Stampa solo con `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Chiedere un tipo

Quando il compilatore non è d'accordo con te su un tipo, chiediglielo. `:type` nella REPL non esegue il codice:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Un editor con il [language server](../tools/language-server.md) lo mostra quando punti un nome.

<!-- en: 3df8af2856 -->
## Vedere le variabili senza procedere passo passo

`onion debug` esegue il programma una volta e scrive un report. Nessuno deve stare davanti a un debugger, quindi va bene per un agente di IA, per un log e quando hai fretta. Un'eccezione arriva con le variabili di ogni chiamata:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Per vedere come si è arrivati a un valore, segui una funzione. Ogni riga mostra che cosa ha cambiato:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Vuoi | Opzione |
|---|---|
| Le variabili a una riga o in una funzione | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Solo il passaggio interessante | `--at "7 if sum > 100"` |
| Alcune espressioni invece di tutte le variabili | `--at 7 --show "i.name()" --show "sum / 2"` |
| Ogni riga di una funzione | `--trace total` |
| Anche le eccezioni che il programma cattura | `--caught` |
| Più dei primi 5 passaggi in un punto | `--hits 50` |
| Una risposta prima di 60 secondi | `--timeout 5` |

- **Funziona con** uno script, con un progetto usando `onion debug run -- <arguments>`, e con i suoi test usando `onion debug test <name>`. Le opzioni vanno prima di queste parole.
- **Un programma che non termina** viene fermato al limite. Il report dice allora dove si trova ogni thread, con le sue variabili, e in un deadlock chi tiene il lock.
- **Ciò che il programma stampa** compare al suo posto tra le fermate, dopo `out|` o `err|`. Di un output lungo si conservano le prime e le ultime righe.
- **Mostrare un valore** esegue il suo `toString()`. Anche un `--show` o un `if` può chiamare i metodi del programma.
- **Il codice di uscita** è `0` quando il programma ha potuto essere eseguito. Quello del programma è nell'ultima riga.

<!-- en: 10c394a06e -->
## Fermarsi a una riga

In VS Code con l'[estensione Onion](../tools/language-server.md#vscode-integration), fai clic nel margine accanto alla riga e premi F5. Il programma si ferma lì e mostra le sue variabili.

Altri editor che parlano il Debug Adapter Protocol, come Neovim o Emacs, possono fare lo stesso. [Configurali](../tools/language-server.md#debugging) con `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Con jdb

Qualsiasi debugger per la JVM può fermare un programma Onion e mostrarne le variabili. Avvia il programma in modo che ne attenda uno:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Collegati da un altro terminale. `jdb` è incluso nel JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Comando | Effetto |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | imposta un breakpoint, per riga o per metodo |
| `locals`, `print i` | mostra le variabili, o un solo valore |
| `next`, `step`, `cont` | va alla riga successiva, entra in una chiamata o prosegue |
| `catch java.lang.IllegalArgumentException` | si ferma dove viene lanciata |

- Per un jar, passa la stessa opzione a Java: `java -agentlib:jdwp=... -jar app.jar`.
- Esegui `unset ONION_JAVA_OPTS` quando hai finito. Altrimenti ogni comando `onion` attende un debugger.
- **Mantieni l'indirizzo `127.0.0.1`.** Chiunque raggiunga la porta può eseguire codice a tuo nome.

<!-- en: 6fdef30d5e -->
## Un programma bloccato o lento

Gli strumenti del JDK funzionano su un programma Onion in esecuzione:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` nomina le tue funzioni e righe, come una traccia. Eseguilo due volte a qualche secondo di distanza: una riga presente entrambe le volte è dove il programma sta aspettando.

Per vedere dove va il tempo, registralo con Flight Recorder e apri il file in [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Per misurare una sola parte, usa `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Solo in produzione

- Registra con dei campi, così puoi cercare: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` assegna un `id` a ogni richiesta. La riga di un'eccezione ha lo stesso.
- [Esecuzione in produzione](production.md) tratta log, metriche e controlli di salute.

<!-- en: e5c4aa8ce5 -->
## Il compilatore sbaglia

Se va in crash, o un programma fa qualcosa di diverso da ciò che dice il sorgente, è un bug di Onion. Riduci il programma al minimo e [segnalalo](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Prossimi passi

- [Esecuzione di script](../tools/script-runner.md) - Tutte le opzioni di `onion`
- [Codici di errore](../reference/error-codes.md) - Che cosa significa un errore di compilazione
