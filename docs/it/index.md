<!-- en: ad4656d842 -->
# Il linguaggio di programmazione Onion

**Script che crescono fino a diventare programmi.** Onion è un linguaggio a tipizzazione statica che gira sulla JVM e chiama Java direttamente.

- **Parti da un solo file.** `onion hello.on` ne controlla i tipi e lo esegue. Un `main` con i tipi è già un programma da riga di comando con `--help`.
- **Fallo crescere in un progetto.** `onion init` aggiunge un manifesto e i test, e `onion add` porta le librerie Maven. Il linguaggio resta lo stesso.
- **Consegnalo.** [`onion package`](tools/project-cli.md#onion-package) scrive un unico jar che gira con il solo Java.

<!-- en: 31c2a15e2b -->
## Caratteristiche principali

- **Tipizzazione statica** - Trova gli errori in compilazione, con inferenza locale dei tipi
- **Sicurezza rispetto a null** - Tipi che ammettono null (`T?`), chiamate sicure (`?.`) e indicizzazione sicura (`?[]`), Elvis (`?:`), asserzione di non null (`!!`), smart cast e generici che distinguono null
- **Tipi di dati** - Record (generici, scomponibili), enum che portano dati, e pattern matching con controllo di esaustività su gerarchie sealed
- **Record bidirezionali** - Una sola dichiarazione `record ... from re"..." derive!(Json, Yaml)` dà analisi e formattazione, più lettura e scrittura JSON/YAML, in *entrambe* le direzioni
- **Specifiche in compilazione** - Il compilatore esegue un predicato `ensures result` durante la build, così invarianti come `parse∘format == id` sono verificati dalla macchina
- **Classi concise** - Costruttori primari: `class Point(val x: Int, val y: Int)`
- **Classi di tipi** - `trait` / `instance` con passaggio di dizionari per i generici vincolati (`sum[T: Numeric]`)
- **Orientato agli oggetti** - Classi, ereditarietà, interfacce e overload dei metodi
- **Elementi funzionali** - Espressioni lambda, closure e funzioni di prima classe
- **Composizione monadica** - Notazione do per i tipi Option, Result e Future
- **Programmazione asincrona** - Tipo Future integrato con combinatori funzionali
- **Interoperabilità con Java** - Accesso diretto a librerie e framework Java
- **Destinazione JVM** - Compila in bytecode JVM efficiente
- **Sintassi concisa** - Codice pulito e leggibile, con lambda finali

<!-- en: a82f5f74c7 -->
## Un esempio rapido

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Per iniziare

- [Guida all'installazione](getting-started/installation.md) - Prepara Onion sul tuo sistema
- [Tutorial Hello World](getting-started/hello-world.md) - Il tuo primo programma Onion
- [Avvio rapido](getting-started/quick-start.md) - Le funzioni essenziali del linguaggio
- Se vieni da [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) o [Python](guide/from-python.md) - Che cosa si scrive in modo diverso

<!-- en: 19d98fe2b1 -->
## Guida al linguaggio

- [Panoramica](guide/overview.md) - Filosofia e progetto del linguaggio
- [Sintassi di base](guide/basic-syntax.md) - Variabili, operatori ed espressioni
- [Variabili e tipi](guide/variables-and-types.md) - Sistema dei tipi e annotazioni di tipo
- [Sicurezza rispetto a null](guide/null-safety.md) - Tipi che ammettono null (`T?`) e operatore di chiamata sicura (`?.`)
- [Flusso di controllo](guide/control-flow.md) - if, while, for, foreach, match e notazione do
- [Funzioni](guide/functions.md) - Definizioni di funzioni ed espressioni lambda
- [Espressioni lambda](guide/lambda-expressions.md) - Closure e sintassi delle lambda finali
- [Classi e oggetti](guide/classes-and-objects.md) - Programmazione orientata agli oggetti
- [Ereditarietà](guide/inheritance.md) - Sottoclassi e implementazione di interfacce
- [Collezioni](guide/collections.md) - Liste, mappe e pipeline integrate
- [Classi di tipi](guide/type-classes.md) - `trait`, `instance` e generici vincolati
- [Interoperabilità con Java](guide/java-interop.md) - Usare le librerie Java
- [Shape](guide/shapes.md) - Confini con un nome: analizzare, stampare, e ogni motivo per cui una lettura è fallita
- [Scripting](guide/scripting.md) - letterali re""/file"", derive!, controlli durante la build, pipeline, riga di comando automatica

<!-- en: 88af174a84 -->
## Lavorare con Onion

- [Test](guide/testing.md) - Test, oggetti finti, server e regole controllate durante la build
- [Debug](guide/debugging.md) - Rapporti d'errore, breakpoint, e un programma che si blocca
- [Database](guide/database.md) - Record da SQL, transazioni, pool e test
- [In produzione](guide/production.md) - Docker, impostazioni, log, metriche, controlli di salute e un arresto pulito
- [Guida di stile](guide/style.md) - Nomi, disposizione, e quale forma scegliere

<!-- en: 43798aeac5 -->
## Esempi

- [Panoramica](examples/overview.md) - Raccolta di programmi di esempio
- [Programmi di base](examples/basic.md) - Hello World, array, cicli, I/O
- [Esempi orientati agli oggetti](examples/oop.md) - Classi, ereditarietà, interfacce, delega
- [Programmazione funzionale](examples/functional.md) - Lambda, closure, ricorsione, notazione do, Future
- [Scripting e riga di comando](examples/scripting.md) - Argomenti da riga di comando, esecuzione di processi, I/O su file
- [JSON e HTTP](examples/json-http.md) - Analisi di JSON/YAML, basi del client HTTP
- [Asincronia e concorrenza](examples/async.md) - Future, composizione asincrona, notazione do
- [Gestione degli errori](examples/error-handling.md) - Option, Result, schemi di validazione

<!-- en: e584aa913b -->
## Strumenti

- [Compilatore (onionc)](tools/compiler.md) - Compila i sorgenti Onion in file .class
- [Esecutore di script (onion)](tools/script-runner.md) - Esegue direttamente gli script Onion (compila ed esegue)
- [CLI dei progetti (onion new/build/run/test/clean)](tools/project-cli.md) - Progetti con più file, convenzioni al posto della configurazione
- [REPL](tools/repl.md) - REPL interattivo per sperimentare
- [Integrazione continua](tools/github-actions.md) - Installa Onion in GitHub Actions e controlla ogni push

<!-- en: 7fb9521d8b -->
## Riferimento

- [Specifica del linguaggio](reference/specification.md) - Specifica completa del linguaggio Onion
- [Libreria standard](reference/stdlib.md) - IO, Option, Result, Future e altro
- [Architettura del compilatore](reference/compiler-architecture.md) - Come funziona il compilatore
- [Codici di errore](reference/error-codes.md) - Errori di compilazione comuni e come correggerli
- [Effetti](reference/effects.md) - Il vocabolario degli effetti, la tabella degli effetti e `--effects`
- [Interni del compilatore](compiler/tail-call-optimization.md) - Ottimizzazione delle chiamate in coda

<!-- en: f6a55f6c84 -->
## Contribuire

- [Guida allo sviluppo](contributing/development.md) - Come contribuire a Onion
- [Compilare dai sorgenti](contributing/building.md) - Costruisci il compilatore dai sorgenti
- [Rilasci](RELEASING.md) - Procedura di rilascio

<!-- en: bc9b663c75 -->
## Note di progetto

- [Classi di tipi](design/type-classes.md) - `trait`/`instance`, coerenza e passaggio di dizionari
- [Progetto dei generici](GENERICS_DESIGN.md) - Generici basati sulla cancellazione dei tipi
- [Livello di qualità](quality-bar.md) - Indicatori misurabili di qualità pratica

<!-- en: 8aff2b2923 -->
## Storia del progetto

Onion è nato nel 2005 in Java. Oggi il compilatore, gli strumenti, i test e la build sono scritti in Onion, e il compilatore compila i propri sorgenti. Anche la libreria di runtime è in Onion.

1. **Analisi sintattica** - Il parser di Onion, scritto a mano, produce un AST senza tipi.
2. **Riscrittura** - Normalizzazione e trasformazione dell'AST
3. **Controllo dei tipi** - Inferenza dei tipi, risoluzione dei nomi e degli overload, e costruzione dell'AST tipizzato
4. **Ottimizzazione delle chiamate in coda** - Trasforma la ricorsione diretta in cicli
5. **Ottimizzazione della ricorsione mutua** - Trasforma i gruppi `@TailRecursive` in macchine a stati
6. **Generazione del codice** - Bytecode generato direttamente dall'AST tipizzato tramite ASM
7. **Controlli dei contratti** - Esegue controlli sulle classi generate, come i predicati provati su valori campione

<!-- en: dbec3506a8 -->
## Comunità

- [Repository GitHub](https://github.com/onion-lang/onion)
- [Segnalazioni](https://github.com/onion-lang/onion/issues)
- [Guida per contribuire](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Licenza

Onion è software open source. Vedi [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) per i dettagli.

Questo software include software sviluppato dalla [Apache Software Foundation](http://www.apache.org/).
