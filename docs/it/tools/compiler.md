<!-- en: 2c45f0b593 -->
# Compilatore (onionc)

Il comando `onionc` compila i file sorgente Onion in file di classe JVM.

<!-- en: 27f0dd6101 -->
## Utilizzo

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Opzioni

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Imposta il classpath per la compilazione. Si usa quando il codice fa riferimento a librerie Java esterne o ad altre classi Onion compilate.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Specifica la codifica dei caratteri dei file sorgente. Il valore predefinito è UTF-8 su ogni piattaforma e JDK (anche su JDK 17, il cui valore di piattaforma è MS932 con impostazioni locali giapponesi di Windows).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Imposta la directory di output per i file di classe generati. Se non è specificata, le classi vengono scritte nella directory corrente.

```bash
onionc -d build/classes MyProgram.on
```

I file di classe sono organizzati per nome di modulo:
- Sistemi di tipo Unix: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Limita il numero di errori di compilazione segnalati. Utile per progetti grandi con molti errori.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Specifica la classe che viene estesa dalla classe sintetizzata per uno script di primo livello. Ha senso solo quando il sorgente non dichiara esplicitamente una classe.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Mostra il tempo di ogni fase di compilazione (parsing, riscrittura, controllo dei tipi, generazione del codice) mentre viene eseguita.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Stampa su stderr l'AST ottenuto dal parsing. Utile per il debug della sintassi e del parsing.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Stampa su stderr un riepilogo dell'AST tipizzato (classi, campi, metodi).

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Emette un profilo di compilazione con i tempi per fase, il numero di sorgenti, la dimensione del classpath e il numero di classi generate.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Sceglie come viene presentato il profilo di compilazione.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Scrive il profilo di compilazione su `stderr`, `stdout` o in un percorso di file.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Controlla la segnalazione degli avvisi. `error` tratta gli avvisi come errori di compilazione.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Sopprime categorie specifiche di avvisi per codice o per nome.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Ogni codice accetta sia la forma `W####` sia il nome `--Wno` mostrato sotto. Una descrizione contrassegnata con **(riservato)** indica un codice che il compilatore accetta qui ma non segnala mai: non esiste ancora una fase che lo rilevi, quindi sopprimerlo non ha effetto.

