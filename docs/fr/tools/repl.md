<!-- en: 2d351b7931 -->
# REPL

Le REPL d'Onion est implémenté par `onion.tools.Repl` ; c'est le principal shell interactif du langage.

<!-- en: 38da79ee72 -->
## Démarrer le REPL

Utilisez l'une de ces façons :

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Fonctions principales

- Saisie sur plusieurs lignes avec invites de continuation
- `module`, `import`, `val`, `var`, `def` et déclarations de classe valables pour la session
- Variables `resN` qui conservent les résultats des expressions évaluées
- Historique et coloration syntaxique grâce à JLine 3
- Cache de compilation de session pour examiner plusieurs fois le même code

<!-- en: 49cf5652ad -->
## Commandes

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
## Exemples

<!-- en: 9f780d41e4 -->
### Résultats et `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Définitions sur plusieurs lignes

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
### Examiner les types et le bytecode

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Charger des fichiers

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Remarques

- `onion repl` et `onion-repl` démarrent la même implémentation.
- `:time` est utile pour comparer la latence de compilation et d'évaluation du REPL quand on travaille sur les performances du compilateur.
- `:bytecode` affiche la classe avec le traçage d'ASM : des classes auxiliaires ou de fermeture peuvent donc apparaître à côté de la classe principale générée.
