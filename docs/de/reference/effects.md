<!-- en: 58942a6267 -->
# Effekte

Ein Effekt ist etwas, das ein Aufruf in der Welt außerhalb des Programms tun kann, etwa eine Datei lesen oder das Netz verwenden. Der Compiler ermittelt die Effekte jeder Methode, und `--effects` gibt sie aus:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` kompiliert und gibt aus. `onion --effects` gibt aus und führt danach das Skript aus.

Diese Seite führt die Effekte auf, sagt, woher sie stammen, und was die Analyse verspricht und was nicht. Ein `tool` deklariert damit, was es tun darf: siehe [Leitfaden zu Tools](../guide/tools.md).

<!-- en: a3866f3c85 -->
## Das Vokabular

Eine Methode hat eine Menge von Effekten. Die leere Menge wird als `pure` ausgegeben.

| Effekt | Was der Aufruf tun kann |
|---|---|
| `read` | Das Dateisystem lesen |
| `write` | In das Dateisystem schreiben. `Files::copy` hat sowohl `read` als auch `write` |
| `net` | Das Netz verwenden, in beiden Richtungen |
| `exec` | Einen Prozess starten, ersetzen oder beenden: `Proc::run`, aber auch `System::exit` |
| `env` | Die Prozessumgebung lesen: Umgebungsvariablen, Systemeigenschaften, Arbeitsverzeichnis, JVM-Statistiken |
| `clock` | Die Uhr lesen oder auf sie warten: `DateTime::now`, `Timing::sleep` |
| `rand` | Aus einer Zufallsquelle ziehen |
| `console` | Standardeingabe, Standardausgabe oder Standardfehlerausgabe verwenden |
| `unknown` | Alles Mögliche: Der Compiler weiß nichts über diesen Aufruf |

Eine Java-Methode, die niemand eingeordnet hat, ist `unknown`, nicht `pure`. Ein `tool` mit einem solchen Aufruf muss `unknown` ausdrücklich erlauben.

Ein weiterer Effekt, `mutate`, ist intern. Er bedeutet, dass der Aufruf in Speicher schreibt, der ihn überdauert: ein Feld, ein Array-Element, eine Collection, ein `StringBuilder`. Es geht um den eigenen Zustand des Programms, deshalb deklariert ein `tool` ihn nie (`requires { mutate }` ist E0079). Ein [Vertragsausdruck](specification.md) darf ihn nicht haben.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Ein Konstruktor, der sein eigenes `this` füllt, verändert nichts, denn noch hält niemand sonst das Objekt. Daher ist `new Counter(1)` `pure`.

<!-- en: 69fa931ead -->
## Woher die Angaben stammen

Der Compiler bringt eine Tabelle mit, `onion/effect-table.txt`. Jede Zeile ordnet eine Methode ein, oder mit `*` eine ganze Klasse. Die Zeile für eine Methode hat Vorrang vor der Zeile für ihre Klasse:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

Die Tabelle umfasst:

- **Die gesamte Standardbibliothek.** Die Klassen mit Effekten sind `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` und `ToolCli`. Unter den eingebauten Erweiterungsmethoden ist `getOrPut` von `Map` (`onion.prelude.Extension$Map_K_V`) `mutate`.
- **Gängige Werte und Collections des JDK** sowie `java.time`, dessen `now`-Methoden `clock` sind.
- **Dateizugriff des JDK**: die Dateiströme und `File` in `java.io` sowie `java.nio.file.Files`. Hüllen wie `BufferedReader` bleiben `unknown`, weil sie einen Socket oder `System.in` umhüllen können.
- **Bekannte JDK-Aufrufe mit Effekten**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep` und `PrintStream`, der Typ von `System::out`.

Für Klassen mit veränderlichem Zustand wie `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` und `StringJoiner` ist `mutate` die Vorgabe. Nur Methoden, die das Objekt bekanntermaßen unverändert lassen, sind als `pure` aufgeführt, ebenso die Konstruktoren. Eine Methode, die ein späteres JDK hinzufügt, ist deshalb nie versehentlich `pure`.

Die Tabelle kennt Typen, keine Objekte. Ein `PrintStream` zählt als `console`, auch wenn er in eine Datei schreibt. Wenn es darauf ankommt, verwenden Sie `Files` und `IO`.

<!-- en: da175cbc5d -->
## Bibliotheken können ihre eigenen Aufrufe einordnen

Das Jar einer Bibliothek kann eine eigene Tabelle im selben Format enthalten, und zwar unter:

