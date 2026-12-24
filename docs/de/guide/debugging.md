<!-- en: 6e6b808c1d -->
# Debuggen

Beginnen Sie mit dem, was der Fehlerbericht sagt. Geben Sie dann Werte aus, und halten Sie das Programm erst danach mit einem Debugger an.

<!-- en: cd37de43b2 -->
## Den Bericht lesen

Ein Skript nennt die fehlgeschlagene Zeile und zeigt sie. `onion run` ebenso, mit den Aufrufen, die dorthin geführt haben:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Sie haben ausgeführt | Für den ganzen Stacktrace |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | die fehlgeschlagene Zeile steht im Bericht; `--verbose` zeigt auch, was die Tests ausgegeben haben |
| `java -jar app.jar` | er wird immer ausgegeben |

Suchen Sie in einem Stacktrace nach Ihren eigenen Dateien:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Die Funktionen aus `cart.on` stehen in der Klasse `cartMain`. Der Code eines Lambdas hat eine eigene Klasse, etwa `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Ausgeben und protokollieren

- **`println(x)`** geht am schnellsten. Records, Listen und Maps zeigen ihren Inhalt.
- **`Log::debug("cache", ["size": n])`** darf im Programm bleiben. Es gibt nur mit `ONION_LOG=debug` etwas aus.

<!-- en: 1b3274d04f -->
## Nach einem Typ fragen

Wenn der Compiler bei einem Typ anderer Meinung ist als Sie, fragen Sie ihn. `:type` in der REPL führt den Code nicht aus:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Ein Editor mit dem [Language Server](../tools/language-server.md) zeigt den Typ, wenn Sie auf einen Namen zeigen.

<!-- en: 3df8af2856 -->
## Variablen sehen, ohne schrittweise vorzugehen

`onion debug` führt das Programm einmal aus und schreibt einen Bericht. Niemand muss vor einem Debugger sitzen, daher eignet es sich für einen KI-Agenten, für ein Log und wenn es eilt. Eine Exception kommt mit den Variablen jedes Aufrufs:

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

Um zu sehen, wie ein Wert zustande kam, verfolgen Sie eine Funktion. Jede Zeile zeigt, was sie geändert hat:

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

| Sie möchten | Option |
|---|---|
| Die Variablen an einer Zeile oder in einer Funktion | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Nur den interessanten Durchlauf | `--at "7 if sum > 100"` |
| Einige Ausdrücke statt aller Variablen | `--at 7 --show "i.name()" --show "sum / 2"` |
| Jede Zeile einer Funktion | `--trace total` |
| Auch die Exceptions, die das Programm abfängt | `--caught` |
| Mehr als die ersten 5 Durchläufe einer Stelle | `--hits 50` |
| Eine Antwort früher als nach 60 Sekunden | `--timeout 5` |

- **Es funktioniert mit** einem Skript, mit einem Projekt über `onion debug run -- <arguments>` und mit dessen Tests über `onion debug test <name>`. Optionen stehen vor diesen Wörtern.
- **Ein Programm, das nicht endet,** wird an der Zeitgrenze angehalten. Der Bericht sagt dann, wo jeder Thread steht, mit seinen Variablen, und bei einem Deadlock, wer die Sperre hält.
- **Was das Programm ausgibt,** steht an seinem Platz zwischen den Haltepunkten, nach `out|` oder `err|`. Von einer langen Ausgabe bleiben die ersten und die letzten Zeilen erhalten.
- **Beim Anzeigen eines Werts** läuft dessen `toString()`. Auch ein `--show` oder ein `if` kann Methoden des Programms aufrufen.
- **Der Exit-Code** ist `0`, wenn das Programm ausgeführt werden konnte. Der des Programms selbst steht in der letzten Zeile.

<!-- en: 10c394a06e -->
## An einer Zeile anhalten

Klicken Sie in VS Code mit der [Onion-Erweiterung](../tools/language-server.md#vscode-integration) in den Rand neben der Zeile und drücken Sie F5. Das Programm hält dort an und zeigt seine Variablen.

Andere Editoren, die das Debug Adapter Protocol beherrschen, etwa Neovim oder Emacs, können das auch. [Richten Sie es ein](../tools/language-server.md#debugging) mit `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Mit jdb

Jeder JVM-Debugger kann ein Onion-Programm anhalten und seine Variablen zeigen. Starten Sie das Programm so, dass es auf einen wartet:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Verbinden Sie sich von einem anderen Terminal aus. `jdb` gehört zum JDK:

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

| Befehl | Wirkung |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | setzt einen Haltepunkt, nach Zeile oder nach Methode |
| `locals`, `print i` | zeigt die Variablen oder einen einzelnen Wert |
| `next`, `step`, `cont` | geht zur nächsten Zeile, in einen Aufruf hinein oder läuft weiter |
| `catch java.lang.IllegalArgumentException` | hält dort an, wo sie geworfen wird |

- Übergeben Sie bei einem Jar dieselbe Option an Java: `java -agentlib:jdwp=... -jar app.jar`.
- Führen Sie `unset ONION_JAVA_OPTS` aus, wenn Sie fertig sind. Sonst wartet jeder `onion`-Befehl auf einen Debugger.
- **Behalten Sie die Adresse `127.0.0.1` bei.** Wer den Port erreicht, kann unter Ihrem Namen Code ausführen.

<!-- en: 6fdef30d5e -->
## Ein Programm hängt oder ist langsam

Die Werkzeuge des JDK funktionieren mit einem laufenden Onion-Programm:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` nennt Ihre Funktionen und Zeilen wie ein Stacktrace. Rufen Sie es zweimal im Abstand einiger Sekunden auf: Die Zeile, die beide Male dasteht, ist die, an der das Programm wartet.

Um zu sehen, wohin die Zeit geht, zeichnen Sie den Lauf mit Flight Recorder auf und öffnen die Datei in [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Um einen einzelnen Teil zu messen, verwenden Sie `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Nur im Produktivbetrieb

- Protokollieren Sie mit Feldern, damit Sie suchen können: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` gibt jeder Anfrage eine `id`. Die Zeile einer Exception trägt dieselbe.
- [Im Produktivbetrieb](production.md) behandelt Logs, Metriken und Health-Checks.

<!-- en: e5c4aa8ce5 -->
## Der Compiler liegt falsch

Wenn er abstürzt oder ein Programm etwas anderes tut, als sein Quelltext sagt, ist das ein Fehler in Onion. Kürzen Sie das Programm so weit wie möglich und [melden Sie ihn](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Nächste Schritte

- [Skriptstarter](../tools/script-runner.md) - Alle Optionen von `onion`
- [Fehlercodes](../reference/error-codes.md) - Was ein Kompilierfehler bedeutet
