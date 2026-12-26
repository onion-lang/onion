<!-- en: 592c9d6056 -->
# Script

Onion è fatto per sostituire gli script di shell quando diventano troppo grandi per bash. Questa pagina presenta gli strumenti per gli script dall'inizio alla fine.

<!-- en: 275a0da261 -->
## Eseguire gli script

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Gli script possono usare uno shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

Le istruzioni di primo livello vengono eseguite in ordine; `args` contiene la riga di comando. Gli errori di compilazione terminano con uno stato diverso da zero.

<!-- en: fa4e5194d6 -->
## Argomenti della riga di comando

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Chiedi `flag(..)` e `option(..)` **prima** di `positional()`. `--verbose a.txt` potrebbe essere un flag più un file oppure un'opzione con un valore; il parser decide quando lo chiedi. Se `flag("verbose")` è l'unica domanda, `a.txt` torna in `positional()`. Se leggi prima `positional()`, `a.txt` non c'è ancora.

<!-- en: c64dc96ceb -->
## Eseguire comandi esterni

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

Le varianti `Proc::runIn(dir, ...)` accettano una directory di lavoro. `Proc::command("make").eachLine { l -> ... }` dà l'output man mano che arriva, e `Proc::command("node", "api.js").start()` esegue un comando [accanto allo script](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Domande, colori e avanzamento

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Si comportano bene in una pipe e nella CI: niente colori, niente barra, e una domanda con una risposta preimpostata usa quella. Vedi [il modulo Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## File e glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON e HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` restituisce un valore navigabile: entra negli oggetti e negli array con un indice, poi converti con `asString` / `asInt` / `asDouble` / `asBoolean`; `isNull()` segnala i percorsi mancanti invece di lanciare un'eccezione.

<!-- en: ebf03e4cff -->
## Letterali con prefisso

`re"..."` / `file"..."` / `http"..."` sono letterali stringa GREZZI (le barre inverse restano come sono, senza scrivere `\\d`) che si traducono nelle chiamate `re(...)`, `file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Il letterale e la forma con funzione sono equivalenti, quindi per i valori dinamici basta `file(path)`.

Il prefisso non è limitato a `re`/`file`/`http`: **qualsiasi identificatore** seguito subito da una stringa grezza è un letterale che si traduce in `prefix("...")`. Puoi quindi creare il tuo definendo una funzione con quel nome, senza altri meccanismi:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

L'identificatore deve essere attaccato alle virgolette (`prefix"..."`); con uno spazio (`prefix "..."`) è un normale identificatore seguito da una stringa. Una parola chiave riservata seguita subito da una stringa non cambia: `return"x"` resta `return "x"`, non una chiamata con prefisso. Un prefisso non definito è un normale errore di metodo non trovato, non un errore lessicale.

<!-- en: d2171cc26b -->
## Record con un pattern

Aggiungi un'espressione regolare a un record e dalla sua forma viene derivato un parser tipizzato: i gruppi di cattura vengono convertiti nei tipi dei componenti:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Per sapere perché una riga non è stata letta, invece di ottenere `null`, usa una clausola `shape`. La guida alle shape ha una tabella su [quale usare](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Derivare la serializzazione con `derive!`

`derive!(Json)` / `derive!(Yaml)` generano entrambe le direzioni di un formato dalla forma del record, senza serializzatori scritti a mano. `derive!` è una macro (il `!` segnala l'espansione nel punto d'uso), non una type class. Scrivi con `u.toJson()` e leggi con `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Tutti i formati condividono un unico nucleo `toMap` / `fromMap`, quindi per aggiungere un formato basta un tipo della libreria standard con `parse` / `stringify` sulla `Map` condivisa: la macro non cambia. `derive!(...)` e una clausola `from re"..."` possono stare sullo stesso record. I tipi ammessi per i componenti sono gli scalari String / Int / Long / Double / Float / Boolean / Short / Byte, un enum, un valore di `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e i rispettivi `T?`; una lista o un record annidato è un errore di compilazione (E0062). Un marcatore sconosciuto è E0063.

<!-- en: 57c99ab3eb -->
## Controlli eseguiti dalla build

Il compilatore esegue una `static def` che restituisce `Boolean` e dichiara `ensures result` ogni volta che compila lo script. La specifica sta accanto al codice, non in una suite di test separata:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Senza parametri:** il metodo deve restituire `true`.
- **Con parametri:** il compilatore genera valori di esempio e il metodo deve restituire `true` per tutti. `roundtrip` controlla che `parse` rilegga ciò che `format` ha scritto.
- **Un controllo fallito** è un errore di compilazione (E0113). Il messaggio mostra i valori che lo hanno fatto fallire.
- **Un tipo di parametro per cui non si possono generare valori** è anch'esso E0113, non viene saltato in silenzio.

<!-- en: 3ba22ea000 -->
## Operatore pipeline

`e |> f` chiama `f(e)`; `e |> f(a)` inserisce `e` come primo argomento. Un a capo prima di `|>` continua la pipeline:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## CLI automatica

Un `main` di primo livello con parametri tipizzati ricava da sé tutta l'interfaccia a riga di comando: i parametri obbligatori sono posizionali, quelli con un valore predefinito diventano flag `--name` (i `Boolean` diventano interruttori), e in caso di errore viene generata una riga d'uso:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

I flag accettano sia `--name value` sia `--name=value`; `--help` (o `-h`) stampa l'uso generato e termina. Un parametro in camelCase è anche un flag in kebab-case: `def main(makeSample: Boolean = false)` accetta `--make-sample` (mostrato nell'uso) e `--makeSample`.

Una `List` accetta più valori. Senza valore predefinito raccoglie gli argomenti rimasti; con un valore predefinito è un'opzione che si può ripetere:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

Un `Int` restituito da `main` è il codice di uscita, così una shell o un job di CI può riconoscere un errore:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Mettere tutto insieme

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
