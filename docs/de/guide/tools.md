<!-- en: 46413d8519 -->
# Tools und Berechtigungen

Ein `tool` ist eine Funktion mit einer Grenze: Es sagt vorab, was es mit der Welt außerhalb des Programms tun darf, und der Compiler sorgt dafür, dass es sich daran hält.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

Die Klausel `requires` zählt *Berechtigungen* auf: Effekte, die der Rumpf auslösen darf, jeweils auf Wunsch an den Parameter gebunden, über den er wirkt. Löst der Rumpf oder irgendetwas, das er auch nur indirekt aufruft, einen Effekt aus, den die Klausel nicht deklariert, lässt sich das Programm nicht kompilieren.

<!-- en: 4fc16c5691 -->
## Die Abmachung: überall Inferenz, Deklaration an der Grenze

Gewöhnliche Funktionen tragen niemals Effektangaben. Der Compiler leitet her, was jede von ihnen tun kann, indem er ihren Rumpf ansieht und die Ergebnisse über Aufrufe hinweg vereinigt (die [Referenz der Effekte](../reference/effects.md) beschreibt das Vokabular und die Analyse). Sie deklarieren Effekte an genau einer Stelle, der Grenze eines `tool`, und die Prüfung vergleicht die Deklaration mit dem Hergeleiteten:

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

Es gibt keine Effektpolymorphie, keine Effektvariablen in gewöhnlichen Signaturen und keine Handler. Diese Zurückhaltung ist Absicht: Es geht um ein prüfbares Versprechen am Rand eines Programms, nicht um ein Effektsystem für die ganze Sprache.

<!-- en: 26be005acf -->
## Wie ein Verstoß aussieht

Ein Tool, das nur `read` deklariert und dann schreibt, lässt sich nicht kompilieren. Die Meldung nennt den Effekt, die aufgerufene Methode und genau den Aufruf, der ihn verursacht hat:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

Die Prüfung ist auch in der anderen Richtung ehrlich. Eine Berechtigung, die der Rumpf gar nicht ausüben kann, ist ein Fehler und kein Schmuck: Ein Tool, das `net` angibt und nie das Netz berührt, deklariert zu viel und erhält `E0078`. Eine Berechtigung, die nicht zum Vokabular gehört oder einen Parameter nennt, den das Tool nicht hat, ist `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` muss zugegeben und darf nicht weggedacht werden

Eine Java-Methode, für die die Effekttabelle nicht bürgen kann, hat *unbekannte* Effekte; keine Tabelle wird je das JDK und jedes Jar im Klassenpfad abdecken. Unbekanntes zu verbieten würde das Zusammenspiel mit Java zerstören; es für harmlos zu halten würde die Garantie zur Lüge machen. Deshalb breitet sich `unknown` aus wie jeder andere Effekt und muss an der Grenze ausdrücklich zugegeben werden:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Ohne die Klausel erhält die Aufrufstelle `E0077` mit dem Namen `unknown`. Mit ihr ist der Vertrag des Tools wahr: „Das hier tut etwas, das die Analyse nicht eingrenzen kann.“

<!-- en: e5539d9ba4 -->
## Was ein Tool zur Laufzeit kostet: nichts

Effekte werden bei der Typprüfung geprüft und dort gelöscht. Ein `tool` wird zu genau demselben Bytecode kompiliert wie die gleichwertige Funktion; die Tests des Compilers sichern das ab, indem sie beide disassemblieren und Anweisung für Anweisung vergleichen. Die Grenze ist ein Versprechen zur Kompilierzeit und keine Sandbox zur Laufzeit: Ein Tool aufzurufen kostet nichts, und zur Laufzeit verhindert es nichts. Was es garantiert, ist enger und nützlicher: *Ein Tool, das sich kompilieren lässt, kann nicht heimlich mehr tun, als seine Deklaration sagt*.

<!-- en: 3b0f24eeab -->
## Zwei wissenswerte Einzelheiten

Die Effekte einer Closure werden der Funktion angerechnet, die sie *erzeugt*, nicht der, die sie irgendwann aufruft. Baut ein Tool ein Lambda, das etwas ausgibt, braucht es `console`, auch wenn das Lambda nur anderswo aufgerufen wird: Die Stelle der Erzeugung kann die Prüfung immer sehen.

Außerdem sind `tool` und `requires` kontextabhängige Schlüsselwörter: Nur `tool name(` beginnt eine Deklaration und nur `requires {` die Klausel. Beide bleiben in vorhandenem Code als gewöhnliche Bezeichner verwendbar.

