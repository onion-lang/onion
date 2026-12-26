<!-- en: cb639ffce9 -->
# Esecuzione di script (onion)

Il comando `onion` compila ed esegue i file sorgente Onion direttamente in memoria, senza creare file `.class`.

<!-- en: 8129b272ec -->
## Uso

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Opzioni

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Imposta il classpath per la compilazione e l'esecuzione.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Specifica la codifica dei caratteri dei file sorgente. Il valore predefinito è UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Limita il numero di errori di compilazione segnalati.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Specifica la classe estesa dalla classe generata per uno script di primo livello. Ha senso solo quando il sorgente non dichiara esplicitamente una classe.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Mostra i tempi di ogni fase di compilazione (analisi sintattica, riscrittura, controllo dei tipi, generazione del codice) prima di eseguire lo script.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Stampa l'AST su stderr prima di eseguire lo script.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Stampa su stderr un riepilogo dell'AST tipizzato (classi, campi, metodi) prima di eseguire lo script.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Produce un profilo di compilazione prima che lo script venga eseguito.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Sceglie l'output del profilo in testo o JSON.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Scrive il profilo di compilazione su `stderr`, `stdout` o in un file.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Controlla la segnalazione degli avvisi. `error` tratta gli avvisi come errori di compilazione.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Sopprime categorie specifiche di avvisi, per codice o nome.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Controlla come viene campionato un predicato con parametri (uno `static def` che dichiara `ensures result`). Un campione che fallisce riporta le impostazioni che lo hanno prodotto, quindi l'esecuzione si può ripetere esattamente; aumentare il numero di campioni allarga la ricerca.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Accetta le clausole di contratto (`requires` ed `ensures` su un metodo, `invariant` e `history` in una classe) e le controlla staticamente. È una funzionalità in anteprima (RFC #2557). Il valore predefinito è `check`. Con `--contracts off` una clausola è un errore che nomina questo flag, quindi un contratto non viene mai ignorato in silenzio.

`check` controlla i tipi delle clausole ed esegue i controlli statici. **Nulla viene imposto durante l'esecuzione del programma.** `runtime` fa lo stesso e mantiene anche una guardia per ogni clausola `requires`: quando una è falsa, il metodo lancia `onion.ContractViolation` (un `AssertionError`) prima che il suo corpo venga eseguito, con la clausola e il metodo nel messaggio. Le guardie per `ensures`, `invariant` e `history` non esistono ancora. `verify` (dimostrazioni) è un nome riservato: la riga di comando lo rifiuta finché non controllerà qualcosa.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Stampa su stderr l'insieme di effetti inferito per ogni metodo compilato (`read write net exec env clock rand console unknown`; vuoto significa puro).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Stampa la traccia JVM grezza per un errore di esecuzione non catturato, invece del rapporto diagnostico.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Esegue lo script, poi lo riesegue automaticamente a ogni modifica del file. Gli errori di compilazione e le eccezioni vengono stampati senza fermare il ciclo; premi Ctrl-C per terminare.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Dipendenze (`//> using dep`)

Uno script dichiara nella propria intestazione le librerie Maven che gli servono, con la sintassi di scala-cli, invece di prenderle da `-classpath`:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Una libreria che non è su Maven Central richiede anche il suo repository:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` accetta una o più coordinate `"group:artifact:version"`, e `using repository` uno o più URL assoluti `http`, `https` o `file`. I valori possono essere tra virgolette oppure no, ed è ammesso un `// comment` finale. Sono accettate anche le forme plurali `deps` e `repositories`.
- I repository vengono consultati **prima** di Maven Central, nell'ordine in cui sono scritti, esattamente come i `[[repositories]]` di un progetto. La risoluzione usa lo stesso risolutore Apache Ivy di un progetto.
- I jar risolti, transitivi compresi, sono nel classpath sia per compilare sia per eseguire, anche con `--effects`, con `--plan`/`--help` di un tool, con `--watch` e con `ONION_DAEMON=1` (il daemon compila con gli stessi jar).
- Le direttive vengono lette solo dal **blocco di commenti iniziale**: una riga `#!` facoltativa, poi righe vuote e commenti, prima di qualsiasi codice. Lì una riga `//>` deve essere una direttiva ben formata, e una riga `//> using` dopo il codice è un errore, non un commento ignorato. Una direttiva malformata indica script, riga e colonna e ferma l'esecuzione prima della compilazione.
- Le versioni devono essere esatte: un intervallo (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` o `1.+` viene rifiutato, così come lo stesso modulo in due versioni. È la regola applicata da `[dependencies]` in `onion.toml`, dallo stesso codice, quindi una coordinata accettata da un progetto è accettata anche da uno script. La forma `group::artifact` di Scala non è supportata; scrivi il nome completo dell'artefatto.
- L'avanzamento del download viene stampato su stderr.
- `onionc` legge le stesse direttive dai file che compila, con lo stesso parser e la stessa cache (vedi [il compilatore](compiler.md)), e `onionc --print-classpath` stampa il classpath a cui si risolvono.
- Le legge anche il server di linguaggio: uno script autonomo viene convalidato con i jar a cui si risolvono le sue direttive (vedi [il server di linguaggio](language-server.md)).

**Uno script non ha un file di lock.** Le direttive fissano ogni dipendenza diretta, ma le versioni transitive sono quelle scelte dalla risoluzione in quel momento, quindi due macchine possono eseguire lo stesso script con jar transitivi diversi. Quando è importante, trasformalo in un [progetto](project-cli.md): `[dependencies]` in `onion.toml` più un `onion.lock` nel repository.

Per non ripetere la risoluzione delle dipendenze, Onion mette in cache il classpath per ogni insieme di direttive (un hash delle dipendenze ordinate e dei repository nel loro ordine) in `script-deps/` sotto la directory di cache di Onion, e lo riusa finché esistono tutti i jar che elenca. La directory di cache è `$ONION_CACHE_DIR` (o `-Donion.cache.dir`) se impostata, altrimenti `%LOCALAPPDATA%\onion\cache` su Windows, `~/Library/Caches/onion` su macOS e `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) altrove. Eliminarla è sempre sicuro; l'esecuzione successiva risolve da capo.

