<!-- en: 2d351b7931 -->
# REPL

Il REPL di Onion è implementato da `onion.tools.Repl` ed è la principale shell interattiva del linguaggio.

<!-- en: 38da79ee72 -->
## Avviare il REPL

Usa uno qualsiasi di questi punti di ingresso:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Funzionalità principali

- Input su più righe con prompt di continuazione
- `module`, `import`, `val`, `var`, `def` e dichiarazioni di classi validi per tutta la sessione
- Associazioni `resN` persistenti per le espressioni valutate
- Cronologia ed evidenziazione della sintassi tramite JLine 3
- Cache di compilazione della sessione per ispezioni ripetute dello stesso stato del sorgente

<!-- en: 49cf5652ad -->
## Comandi

```text
:help                 Show help
:quit / :exit / :q    Exit the REPL
:clear                Clear the terminal
:history              Show input history
:imports              Show current module/imports
:type <expr>          Show the inferred type of an expression
:ast <expr>           Dump the parsed AST for an expression
:typed <expr>         Dump the typed AST summary for an expression
:bytecode <expr>      Dump generated JVM bytecode for an expression
:load <file>          Load a file into the current session
:time [on|off]        Toggle compile/eval timing
:classpath            Show the active classpath
:reset                Reset the session
:paste                Enter paste mode
```

<!-- en: 0d19ab4631 -->
## Esempi

<!-- en: 9f780d41e4 -->
### Risultati e `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Definizioni su più righe

```text
onion> def factorial(n: Int): Int {
     |   if n <= 1 {
     |     return 1;
     |   } else {
     |     return n * factorial(n - 1);
     |   }
     | }
```

<!-- en: d2dc29c166 -->
### Ispezionare tipi e bytecode

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Caricare file

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Note

- `onion repl` e `onion-repl` avviano la stessa implementazione.
- `:time` è utile per confrontare la latenza di compilazione e valutazione del REPL quando si lavora sulle prestazioni del compilatore.
- `:bytecode` mostra le classi prodotte con il tracciamento di ASM, quindi accanto alla classe principale possono comparire classi ausiliarie e di closure.