| Codice | Nome | Descrizione |
|------|------|--------------|
| `W0001` | `unused-variable` | Variabile non usata |
| `W0002` | `unused-import` | Import non usato (riservato) |
| `W0003` | `unreachable-code` | Codice irraggiungibile |
| `W0004` | `deprecated`, `deprecated-feature` | Funzionalità deprecata (riservato) |
| `W0005` | `shadowed-variable` | Variabile nascosta da un'altra |
| `W0006` | `unused-parameter` | Parametro non usato |
| `W0007` | `empty-block` | Blocco vuoto (riservato) |
| `W0008` | `redundant-cast` | Cast ridondante (riservato) |
| `W0009` | `possible-null-deref`, `null-deref` | Possibile dereferenziazione di null (riservato) |
| `W0010` | `unnecessary-conversion` | Conversione di tipo non necessaria (riservato) |
| `W0011` | `unchecked-cast` | Cast non controllato: un cast i cui argomenti di tipo non possono essere verificati dal controllo in esecuzione |
| `W0012` | `null-to-non-nullable` | Null assegnato a un tipo che non ammette null |
| `W0013` | `suspicious-interpolation` | Sintassi sospetta nell'interpolazione di una stringa |
| `W0014` | `discarded-toplevel` | Istruzioni di primo livello ignorate perché è definito un main |
| `W0015` | `platform-unboxing` | Valore boxed della piattaforma convertito implicitamente in un primitivo che non ammette null |
| `W0016` | `ineffective-tail-recursive` | Annotazione `@TailRecursive` presente, ma il metodo o il suo gruppo di ricorsione mutua non si è potuto ottimizzare |
| `W0017` | `malformed-effect-table` | La tabella degli effetti del jar di una libreria è malformata ed è stata ignorata |
| `W0018` | `foreign-effect-entry` | La tabella degli effetti del jar di una libreria nomina classi fuori dal jar; quelle voci sono state ignorate |
| `W0019` | `discarded-builder-result` | Il risultato di un metodo builder immutabile, o una copia modificata come `xs.sort()` o `s.trim()`, viene scartato, quindi la chiamata non ha effetto |
| `W0020` | `extension-method-shadowed` | Il nome e il numero di parametri di un metodo di estensione coincidono esattamente con un membro esistente, quindi l'estensione non viene mai chiamata |
| `W0021` | `history-not-proved` | Un metodo può violare una history; il risolutore ha trovato un controesempio |
| `W0022` | `shape-not-sampled` | Il contratto di una Shape non è stato controllato: non è possibile campionare il suo tipo di valore |
| `W0023` | `predicate-not-run` | La compilazione non ha eseguito un predicato di contratto o il controllo di andata e ritorno di una Shape: accede all'esterno, oppure non è terminato in tempo |
| `W0024` | `history-not-checked` | Un metodo scrive un campo nominato da una history, e nessun controllo ha stabilito se la history vale ancora |
| `W0025` | `override-breaks-contract` | Un override può violare il contratto che eredita; il risolutore ha trovato un controesempio |
| `W0026` | `contract-not-enforced` | Una clausola di contratto non viene fatta rispettare in esecuzione da `--contracts runtime` |
| `W0028` | `ensures-not-proved` | Un metodo può violare il proprio `ensures`; il risolutore ha trovato un controesempio |
| `W0030` | `unmarked-nullable-overload` | Un metodo senza `override` differisce da uno ereditato solo per `?` o per il boxing, quindi è un overload, non un override |
| `W0031` | `unknown-import-package` | Un import con carattere jolly nomina un pacchetto che non contiene classi |
| `W0032` | `top-level-val-other-entry` | Non più segnalato: una classe che legge un `val` di primo livello lo trova impostato |
| `W0033` | `function-type-spelling` | Un tipo funzione è scritto `Function1[A, B]`; scrivi `A -> B` (`onion migrate` lo riscrive) |
| `W0034` | `split-by-pattern` | `split(".")` legge `.` come espressione regolare; scrivi `split(re"\.")` |
| `W0027` | `contract-trusted` | Ci si affida a un contratto senza verificarlo (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Controlla come viene campionato un predicato con parametri (una `static def` che dichiara `ensures result`). Un campione che fallisce riporta le impostazioni che lo hanno prodotto, così l'esecuzione si può ripetere esattamente; aumentare il numero di campioni amplia la ricerca.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Accetta le clausole di contratto (`requires` ed `ensures` su un metodo, `invariant` e `history` in una classe) e le controlla staticamente. È una funzionalità in anteprima (RFC #2557). Il valore predefinito è `check`. Con `--contracts off` una clausola è un errore che nomina questo flag, così un contratto non viene mai ignorato in silenzio.

`check` controlla i tipi delle clausole ed esegue i controlli statici. **Nulla viene fatto rispettare quando il programma è in esecuzione.** `runtime` fa lo stesso e mantiene anche una guardia per ogni clausola `requires`: quando una è falsa, il metodo lancia `onion.ContractViolation` (un `AssertionError`) prima che il suo corpo venga eseguito, con la clausola e il metodo nel messaggio. Le guardie per `ensures`, `invariant` e `history` non esistono ancora. `verify` (dimostrazioni) è un nome riservato: la riga di comando lo rifiuta finché non controllerà qualcosa.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Stampa su stderr l'insieme di effetti inferito per ogni metodo compilato (`read write net exec env clock rand console unknown`; vuoto significa puro).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Lascia fuori dai file di classe i nomi delle variabili locali, per renderli più piccoli. Un debugger può comunque percorrere il sorgente passo per passo, ma non mostra le variabili.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Stampa il classpath con cui eseguire le classi compilate e termina senza compilare nulla. La riga va su stdout, separata con il separatore di percorsi della piattaforma (`:`, oppure `;` su Windows), e contiene, in quest'ordine e ogni voce una sola volta:

1. la directory di output: il valore di `-d`, oppure `.` se manca, poiché è lì che `onionc` scrive le classi;
2. le voci di `-classpath`, quando `-classpath` è indicato;
3. i jar a cui si risolvono le direttive `//> using dep` dei file indicati, transitivi compresi (vedi Dipendenze più sotto).

Le direttive vengono risolte esattamente come fa una compilazione, attraverso la stessa cache, quindi chiederlo non costa nulla in più dopo. L'avanzamento dei download e gli errori vanno su stderr; una direttiva malformata o un file illeggibile termina con un codice diverso da zero e senza stampare il classpath.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Dipendenze (`//> using dep`)

`onionc` legge le direttive `//> using dep` e `//> using repository` dei file che compila, esattamente come fa l'[esecuzione di script](script-runner.md): lo stesso parser, la stessa regola delle versioni esatte, lo stesso risolutore e la stessa cache del classpath. I jar risolti, transitivi compresi, si aggiungono al classpath di compilazione dopo le eventuali voci di `-classpath`.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Quando più file vengono compilati insieme, le loro direttive vengono **unite**: una libreria dichiarata da uno qualsiasi di essi è nel classpath di tutti, e i repository vengono cercati nell'ordine in cui i file e le loro righe li nominano. Lo stesso modulo in due versioni è un errore, sia che le due dichiarazioni stiano in un file sia che stiano in due, e l'errore nomina entrambi i file. Un errore in una direttiva ferma `onionc` prima che venga compilato qualcosa.

`onionc` si limita a compilare: per eseguire le classi, gli stessi jar devono essere nel classpath di `java`. [`--print-classpath`](#--print-classpath) stampa quel classpath; un [progetto](project-cli.md) (`onion run`) o l'esecuzione di script lo imposta per te.

<!-- en: 0d19ab4631 -->
## Esempi

<!-- en: 05cbdf832f -->
### Compilazione di base

Compila un singolo file:

```bash
onionc Hello.on
```

Questo scrive il file di classe nella directory corrente. Un file che dichiara `class Hello` dà `Hello.class`. Un file con istruzioni proprie dà `HelloMain.class`.

<!-- en: e97095ba33 -->
### Più file

Compila più file sorgente:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Con una directory di output

Organizza l'output:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

I file di classe compaiono in `out/classes/`.

<!-- en: d481e44220 -->
### Con un classpath

Fai riferimento a librerie esterne:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Esempio completo

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Eseguire i programmi compilati

Dopo la compilazione, esegui con Java. Il programma ha bisogno di `onion.jar`, che si trova nella directory in cui è installato Onion. Su Windows scrivi `;` al posto di `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Per distribuire un unico JAR che si esegue con `java -jar`, crea un [progetto](project-cli.md) e usa `onion package`. Mette nel JAR le librerie e il runtime di Onion.

<!-- en: b44dc46271 -->
## Organizzazione dei moduli

Onion usa nomi di modulo (pacchetti) simili a quelli di Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Compila:
```bash
onionc -d build MyClass.on
```

Output:
```
build/com/example/myapp/MyClass.class
```

Esegui:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Errori di compilazione

Ogni errore indica il file, la riga e la colonna, il suo codice e la riga del sorgente. Spesso c'è un suggerimento:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` spiega un codice con un esempio. Vedi anche i [codici di errore](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Compilazione incrementale

`onionc` compila ogni volta tutti i file indicati. Per progetti grandi, considera di:

1. Farne un [progetto](project-cli.md): `onion build` trova da sé i sorgenti e le librerie
2. Compilare le parti separatamente, come [descritto più sotto](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Integrazione con strumenti di build

<!-- en: 3d5bf82102 -->
### Esempio di Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Esempio di script di shell

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Output del compilatore

<!-- en: 90080937b7 -->
### Compilazione riuscita

Di solito, nessun output significa successo:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Errori di compilazione

Errori e avvisi vengono scritti sullo standard error, e il codice di uscita non è 0. In caso di errore non viene scritto alcun file di classe.

<!-- en: c7a3b6f9d1 -->
## Compilazione separata e collegamento

Le unità Onion si possono compilare in modo indipendente e collegare al caricamento attraverso il classpath: non servono tutti i sorgenti in una sola invocazione di `onionc`. Compila una libreria, poi compila i client contro i file `.class` prodotti.

Compila prima la libreria:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Poi compila un client che la usa, mettendo l'output della libreria nel classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Il collegamento è compito della JVM: esegui con ogni directory di output (e `onion.jar` per il runtime) nel classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Classi, interfacce, record, enum, ereditarietà, membri statici **e tipi generici** attraversano tutti i confini delle unità. Un tipo generico conserva i suoi parametri di tipo, perché `onionc` scrive le firme generiche della JVM nel file `.class`:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Compila le unità nell'ordine delle dipendenze (un'unità va compilata dopo quelle a cui fa riferimento). Non esiste una cache di compilazione incrementale: ricompila chi dipende da un'unità quando la sua API pubblica cambia.

<!-- en: 5ad690b57d -->
## Prossimi passi

- [Esecuzione di script](script-runner.md) - Eseguire direttamente gli script Onion
- [Shell REPL](repl.md) - Programmazione interattiva
- [Compilare dai sorgenti](../contributing/building.md) - Costruire il compilatore
