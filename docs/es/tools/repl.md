<!-- en: 2d351b7931 -->
# REPL

El REPL de Onion está implementado por `onion.tools.Repl` y es el shell interactivo principal del lenguaje.

<!-- en: 38da79ee72 -->
## Iniciar el REPL

Usa cualquiera de estas formas:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Características principales

- Entrada de varias líneas con indicadores de continuación
- `module`, `import`, `val`, `var`, `def` y declaraciones de clase con el alcance de la sesión
- Variables `resN` que conservan los resultados de las expresiones evaluadas
- Historial y resaltado de sintaxis mediante JLine 3
- Caché de compilación de la sesión para examinar varias veces el mismo código

<!-- en: 49cf5652ad -->
## Comandos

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
## Ejemplos

<!-- en: 9f780d41e4 -->
### Resultados y `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Definiciones de varias líneas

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
### Examinar tipos y bytecode

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Cargar archivos

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Notas

- `onion repl` y `onion-repl` inician la misma implementación.
- `:time` es útil para comparar la latencia de compilación y evaluación del REPL al trabajar en el rendimiento del compilador.
- `:bytecode` muestra la clase con el trazado de ASM, así que pueden aparecer clases auxiliares y de clausuras junto a la clase principal generada.
