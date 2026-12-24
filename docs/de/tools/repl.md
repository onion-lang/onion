<!-- en: 2d351b7931 -->
# REPL

Die REPL von Onion ist in `onion.tools.Repl` implementiert und die wichtigste interaktive Shell der Sprache.

<!-- en: 38da79ee72 -->
## Die REPL starten

Verwenden Sie eine dieser Formen:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Wichtigste Funktionen

- Mehrzeilige Eingabe mit Fortsetzungsprompts
- `module`, `import`, `val`, `var`, `def` und Klassendeklarationen, die für die Sitzung gelten
- Variablen `resN`, die Ergebnisse ausgewerteter Ausdrücke behalten
- Verlauf und Syntaxhervorhebung über JLine 3
- Übersetzungscache der Sitzung, um denselben Code wiederholt zu untersuchen

<!-- en: 49cf5652ad -->
## Befehle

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
## Beispiele

<!-- en: 9f780d41e4 -->
### Ergebnisse und `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Mehrzeilige Definitionen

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
### Typen und Bytecode ansehen

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Dateien laden

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Anmerkungen

- `onion repl` und `onion-repl` starten dieselbe Implementierung.
- `:time` hilft, die Latenz von Übersetzung und Auswertung in der REPL zu vergleichen, wenn Sie an der Leistung des Compilers arbeiten.
- `:bytecode` gibt die Klasse über ASM-Tracing aus, neben der erzeugten Hauptklasse können also Hilfs- und Closure-Klassen erscheinen.
