<!-- en: 2d351b7931 -->
# REPL

REPL в Onion реализован в `onion.tools.Repl` и служит основной интерактивной оболочкой языка.

<!-- en: 38da79ee72 -->
## Запуск REPL

Подойдёт любой из способов:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Основные возможности

- Многострочный ввод с приглашениями продолжения
- `module`, `import`, `val`, `var`, `def` и объявления классов, действующие в течение сеанса
- Переменные `resN`, в которых хранятся результаты вычисленных выражений
- История и подсветка синтаксиса с помощью JLine 3
- Кеш компиляции сеанса, чтобы многократно изучать один и тот же код

<!-- en: 49cf5652ad -->
## Команды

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
## Примеры

<!-- en: 9f780d41e4 -->
### Результаты и `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Многострочные определения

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
### Просмотр типов и байт-кода

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Загрузка файлов

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Примечания

- `onion repl` и `onion-repl` запускают одну и ту же реализацию.
- `:time` полезна для сравнения задержек компиляции и вычисления в REPL при работе над производительностью компилятора.
- `:bytecode` печатает класс через трассировку ASM, поэтому рядом с основным созданным классом могут появиться вспомогательные классы и классы замыканий.
