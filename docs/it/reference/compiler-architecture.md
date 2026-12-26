<!-- en: b887ec83ad -->
# Architettura del compilatore

Il compilatore di Onion trasforma i file `.on` in bytecode della JVM in sette fasi. È scritto in Onion.

<!-- en: c2585966fd -->
## Panoramica

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` esegue le fasi in ordine. Una fase che trova errori ferma la compilazione. Una fase che si interrompe in modo anomalo è segnalata come `I0000`, con il nome della fase.

Per vedere il tempo impiegato da ogni fase, compila con `--profile-compile`.

<!-- en: 88821731d4 -->
## Dove si trovano i sorgenti

Il compilatore è diviso in due alberi, perché la [build](../contributing/building.md#how-the-build-works) compila uno prima dell'altro:

| Albero | Che cosa contiene |
|---|---|
| `src/main/onion/onion/compiler/` | Lo scanner, i due alberi sintattici, la ricerca delle classi, i valori di errore |
| `src/main/onion-late/onion/compiler/` | Le fasi vere e proprie |

I percorsi che seguono partono da `onion/compiler/` in uno dei due.

<!-- en: 9fd482972c -->
## Fase 1: analisi sintattica

Il parser è a discesa ricorsiva, scritto a mano. Legge i token di `parser/OnionScanner.on` e costruisce l'AST senza tipi, definito in `AST.on`.

La grammatica è suddivisa tra i file di `parser/`:

| File | Che cosa analizza |
|---|---|
| `TypeParser.on` | Tipi e parametri |
| `LiteralParser.on` | Numeri e stringhe |
| `ExpressionParser.on` | Operatori, chiamate, lambda |
| `StatementParser.on` | Blocchi, flusso di controllo, pattern |
| `DeclarationParser.on` | Funzioni, tipi, membri |
| `OnionFastParser.on` | L'intero file e le sue importazioni |

Quando il parser fallisce, `OnionSourceParsing.on` lo esegue di nuovo in modalità di recupero. Quel passaggio raccoglie più errori di sintassi, non solo il primo.

<!-- en: 9676dbb48f -->
## Fase 2: riscrittura

`rewrite/OnionRewriting.on` trasforma la sintassi comoda in una più semplice, prima che si conosca alcun tipo:

| Ciò che si scrive | Dove viene trasformato |
|---|---|
| `main` con parametri, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Istanze di trait | `TraitRewriting.on` |
| Un `enum` con `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Fase 3: tipizzazione

`typing/TypingRun.on` compie quattro passaggi su tutti i file:

1. `OnionHeaderPass.on` registra classi, interfacce, record, enum e alias.
2. `OnionOutlinePass.on` risolve membri, supertipi e parametri di tipo.
3. `TypingBodyPass.on` controlla i corpi di metodi e costruttori, e inferisce i tipi.
4. `OnionDuplicationPass.on` trova i membri duplicati e i metodi che la cancellazione dei tipi rende uguali.

Poi controlla gli effetti e i contratti. Il risultato è l'AST con i tipi, definito in `TypedAST.on`: ogni espressione ha un tipo e ogni nome punta a ciò che significa.

File di `typing/` da conoscere:

| File | Che cosa fa |
|---|---|
| `OnionExpressionDispatch.on` | Invia ogni genere di espressione al codice che le assegna un tipo |
| `OnionNameResolution.on` | Trova il tipo indicato da un nome |
| `MethodResolution.on` | Sceglie tra gli overload |
| `GenericMethodTypeArguments.on` | Inferisce gli argomenti di tipo di una chiamata |
| `OnionMethodCalls.on` | Assegna un tipo alle chiamate di metodo |

Le classi si cercano tramite `ClassTable.on`, le variabili locali tramite `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Fase 4: ottimizzazione delle chiamate in coda

`optimization/OnionTailCallOptimization.on` trasforma in un ciclo un metodo che chiama sé stesso in posizione di coda. Deve essere un metodo che nulla può ridefinire: private, static, final, o di una classe che nulla può estendere.

<!-- en: 2afd6b3975 -->
## Fase 5: ottimizzazione della ricorsione reciproca

`optimization/OnionMutualRecursionOptimization.on` trasforma in un solo ciclo un gruppo di metodi `@TailRecursive` che si chiamano tra loro. Emette l'avviso `W0016` quando un gruppo non soddisfa le condizioni.

<!-- en: 1b7f753a7e -->
## Fase 6: generazione del codice

`backend/asm/OnionCodeGeneration.on` scrive i file di classe con la libreria [ASM](https://asm.ow2.io/). Funzionano con Java 17 o successivo.

| File in `backend/asm/` | Che cosa fa |
|---|---|
| `OnionCodeVisitor.on` | Invia ogni nodo dell'AST con i tipi al codice che lo emette |
| `MethodEmitter.on` | Scrive un metodo |
| `OnionLocalSlots.on` | Assegna gli slot alle variabili locali |
| `AsmUtil.on` | Fa corrispondere i tipi di Onion a quelli della JVM |

<!-- en: 4a30e2176c -->
## Fase 7: controlli dei contratti

`verification/OnionContractChecks.on` esegue parti del programma appena compilato:

- un controesempio a una clausola `history`;
- un predicato con `ensures result`, su valori campione;
- ogni `Shape`: ciò che stampa deve essere riletto come lo stesso valore.

Viene eseguito solo codice senza effetti esterni.

<!-- en: 162a4d4b9f -->
## Risultati ed errori

`OnionCompiler.on` è la porta di ingresso per gli strumenti. `compile` restituisce un `CompilationOutcome`:

- `Success(classes)`: i file di classe, in memoria;
- `Failure(errors)`: una lista di `CompileError`.

`compileDetailed` fornisce anche gli avvisi, i tempi e gli alberi.

`CompilationReporter.on` stampa un errore con il suo codice, la sua posizione e spesso un suggerimento:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Codici di errore](error-codes.md) spiega ogni codice.

<!-- en: dc785b21c2 -->
## Gli strumenti

I comandi condividono il compilatore. I loro punti di ingresso sono in `src/main/onion-late/onion/tools/`:

| Comando | File |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, che esegue uno script tramite `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` tiene in memoria le classi di uno script e le carica tramite `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Auto-compilazione

Un compilatore scritto nel proprio linguaggio ha bisogno di una copia più vecchia di sé stesso per partire. Quella copia è il seme, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` controlla che il nuovo compilatore riproduca i propri file di classe byte per byte.

<!-- en: 83ffe8871c -->
## Prossimi passi

- [Specifica del linguaggio](specification.md) - Dettagli del linguaggio
- [Compilare dai sorgenti](../contributing/building.md) - Costruire il compilatore
- [Guida allo sviluppo](../contributing/development.md) - Modificare il compilatore
