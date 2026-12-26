<!-- en: 46413d8519 -->
# Tool e capacità

Un `tool` è una funzione con un confine: dice in anticipo che cosa può fare al mondo fuori dal programma, e il compilatore glielo fa rispettare.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

La clausola `requires` elenca le *capacità*: gli effetti che il corpo può eseguire, ciascuno eventualmente legato al parametro su cui agisce. Se il corpo, o qualsiasi cosa chiami anche indirettamente, esegue un effetto che la clausola non dichiara, il programma non compila.

<!-- en: 4fc16c5691 -->
## Il patto: deduzione ovunque, dichiarazione al confine

Le funzioni ordinarie non portano mai annotazioni di effetto. Il compilatore deduce che cosa può fare ciascuna guardando il corpo e unendo le chiamate (il [riferimento degli effetti](../reference/effects.md) descrive il vocabolario e l'analisi). Dichiari gli effetti in un solo posto, il confine di un `tool`, e il controllo confronta la dichiarazione con ciò che è stato dedotto:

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

Non c'è polimorfismo degli effetti, non ci sono variabili di effetto nelle firme ordinarie, né handler. Questa moderazione è voluta: lo scopo è una promessa verificabile al bordo di un programma, non un sistema di effetti per tutto il linguaggio.

<!-- en: 26be005acf -->
## Che aspetto ha una violazione

Un tool che dichiara solo `read` e poi scrive non compila, e la diagnostica nomina l'effetto, la funzione chiamata e la chiamata esatta che l'ha introdotto:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

Il controllo è onesto anche nell'altra direzione. Una capacità che il corpo non può esercitare è un errore, non una decorazione: un tool che dichiara `net` e non tocca mai la rete dichiara troppo, e riceve `E0078`. Una capacità che non è nel vocabolario, o che nomina un parametro che il tool non ha, è `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` va ammesso, non ignorato

Un metodo Java per cui la tabella degli effetti non può garantire ha effetti *sconosciuti*: nessuna tabella coprirà mai il JDK più ogni jar di un classpath. Trattare lo sconosciuto come vietato ucciderebbe l'interoperabilità; trattarlo come innocuo renderebbe falsa la garanzia. Perciò `unknown` si propaga come ogni altro effetto e va ammesso esplicitamente al confine:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Senza la clausola, il punto della chiamata riceve `E0077` che nomina `unknown`. Con la clausola, il contratto del tool è veritiero: "questo fa qualcosa che l'analisi non può delimitare."

<!-- en: e5539d9ba4 -->
## Quanto costa un tool in esecuzione: niente

Gli effetti vengono controllati durante il controllo dei tipi e lì cancellati. Un `tool` compila esattamente nel bytecode della funzione equivalente: la suite di test del compilatore lo garantisce disassemblando entrambi e confrontandoli istruzione per istruzione. Il confine è una promessa in compilazione, non una sandbox in esecuzione: chiamare un tool non costa nulla, e in esecuzione non blocca nulla. Ciò che garantisce è più ristretto e più utile: *un tool che compila non può fare di nascosto più di quanto dice la sua dichiarazione*.

<!-- en: 3b0f24eeab -->
## Due dettagli da conoscere

Gli effetti di una closure sono attribuiti alla funzione che la *crea*, non a quella che alla fine la invoca. Se un tool costruisce una lambda che stampa, il tool ha bisogno di `console` anche se la lambda viene invocata solo altrove: il punto di creazione è quello che il controllo può sempre vedere.

Inoltre `tool` e `requires` sono parole chiave soft: solo `tool name(` apre una dichiarazione e solo `requires {` apre la clausola, quindi entrambe restano utilizzabili come normali identificatori nel codice esistente.

<!-- en: 724fefb8fb -->
## Dalla dichiarazione alla riga di comando

Uno script che al primo livello dichiara dei tool, e non ha né un proprio `main` né istruzioni di primo livello, *è* un programma a riga di comando. Il compilatore ricava tutto dalle dichiarazioni. Qui `ingest` accetta anche `count: Int = 3` e `loud: Boolean = false`, e dichiara `console`:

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

Il contratto è l'unica fonte. `--contract` lo stampa alla lettera perché un agente possa leggerlo; `--help`, l'analisi dei flag, la conversione dei tipi e i messaggi di errore ne derivano tutti in esecuzione, e la chiamata tipizzata al tuo tool deriva dalla stessa dichiarazione in compilazione. I parametri obbligatori sono posizionali; quelli con valore predefinito diventano flag `--name` (`--count 5` o `--count=5`); i `Boolean` diventano interruttori. Un parametro in camelCase risponde al flag in kebab-case oltre che al proprio nome: `maxRows` è `--max-rows` o `--maxRows`, e `--help` mostra la forma kebab-case; due parametri che condividerebbero un flag (`parseURL` e `parseUrl`) sono un errore di compilazione (`E0093`). Un valore predefinito assente dalla riga di comando viene valutato come l'espressione originale, nel linguaggio: non passa mai per una stringa.

L'analisi e la conversione dei tipi dietro `--help` e i flag sono codice generato che chiama `onion.Cli`, un modulo di livello più basso utilizzabile anche direttamente: vedi [Modulo `Cli`](../reference/stdlib.md#cli-module) nel riferimento della libreria standard.

Un valore predefinito che non è un letterale (per esempio `= retries() + 1`) non ha un valore che il contratto possa citare, quindi la sua voce porta `"defaultComputed":true` invece della chiave `"default"`. `--help` lo descrive come `(default: computed at call time)`, e `--plan` segnala un operando non impostato legato a un tale parametro come valore predefinito calcolato, invece di inventare o omettere un valore: la stessa regola di onestà che `--plan` applica ovunque.

Un `--` da solo chiude le opzioni: tutto ciò che segue è un valore, comunque sia scritto, quindi puoi passare a un tool un argomento che inizia con `--`. I tre flag di modalità (`--help`, `--contract`, `--plan`) si escludono a vicenda, e passarne due è un errore, non una scelta silenziosa. I nomi dei tool devono essere distinti (`E0082`), perché il nome è l'unico selettore che ha una riga di comando.

Gli errori sono codici di uscita, non `System.exit`: un argomento posizionale mancante, un valore che non si legge come il tipo dichiarato o un'opzione sconosciuta stampano ciascuno un messaggio con l'argomento e il tipo atteso, poi `main` restituisce `1`. Quando uno script dichiara più tool, il primo argomento ne sceglie uno per nome, come un sottocomando, e il contratto ha una voce per ogni tool.

Il tipo restituito da un tool decide che cosa stampa e il codice di uscita:

| Tipo restituito | Codice di uscita | Output |
|-------------|-----------|--------|
| `Int` | il valore restituito (il sistema operativo ne tiene gli 8 bit bassi, quindi `256` esce con `0`) | niente |
| `void` | `0` | niente |
| qualsiasi altro (`String`, `Long`, `Boolean`, un record, ...) | `0` | il valore, su una riga di stdout |

Quindi un `Int` è uno stato, non una risposta: `return lines.size` in un tool che conta non stampa nulla ed esce con un valore diverso da zero, che una shell o un passo di CI legge come errore. Stampa tu la risposta e restituisci `0`:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Ogni parametro di ogni `tool` deve essere di un tipo convertibile dalla CLI: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum o una `List` di questi, perché non c'è un modo generale di leggere un tipo arbitrario da una stringa della riga di comando. Un `tool` con un parametro di un altro tipo (un record, per esempio) non compila, e l'errore nomina il tool e il parametro, invece di compilare in silenzio uno script che non lo chiama mai.

Un parametro enum accetta il nome di una delle sue costanti, in maiuscolo o in minuscolo:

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

L'enum deve essere dichiarato nel modulo del tool, in uno qualsiasi dei suoi file, e le sue costanti non devono essere dei `case`. `--help` elenca le costanti, e il contratto le riporta come `"choices"`.

Una `List` accetta più valori. Senza valore predefinito prende tutti gli argomenti rimasti; con un valore predefinito è un'opzione che si può ripetere:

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

Una lista senza valore predefinito deve essere l'ultimo parametro obbligatorio. La sua voce nel contratto ha `"element":"String","repeated":true` accanto al tipo.

La riga delle capacità in `--help` e il campo `capabilities` nel contratto non sono documentazione: sono la dichiarazione controllata della sezione precedente. Ciò che il contratto dice che il tool può fare è ciò che il compilatore ha dimostrato che non può superare.

<!-- en: b7656a8a2d -->
## `--plan`: che cosa farebbe un'esecuzione, senza farlo

È il guadagno delle capacità controllate. Poiché il compilatore sa che cosa può fare il corpo, la CLI può dire che cosa farebbe *una particolare invocazione*, cioè gli effetti dichiarati con i valori effettivi degli argomenti, e uscire senza eseguirne nessuno:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Una capacità lega un effetto a un *parametro*, quindi `write derived from dst = …` dice che la scrittura passa per `dst`, non che l'esecuzione tocca esattamente quel percorso, perché un corpo è libero di costruirne `dst + ".1"`. Gli argomenti sono letti esattamente come in un'esecuzione vera: un valore errato fa fallire il piano come farebbe fallire l'esecuzione, e un operando lasciato al valore predefinito mostra quello del contratto. Le regole di onestà sono severe in entrambe le direzioni. Un effetto ambientale (`console`, `clock`, `env`, `rand`) è indicato con il solo nome. Un operando che l'analisi non può legare a un parametro è riportato come `(operand not statically known)`, mai indovinato. E un corpo che porta `unknown` lo dice apertamente:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Un piano che omettesse in silenzio ciò che non sa descrivere sarebbe peggio di nessun piano. È questo che rende la prova a vuoto *affidabile* invece che decorativa: una CLI ricavata da una firma è cosa comune; un piano ricavato dagli effetti controllati richiede di sapere che cosa fa il corpo.

<!-- en: 31469c8a36 -->
### Operandi scritti nel sorgente

Una capacità semplice (`net`, `exec`, `env`, `read`, `write`) non è legata a un parametro, ma il suo operando è spesso scritto nel sorgente come letterale: l'host dell'API, il comando che un tool esegue, la variabile d'ambiente che legge. `--plan` li stampa:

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

Il compilatore legge, da ogni chiamata raggiungibile dal tool (il suo corpo, le closure che crea e i metodi del programma stesso che chiama, transitivamente):

| Effetto | Operando mostrato | Letto da |
|--------|---------------|-----------|
| `net` | l'host (e la porta) | l'URL di `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (attraverso i passi del builder fino a `send()`), una risorsa `http"…"`, `Net::connect` |
| `exec` | il comando, con `…` per ogni argomento non letterale | le parole del comando di `Proc::capture`/`run`/`exec`, o quelle dopo la directory per `captureIn`/`runIn`/`execIn` |
| `env` | il nome della variabile | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | il percorso | l'argomento percorso delle operazioni di `Files` e di `download`, una risorsa `file"…"` |

Un operando è noto quando è un letterale stringa; una concatenazione o interpolazione che *inizia* con un letterale (`"https://api.github.com/search?q=" + q`: da un tale prefisso si legge solo l'host di un URL, e solo se il letterale prosegue oltre l'host); un `val` locale assegnato una volta da uno dei due; oppure `System::getenv("NAME")`, mostrato come `$NAME` (l'URL di un webhook tenuto in una variabile d'ambiente viene stampato come `net $SLACK_WEBHOOK_URL`). Le credenziali in un URL (`user:password@`) non vengono mai stampate. Ogni operando ha la propria riga, con il nome dell'effetto ripetuto, nell'ordine in cui si trovano le chiamate: prima il corpo del tool, poi i metodi che chiama.

Una riga `exec` mostra l'intero comando: gli argomenti letterali così come sono, e `…` al posto di ogni argomento che non è un letterale esatto (un parametro, una variabile di ciclo, `"updated:>=" + since`); più argomenti simili di fila si riducono a uno. Perciò `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` nel piano diventa `exec    gh … list --repo onion-lang/onion`, ed è così che `digest.on` qui sopra ottiene la sua riga. Un comando più lungo di 72 caratteri viene tagliato e termina con `…`; un argomento con spazi o virgolette è mostrato tra apici singoli. Lo stesso comando raggiunto da due punti è elencato una volta sola.

L'elenco è un **limite inferiore**. Tutto il resto (un parametro, una `var`, un valore calcolato in esecuzione, un letterale passato al parametro di una funzione ausiliaria, perché gli argomenti non vengono seguiti nella funzione chiamata) non viene indovinato. Quando una chiamata con un effetto ha un operando che l'analisi non ha potuto leggere, gli operandi noti sono seguiti da una riga `(operand not statically known)` per lo stesso effetto, così un elenco parziale non sembra mai completo. Con una capacità legata a un parametro (`write(out)`) la riga `derived from` resta invariata; gli operandi letterali dello stesso effetto altrove nel corpo sono elencati sotto di essa.

Gli stessi fatti compaiono in `--contract` come una chiave in più per ogni tool, presente solo quando si sa qualcosa; ogni chiave esistente mantiene valore e posizione:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` è `true` quando almeno una chiamata con quell'effetto aveva un operando che l'analisi non ha potuto determinare. Una voce `exec` porta anche `commands`, l'elenco completo degli argomenti di ogni chiamata, con `null` per un argomento che non è un letterale; `known` resta l'elenco dei nomi dei comandi:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Le librerie possono classificare le proprie chiamate

Una chiamata a un jar di libreria è `unknown` a meno che qualcosa dica altrimenti, e può dirlo la libreria stessa. Un jar nel classpath di compilazione (`-classpath`, una direttiva `//> using dep`, le `[dependencies]` di un progetto) può includere una tabella degli effetti in `META-INF/onion/effect-table.txt`, nel formato della tabella incorporata, con un operando fisso facoltativo per effetto:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Con quel jar nel classpath, un tool che chiama `Llm::ask(...)` dichiara `requires { net, env, console }`, senza `unknown`, e il suo piano nomina l'host e la variabile anche se nessuno dei due compare nello script:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Gli operandi fissi entrano anche negli `staticOperands` di `--contract`, accanto a quelli letti dai letterali. Una libreria può classificare solo classi il cui file di classe è nel proprio jar (le altre righe sono ignorate, con l'avviso W0018); per le classi `onion.*` e `java.*` vince sempre la voce incorporata; quando due jar classificano la stessa classe, si usa quello che viene prima nel classpath; e una tabella che non si riesce a leggere viene ignorata per intero, con l'avviso W0017 che nomina jar e riga. Il [riferimento degli effetti](../reference/effects.md) contiene la grammatica completa delle righe e le regole.