```text
META-INF/onion/effect-table.txt
```

Der Compiler liest sie aus jedem Jar im Klassenpfad der Kompilierung: `-classpath`, die `//> using dep`-Zeilen eines Skripts und die `[dependencies]` eines Projekts. Ein `tool`, das die Bibliothek aufruft, deklariert dann die echten Effekte, etwa `requires { net, env }`, statt `unknown`.

Ein Effekt kann einen festen Operanden nennen, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- Der Operand ist alles vom ersten `:` bis zum nächsten `,`, ohne die Leerzeichen am Rand.
- Er darf nicht leer sein, und `pure` und `unknown` nehmen keinen an.
- `--plan` zeigt ihn, und `--contract` führt ihn in `staticOperands` auf, für jeden Aufruf dieser Methode. Er kommt zu den Operanden hinzu, die aus dem Aufruf selbst gelesen werden (siehe [Operanden, die im Quelltext stehen](../guide/tools.md#operands-the-source-spells-out)).

Für die Tabelle einer Bibliothek gelten diese Regeln:

- **Nur die eigenen Klassen.** Eine Zeile zählt nur, wenn die Klassendatei im selben Jar liegt. Andere Zeilen werden ignoriert, mit einer Warnung je Jar, **W0018**.
- **Für `onion.*` und `java.*` hat die eingebaute Tabelle Vorrang.** Eine `onion.*`-Klasse, die die eingebaute Tabelle nicht abdeckt, etwa `onion.llm.Llm`, darf eine Bibliothek trotzdem einordnen.
- **Das erste Jar im Klassenpfad besitzt die Klasse.** Ordnen zwei Jars dieselbe Klasse ein, zählen nur die Zeilen des ersten.
- **Eine fehlerhafte Tabelle wird ganz ignoriert.** Die Warnung **W0017** nennt das Jar und die Zeile. Aufrufe in das Jar sind dann wieder `unknown`, ein `tool`, das es verwendet, scheitert also mit E0077.

Der Compiler liest diese Tabellen nur bei einem Programm, das ein `tool` deklariert, oder mit `--effects`. In Verzeichnisse im Klassenpfad schaut er nicht. `--Wno W0017,W0018` schaltet beide Warnungen aus.

<!-- en: 3b1b297eb1 -->
## Wie die Menge einer Methode berechnet wird

Der Compiler betrachtet jeden Aufruf im Rumpf und vereinigt die Effekte:

- Ein Aufruf in eine Bibliothek bekommt seine Effekte aus der Tabelle.
- Ein Aufruf einer Methode oder eines Konstruktors Ihres Programms bekommt die dafür berechneten Effekte, über beliebig viele Aufrufe hinweg, Rekursion eingeschlossen.
- Ein Aufruf, den beides nicht erklärt, ist `unknown`.

Zwei Fälle überraschen vielleicht:

- **Ein Lambda** zählt für die Methode, die es erzeugt, nicht für die, die es aufruft.
- **Ein Standardargument** zählt für jeden Aufrufer, der es weglässt. Bei `def f(n: Long = System::currentTimeMillis())` ist `f` `pure`, und ein Aufrufer von `f()` hat `clock`.

Das Ergebnis sagt, was eine Methode tun *kann*, nicht, was sie in einem bestimmten Lauf tut. Auch ein Zweig, der nie läuft, zählt. Die Frage lautet: „Was erlaube ich, wenn ich das ausführe?“ Ein Effekt zu viel schadet daher nicht, ein fehlender schon.

<!-- en: 5e3e6e11ef -->
## Was das nicht verspricht

- **Es ist keine Sandbox.** Nichts hindert ein Programm am Laufen. Die Effekte sind dazu da, dass Sie oder ein `tool` entscheiden können, ob es laufen soll.
- **Reflection, Klassenlader und nativer Code werden nicht verfolgt.** Der Aufruf, der sie erreicht, ist `unknown`.
- **Die Tabelle beschreibt die Standardbibliothek, wie sie ausgeliefert wird.** Wenn Sie eine eigene Klasse namens `onion.Files` bereitstellen, gilt für sie trotzdem die Tabelle.
- **Operanden sind unvollständig.** `--plan` zeigt auch Operanden, die sich aus dem Quelltext lesen lassen: den Host einer literalen URL, einen Befehl von `Proc`, den Namen in `System::getenv`, einen literalen Pfad. Ein Operand, der kein Literal ist, erscheint als `(operand not statically known)` und wird nie geraten.