<!-- en: 724fefb8fb -->
## Von der Deklaration zur Kommandozeile

Ein Skript, das auf oberster Ebene Tools deklariert und weder ein eigenes `main` noch Anweisungen auf oberster Ebene hat, *ist* ein Kommandozeilenprogramm. Der Compiler leitet alles aus den Deklarationen ab. Hier nimmt `ingest` zusätzlich `count: Int = 3` und `loud: Boolean = false` entgegen und deklariert `console`:

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

Der Vertrag ist die einzige Quelle. `--contract` gibt ihn unverändert aus, damit ein Agent ihn lesen kann; `--help`, das Parsen der Optionen, die Typumwandlung und die Fehlermeldungen werden zur Laufzeit daraus abgeleitet, und der typisierte Aufruf Ihres Tools entsteht beim Kompilieren aus derselben Deklaration. Pflichtparameter sind Positionsargumente; Parameter mit Vorgabewert werden zu Optionen `--name` (`--count 5` oder `--count=5`), bei `Boolean` zu Schaltern. Ein Parameter in camelCase hört auf seine Option in kebab-case ebenso wie auf seinen eigenen Namen: `maxRows` ist `--max-rows` oder `--maxRows`, und `--help` zeigt die Form in kebab-case; zwei Parameter, die sich eine Option teilen würden (`parseURL` und `parseUrl`), sind ein Kompilierfehler (`E0093`). Ein Vorgabewert, der auf der Kommandozeile fehlt, wird als der ursprüngliche Ausdruck in der Sprache ausgewertet; er nimmt nie den Umweg über eine Zeichenkette.