<!-- en: 634634929b -->
## Argomenti del programma

Gli argomenti dopo il file sorgente vengono passati al tuo programma:

```bash
onion MyScript.on arg1 arg2 arg3
```

Accedi agli argomenti dal codice:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Punto di ingresso

L'esecutore di script determina automaticamente il punto di ingresso:

<!-- en: 0fee08590f -->
### 1. Metodo main esplicito

Se una classe ha un metodo `main`, è quello il punto di ingresso:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Prima classe con main

Se più classi hanno metodi `main`, si usa il primo:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Dichiarazioni ed espressioni di primo livello

Se non c'è un metodo `main` esplicito, la prima dichiarazione o espressione di primo livello è il punto di ingresso:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Esempi

<!-- en: 7625fa73c2 -->
### Uno script semplice

**hello.on:**
```onion
println("Hello, World!")
```

Esegui:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Con argomenti

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Esegui:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Calcoli rapidi

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Esegui:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Elaborazione di file

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Esegui:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Compilazione in memoria

Il comando `onion`:

1. Compila i file sorgente in bytecode
2. Carica le classi in memoria
3. Esegue il punto di ingresso
4. Non crea file `.class`

È ideale per:
- Script rapidi
- Provare frammenti di codice
- Attività di automazione
- Programmi usa e getta

<!-- en: 18d4e59b02 -->
### La seconda esecuzione non compila

`onion` conserva le classi compilate di uno script in `scripts/` sotto [la directory di cache di Onion](#dependencies-using-dep). Uno script non modificato parte da quelle, in circa metà del tempo.

- Lo script viene ricompilato quando sono cambiati il suo testo, le sue opzioni, Onion, il JDK, un jar o un file di classe che usa.
- Gli avvisi vengono stampati a ogni esecuzione, compilata o no.
- Un contratto, come uno `static def` che dichiara `ensures result`, viene controllato quando lo script viene compilato, quindi non in un'esecuzione che riusa le classi.
- `--verbose` e le opzioni che stampano qualcosa sulla compilazione compilano sempre.
- `ONION_SCRIPT_CACHE=off` disattiva questa cache. Eliminare la directory è sempre sicuro.

<!-- en: 607dcb0e59 -->
## Più file sorgente

`onion` esegue un solo file; ciò che segue viene passato al programma. Compila prima gli altri file e metti le loro classi nel classpath:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Per più di pochi file, crea un [progetto](project-cli.md): `onion run` li compila insieme.

<!-- en: 660ef21289 -->
## Gestione degli errori

<!-- en: 1e391359c0 -->
### Errori di compilazione

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Errori di esecuzione

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) esegue lo script e mostra le variabili nel punto in cui è fallito.

<!-- en: 7ef9265f9f -->
## Debug con i punti di interruzione

Un editor può farlo per te: vedi [Debug](language-server.md#debugging). Questa sezione usa `jdb`.

Qualsiasi debugger per la JVM può fermare uno script, eseguirlo passo passo e mostrarne le variabili. Avvia lo script in modo che attenda un debugger sulla porta 5005:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Poi collegati da un altro terminale. `jdb` è incluso nel JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- La classe è il nome del file più `Main`: `script.on` diventa `scriptMain`.
- Il codice di una lambda sta in una classe propria, come `scriptMain$Closure1`.
- Durante il debug, non impostare `ONION_DAEMON`.

<!-- en: 8887b6ee99 -->
## Confronto con onionc

| Caratteristica | onion | onionc |
|---------|-------|--------|
| Crea file .class | No | Sì |
| Esecuzione | Immediata | Richiede il comando `java` |
| Caso d'uso | Script, prove | Produzione, librerie |
| Velocità | Veloce per programmi piccoli | La stessa dopo la prima esecuzione |
| Distribuzione | Richiede il sorgente | Può distribuire .class/.jar |

<!-- en: f36216fd38 -->
## Buone pratiche per gli script

<!-- en: 10122aff01 -->
### Riga shebang (sistemi di tipo Unix)

Rendere eseguibili gli script:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Rendi eseguibile:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Messaggi di errore

Fornisci messaggi di errore utili:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Codici di uscita

Restituisci codici di uscita appropriati:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Prossimi passi

- [Compilatore (onionc)](compiler.md) - Compilare in file di classe
- [REPL](repl.md) - Programmazione interattiva
- [Esempi](../examples/basic.md) - Script di esempio
