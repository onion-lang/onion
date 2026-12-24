<!-- en: 2d351b7931 -->
# REPL

O REPL do Onion é implementado por `onion.tools.Repl` e é o principal shell interativo da linguagem.

<!-- en: 38da79ee72 -->
## Iniciar o REPL

Use qualquer uma destas formas:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Recursos principais

- Entrada de várias linhas com prompts de continuação
- `module`, `import`, `val`, `var`, `def` e declarações de classe com escopo de sessão
- Variáveis `resN` que guardam os resultados das expressões avaliadas
- Histórico e realce de sintaxe por meio do JLine 3
- Cache de compilação da sessão para examinar várias vezes o mesmo código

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
## Exemplos

<!-- en: 9f780d41e4 -->
### Resultados e `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Definições de várias linhas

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
### Examinar tipos e bytecode

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Carregar arquivos

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Observações

- `onion repl` e `onion-repl` iniciam a mesma implementação.
- `:time` é útil para comparar a latência de compilação e avaliação do REPL ao trabalhar no desempenho do compilador.
- `:bytecode` mostra a classe com o rastreamento do ASM, então classes auxiliares e de closures podem aparecer junto da classe principal gerada.