Hinter `--help` und den Optionen steht erzeugter Code, der `onion.Cli` aufruft, ein tiefer liegendes Laufzeitmodul, das Sie auch direkt verwenden können; siehe [Modul `Cli`](../reference/stdlib.md#cli-module) in der Referenz der Standardbibliothek.

Ein Vorgabewert, der kein Literal ist (etwa `= retries() + 1`), hat keinen Wert, den der Vertrag nennen könnte. Sein Eintrag trägt daher `"defaultComputed":true` statt eines Schlüssels `"default"`. `--help` beschreibt ihn als `(default: computed at call time)`, und `--plan` meldet einen nicht angegebenen Operanden an einem solchen Parameter als berechneten Vorgabewert, statt einen Wert zu erfinden oder wegzulassen: dieselbe Ehrlichkeitsregel, die `--plan` auch sonst überall anwendet.

Ein alleinstehendes `--` beendet die Optionen: Alles danach ist ein Wert, wie auch immer es geschrieben ist. So kann ein Tool ein Argument erhalten, das mit `--` beginnt. Die drei Modusoptionen (`--help`, `--contract`, `--plan`) schließen einander aus, und zwei davon anzugeben ist ein Fehler und keine stille Auswahl. Toolnamen müssen verschieden sein (`E0082`), denn der Name ist das einzige Auswahlmittel, das eine Kommandozeile hat.

Fehlschläge sind Exit-Codes und kein `System.exit`: Ein fehlendes Positionsargument, ein Wert, der nicht zum deklarierten Typ passt, oder eine unbekannte Option geben jeweils eine Meldung aus, die das Argument und den erwarteten Typ nennt, und `main` liefert `1`. Deklariert ein Skript mehrere Tools, wählt das erste Argument eines über den Namen aus, wie ein Unterbefehl, und der Vertrag enthält einen Eintrag je Tool.

Der Rückgabetyp eines Tools bestimmt, was es ausgibt, und seinen Exit-Code:

| Rückgabetyp | Exit-Code | Ausgabe |
|-------------|-----------|--------|
| `Int` | der zurückgegebene Wert (das Betriebssystem behält die unteren 8 Bit, `256` endet also mit `0`) | keine |
| `void` | `0` | keine |
| alles andere (`String`, `Long`, `Boolean`, ein Record usw.) | `0` | der Wert, in einer Zeile auf der Standardausgabe |

Ein `Int` ist also ein Status und keine Antwort: `return lines.size` in einem zählenden Tool gibt nichts aus und endet mit einem Code ungleich null, was eine Shell oder ein CI-Schritt als Fehlschlag liest. Geben Sie die Antwort selbst aus und liefern Sie `0`:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Jeder Parameter jedes `tool` muss einen Typ haben, der sich aus der Kommandozeile umwandeln lässt (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, ein Enum oder eine `List` davon), denn es gibt keinen allgemeinen Weg, einen beliebigen Typ aus einer Zeichenkette zu lesen. Ein `tool` mit einem Parameter eines anderen Typs (etwa eines Records) lässt sich nicht kompilieren. Die Meldung nennt das Tool und den Parameter, statt stillschweigend ein Skript zu erzeugen, das es nie aufruft.

Ein Enum-Parameter nimmt den Namen einer seiner Konstanten, in Groß- oder Kleinbuchstaben:

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

Das Enum muss im Modul des Tools deklariert sein, in einer beliebigen seiner Dateien, und seine Konstanten dürfen keine `case` sein. `--help` zählt die Konstanten auf, und der Vertrag enthält sie als `"choices"`.

Eine `List` nimmt mehrere Werte auf. Ohne Standardwert nimmt sie alle übrigen Argumente; mit einem ist sie eine Option, die sich wiederholen lässt:

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

Eine Liste ohne Standardwert muss der letzte Pflichtparameter sein. Ihr Eintrag im Vertrag enthält neben dem Typ `"element":"String","repeated":true`.

Die Zeile mit den Berechtigungen in `--help` und das Feld `capabilities` im Vertrag sind keine Dokumentation, sondern die geprüfte Deklaration aus dem Abschnitt oben. Was das Tool laut Vertrag tun darf, ist das, was es nachweislich nicht überschreiten kann.

<!-- en: b7656a8a2d -->
## `--plan`: was ein Lauf täte, ohne es zu tun

Hier zahlen sich geprüfte Berechtigungen aus. Da der Compiler weiß, was der Rumpf tun kann, kann die Kommandozeile melden, was ein *bestimmter Aufruf* täte, also die deklarierten Effekte mit den tatsächlichen Argumentwerten, und sich beenden, ohne etwas davon auszuführen:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Eine Berechtigung bindet einen Effekt an einen *Parameter*. `write derived from dst = …` sagt also, dass über `dst` geschrieben wird, und nicht, dass der Lauf genau diesen Pfad berührt, denn der Rumpf darf daraus auch `dst + ".1"` bilden. Argumente werden genau wie bei einem echten Lauf geparst: Ein falscher Wert lässt den Plan ebenso scheitern wie den Lauf, und ein Operand, der bei seiner Vorgabe bleibt, zeigt den Vorgabewert aus dem Vertrag. Die Ehrlichkeitsregeln sind in beide Richtungen streng. Ein Umgebungseffekt (`console`, `clock`, `env`, `rand`) wird nur genannt. Ein Operand, den die Analyse keinem Parameter zuordnen kann, wird als `(operand not statically known)` gemeldet und nie geraten. Und ein Rumpf mit `unknown` sagt das deutlich:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Ein Plan, der stillschweigend wegließe, was er nicht beschreiben kann, wäre schlimmer als gar kein Plan. Das macht den Probelauf *vertrauenswürdig* statt dekorativ: Eine aus einer Signatur abgeleitete Kommandozeile ist nichts Besonderes; ein Plan aus den geprüften Effekten setzt voraus, dass man weiß, was der Rumpf tut.

<!-- en: 31469c8a36 -->
### Operanden, die im Quelltext stehen

Eine Berechtigung ohne Parameter (`net`, `exec`, `env`, `read`, `write`) ist an keinen gebunden, doch ihr Operand steht oft als Literal im Quelltext: der Host der API, der externe Befehl, den ein Tool startet, die Umgebungsvariable, die es liest. `--plan` gibt sie aus:

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Der Compiler liest aus jedem Aufruf, den das Tool erreichen kann (sein Rumpf, die Closures, die er erzeugt, und die Methoden des Programms selbst, die er direkt oder indirekt aufruft):

| Effekt | Gezeigter Operand | Gelesen aus |
|--------|---------------|-----------|
| `net` | der Host (und der Port) | der URL von `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (über die Builder-Schritte bis `send()`), einer `http"…"`-Ressource, `Net::connect` |
| `exec` | der Befehl, mit `…` für jedes Argument, das kein Literal ist | den Wörtern des Befehls bei `Proc::capture`/`run`/`exec` oder denen nach dem Verzeichnis bei `captureIn`/`runIn`/`execIn` |
| `env` | der Name der Variablen | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | der Pfad | dem Pfadargument der Operationen von `Files` und von `download`, einer `file"…"`-Ressource |

Ein Operand gilt als bekannt, wenn er ein Zeichenkettenliteral ist; eine Verkettung oder Interpolation, die mit einem Literal *beginnt* (`"https://api.github.com/search?q=" + q`; aus einem solchen Anfang wird nur der Host einer URL gelesen, und nur, wenn das Literal über ihn hinausreicht); ein lokales `val`, dem einmal eines von beiden zugewiesen wurde; oder `System::getenv("NAME")`, das als `$NAME` erscheint (eine Webhook-URL in einer Umgebungsvariablen erscheint als `net $SLACK_WEBHOOK_URL`). Benutzerangaben in einer URL (`user:password@`) werden nie ausgegeben. Jeder Operand erhält eine eigene Zeile mit wiederholtem Effektnamen, in der Reihenfolge, in der die Aufrufe gefunden werden: zuerst der Rumpf des Tools selbst, dann die Methoden, die er aufruft.

Eine `exec`-Zeile zeigt den ganzen Befehl: Literale unverändert und `…` anstelle jedes Arguments, das kein genaues Literal ist (ein Parameter, eine Schleifenvariable, `"updated:>=" + since`); mehrere hintereinander werden zu einem. So erscheint `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` im Plan als `exec    gh … list --repo onion-lang/onion`, und daher stammt die Zeile von `digest.on` oben. Ein Befehl mit mehr als 72 Zeichen wird gekürzt und endet mit `…`; ein Argument mit Leerraum oder Anführungszeichen steht in einfachen Anführungszeichen. Derselbe Befehl aus zwei Aufrufstellen wird nur einmal aufgeführt.

Die Liste ist eine **untere Schranke**. Alles andere (ein Parameter, ein `var`, ein zur Laufzeit berechneter Wert, ein Literal, das an den Parameter einer Hilfsfunktion geht, denn Argumente werden nicht in die aufgerufene Funktion verfolgt) wird nicht geraten. Hat eine Aufrufstelle eines Effekts einen Operanden, den die Analyse nicht lesen konnte, folgt auf die bekannten Operanden eine Zeile `(operand not statically known)` für denselben Effekt. So sieht eine unvollständige Liste nie vollständig aus. Bei einer an einen Parameter gebundenen Berechtigung (`write(out)`) bleibt die Zeile mit `derived from` unverändert; Literale desselben Effekts an anderen Stellen des Rumpfs stehen darunter.

Dieselben Angaben erscheinen in `--contract` als ein zusätzlicher Schlüssel je Tool, nur vorhanden, wenn etwas bekannt ist; jeder bestehende Schlüssel behält Wert und Position:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` ist `true`, wenn mindestens eine Aufrufstelle dieses Effekts einen Operanden hatte, den die Analyse nicht bestimmen konnte. Ein `exec`-Eintrag enthält außerdem `commands`, die vollständige Argumentliste jeder Aufrufstelle, mit `null` für ein Argument, das kein Literal ist; `known` bleibt die Liste der Befehlsnamen:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Bibliotheken können ihre eigenen Aufrufe einordnen

Ein Aufruf in ein Bibliotheks-Jar ist `unknown`, solange nichts anderes gesagt wird, und sagen kann es die Bibliothek selbst. Ein Jar im Klassenpfad der Kompilierung (`-classpath`, eine Direktive `//> using dep`, die `[dependencies]` eines Projekts) darf unter `META-INF/onion/effect-table.txt` eine Effekttabelle mitbringen, im Format der eingebauten Tabelle und auf Wunsch mit einem festen Operanden je Effekt:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Mit diesem Jar im Klassenpfad deklariert ein Tool, das `Llm::ask(...)` aufruft, `requires { net, env, console }`, ganz ohne `unknown`, und sein Plan nennt den Host und die Variable, obwohl keiner von beiden im Skript vorkommt:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Die festen Operanden kommen auch in `staticOperands` von `--contract` hinzu, neben den aus Literalen gelesenen. Eine Bibliothek darf nur Klassen einordnen, deren Klassendatei in ihrem eigenen Jar liegt (andere Zeilen werden mit der Warnung W0018 ignoriert); bei Klassen aus `onion.*` und `java.*` gewinnt immer der eingebaute Eintrag; ordnen zwei Jars dieselbe Klasse ein, gilt das im Klassenpfad frühere; und eine Tabelle, die sich nicht parsen lässt, wird ganz ignoriert, mit der Warnung W0017, die Jar und Zeile nennt. Die [Referenz der Effekte](../reference/effects.md) enthält die vollständige Zeilengrammatik und die Regeln.
