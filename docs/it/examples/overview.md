<!-- en: 69d107ead3 -->
# Panoramica degli esempi

Questa sezione offre esempi pratici di programmi Onion che mostrano varie funzionalità del linguaggio e modelli di programmazione.

<!-- en: 2a2ceffcb7 -->
## Programmi di esempio

Tutti gli esempi si trovano nella directory `run/` del repository di Onion.

<!-- en: 19d2911712 -->
### Programmi di base

- [Hello World](basic.md#hello-world) - Un semplice output
- [Array](basic.md#arrays) - Manipolare gli array
- [Input dell'utente](basic.md#user-input) - Leggere l'input

<!-- en: 08d4ee40f5 -->
### Esempi orientati agli oggetti

- [Classi e oggetti](oop.md#classes-and-objects) - Le basi della OOP
- [Ereditarietà](oop.md#inheritance) - Estendere le classi
- [Interfacce](oop.md#interfaces) - Implementare le interfacce

<!-- en: 84f18d4ab0 -->
### Programmazione funzionale

- [Espressioni lambda](functional.md#lambda-expressions) - Funzioni anonime
- [Closure](functional.md#closures) - Catturare le variabili
- [Ricorsione](functional.md#recursion) - Algoritmi ricorsivi

<!-- en: 27c761c8b3 -->
### Casi d'uso pratici

- [Script e CLI](scripting.md) - Argomenti della riga di comando, esecuzione di processi, I/O su file
- [JSON e HTTP](json-http.md) - Lettura di JSON/YAML, le basi del client HTTP
- [Asincronia e concorrenza](async.md) - Future, composizione asincrona, notazione do
- [Gestione degli errori](error-handling.md) - Option, Result, modelli di convalida

<!-- en: cc749e2e5d -->
## Eseguire gli esempi

<!-- en: 428f5d09ae -->
### Con l'esecutore di script

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Compilare ed eseguire

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Le istruzioni di `Hello.on` diventano la classe `HelloMain`. `onion.jar` si trova nella directory in cui è installato Onion. Su Windows scrivi `;` al posto di `:`.

<!-- en: 1a6edeabfd -->
## Indice degli esempi

| File | Descrizione | Argomenti trattati |
|------|-------------|----------------|
| `Hello.on` | Hello World | I/O di base |
| `Array.on` | Operazioni sugli array | Array, cicli |
| `StringCat.on` | Concatenazione di stringhe | Stringhe, array |
| `ReadLine.on` | Input dell'utente | I/O, stringhe |
| `List.on` | Liste dinamiche | ArrayList, operatore `<<` |
| `Foreach.on` | Ciclo foreach | Iterazione, collezioni |
| `Match.on` | Pattern matching | Espressione `match` |
| `LineFilter.on` | Filtrare con le lambda | Lambda, closure |
| `LineCounter.on` | Elaborazione di file | Ricorsione, I/O |
| `Factorial.on` | Ricorsione | Funzioni ricorsive |
| `Primes.on` | Crivello di Eratostene e fattorizzazione | Array booleani, cicli for/while |
| `Delegation.on` | Pattern di delega | Interfacce, forward |
| `Calculator.on` | Calcolatrice con GUI | Swing, gestione degli eventi |
| `Bean.on` | Pattern JavaBean | Serializzazione, getter/setter |
| `OrderReport.on` | Una pipeline di dati più grande | Record, enum, pipeline di collezioni |
| `DeptReport.on` | Pipeline di raggruppamento e aggregazione di un CSV | Csv, record, `groupBy`, Stats |
| `ExprEval.on` | Valutatore di espressioni | Interfacce, polimorfismo |
| `AdtExpr.on` | Valutatore di espressioni, come enum ADT | `case` di un `enum`, `match`, esaustività |
| `StatsApp.on` | Elaborazione statistica | Generici, metodi di estensione |
| `TodoManager.on` | Gestore di attività | Record, enum, metodi di estensione |
| `ShapeProcessor.on` | Forme geometriche | Ereditarietà, metodi di estensione |
| `TextAnalyzer.on` | Statistiche di un testo | Metodi di estensione su String/List |
| `WordStats.on` | Statistiche di un testo per frequenza delle parole | Stringhe, `countBy`, record |
| `LogSummary.on` | Analisi di log a partire dalle shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | CLI e file di configurazione | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | JSON e client HTTP | Http, Json, record |
| `AsyncDownloader.on` | Future concorrenti | Future, notazione do |
| `ShellPipeline.on` | Pipeline di processi della shell | Proc, I/O su file |
| `ResultValidation.on` | Convalida con errori | Option, Result |
| `StaticImports.on` | Importazione di metodi statici | `import { Class::method }` |
| `UnitConverter.on` | Convertitore di unità da CLI | Metodi di estensione, Args |
| `SetOperations.on` | Algebra degli insiemi | Metodi di `Set` (unione, intersezione, differenza) |
| `PrimitivePredicate.on` | Filtrare con un predicato su primitivi | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Interfacce funzionali Java con tipi primitivi | `Predicate`, `Supplier`, `Function` con argomenti di tipo primitivi |
| `SortWithPrimitiveComparator.on` | Ordinare con un comparatore su primitivi | `java.util.Comparator[Int]`, bridge delle lambda su primitivi |
| `CollectionUtilities.on` | Utilità per map e liste | Metodi di `Map` (`mapValues`), ordinamento personalizzato |
| `FizzBuzz.on` | Il classico FizzBuzz | Cicli, modulo, condizioni |
| `Fibonacci.on` | Fibonacci ricorsivo e iterativo | Ricorsione, cicli, `Timing` |
| `DataClass.on` | Dimostrazione di `equals`/`hashCode`/`copy` di un record | Record, `toString`, `copy` |
| `Bidirectional.on` | Un record, in ogni direzione | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Lettura dell'intestazione di un CSV e aggregazione | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Lettura manuale degli argomenti da CLI | `onion.Args` |
| `FileWordCounter.on` | Conteggio delle parole di un file | I/O su file, `BufferedReader` |
| `Generics.on` | Classe scatola generica | Classi generiche, parametri di tipo |
| `PairSample.on` | Classe coppia generica | Classi generiche, più parametri di tipo |
| `Extension.on` | Metodi di estensione su un tipo predefinito | Blocchi `extension` |
| `NullSafety.on` | Tipi nullable e navigazione sicura | `T?`, operatore di chiamata sicura `?.` |
| `ValVarInference.on` | Inferenza dei tipi con `val`/`var` | Inferenza locale dei tipi, mutabile e immutabile |
| `PrimitivePrint.on` | Stampare i primitivi | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Parametri di tipo funzione | Tipi funzione, lambda |
| `JavaCollectionsSample.on` | Interoperabilità con le collezioni Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Interoperabilità con i generici Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Gioco: indovina il numero | `BufferedReader`, flusso di controllo |
| `TodoApp.on` | Lista di cose da fare interattiva da CLI | `ArrayList`, I/O da console |
| `HttpJsonClient.on` | Client HTTP e JSON | `onion.Http` |
| `RegexLogParser.on` | Lettura di righe di log | Pattern di `match` con espressioni regolari `re"..."` |
| `RecordLaws.on` | Regole di un record, verificate in compilazione | `ensures result` su uno `static def` |
| `SchemePrefix.on` | Letterali con prefisso definibili dall'utente | Letterali stringa grezzi `prefix"..."` |
| `ShapeFirst.on` | Giro degli script basati sulle shape | `re"..."`, pipeline, notazione do, CLI automatica |
| `FixedWidthDemo.on` | Istanza di `Shape` scritta dall'utente | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Shape JSON/YAML con nome su un record | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Modifica di configurazioni senza perdite | Lens, `Residue`, conservazione di commenti e ordine |
| `BrokenLogDemo.on` | Lettura di log con errori parziali | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | CLI ricavata da una dichiarazione `tool` | `tool`, capacità, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Creare ed estrarre zip, andata e ritorno con gzip | `onion.Archive` |

<!-- en: 64374b13fb -->
## Percorso di apprendimento

<!-- en: 352073fab0 -->
### Principiante

1. Inizia con `Hello.on` - Sintassi di base
2. Prova `Array.on` - Strutture dati
3. Esplora `Foreach.on` - Iterazione

<!-- en: 339f59edb9 -->
### Intermedio

1. Studia `Factorial.on` - Ricorsione
2. Impara da `LineFilter.on` - Lambda
3. Rivedi `Bean.on` - Pattern OOP
4. Prova `UnitConverter.on` - Metodi di estensione e argomenti da CLI

<!-- en: 750008ab2d -->
### Avanzato

1. Analizza `Calculator.on` - Programmazione di GUI
2. Comprendi `Delegation.on` - Design pattern
3. Esamina `LineCounter.on` - Elaborazione di file

<!-- en: 5c60492c7e -->
### Pratico

1. `ConfigApp.on` - Creare un caricatore di configurazione guidato da CLI
2. `JsonApiClient.on` - Leggere JSON e chiamare API HTTP
3. `AsyncDownloader.on` - Eseguire attività in parallelo
4. `ShellPipeline.on` - Orchestrare comandi della shell
5. `ResultValidation.on` - Gestire gli errori in stile funzionale

<!-- en: f428f63719 -->
## Prossimi passi

- [Esempi di base](basic.md) - Programmi semplici
- [Esempi OOP](oop.md) - Codice orientato agli oggetti
- [Esempi funzionali](functional.md) - Programmazione funzionale
- [Esempi di script](scripting.md) - CLI e automazione di processi
- [Esempi JSON e HTTP](json-http.md) - Rete e formati di dati
- [Esempi asincroni](async.md) - Programmazione concorrente
- [Esempi di gestione degli errori](error-handling.md) - Convalida ed errori
