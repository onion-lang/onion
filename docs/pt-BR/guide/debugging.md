<!-- en: 6e6b808c1d -->
# Depuração

Comece pelo que diz o relatório de erro. Depois imprima, e só então pare o programa com um depurador.

<!-- en: cd37de43b2 -->
## Ler o relatório

Um script cita a linha que falhou e a mostra. `onion run` também, com as chamadas que levaram até ela:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Você executou | Para ver o rastreamento completo |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | a linha que falha está no relatório; `--verbose` também mostra o que os testes imprimiram |
| `java -jar app.jar` | é sempre impresso |

Em um rastreamento, procure seus próprios arquivos:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

As funções de `cart.on` ficam na classe `cartMain`. O código de uma lambda tem uma classe própria, como `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Imprimir e registrar

- **`println(x)`** é o mais rápido. Registros, listas e mapas mostram seu conteúdo.
- **`Log::debug("cache", ["size": n])`** pode ficar no programa. Só imprime com `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Perguntar por um tipo

Quando o compilador discordar de você sobre um tipo, pergunte a ele. `:type` no REPL não executa o código:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Um editor com o [servidor de linguagem](../tools/language-server.md) mostra o tipo quando você aponta para um nome.

<!-- en: 3df8af2856 -->
## Ver as variáveis sem ir passo a passo

`onion debug` executa o programa uma vez e grava um relatório. Ninguém precisa ficar diante de um depurador, por isso serve para um agente de IA, para um log e para a pressa. Uma exceção vem com as variáveis de cada chamada:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Para ver como se chegou a um valor, acompanhe uma função. Cada linha mostra o que mudou:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Você quer | Opção |
|---|---|
| As variáveis em uma linha ou função | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Só a passagem que interessa | `--at "7 if sum > 100"` |
| Algumas expressões em vez de todas as variáveis | `--at 7 --show "i.name()" --show "sum / 2"` |
| Todas as linhas de uma função | `--trace total` |
| Também as exceções que o programa captura | `--caught` |
| Mais que as 5 primeiras passagens por um lugar | `--hits 50` |
| Uma resposta antes dos 60 segundos | `--timeout 5` |

- **Funciona com** um script, com um projeto por meio de `onion debug run -- <arguments>` e com os testes dele por meio de `onion debug test <name>`. As opções vêm antes dessas palavras.
- **Um programa que não termina** é parado no limite. O relatório então diz onde está cada thread, com suas variáveis, e, em um deadlock, quem detém o bloqueio.
- **O que o programa imprime** aparece no lugar certo entre as paradas, depois de `out|` ou `err|`. De uma saída longa ficam as primeiras e as últimas linhas.
- **Mostrar um valor** executa o `toString()` dele. Um `--show` ou um `if` também podem chamar os métodos do programa.
- **O código de saída** é `0` quando foi possível executar o programa. O do próprio programa está na última linha.

<!-- en: 10c394a06e -->
## Parar em uma linha

No VS Code com a [extensão do Onion](../tools/language-server.md#vscode-integration), clique na margem ao lado da linha e pressione F5. O programa para ali e mostra suas variáveis.

Outros editores compatíveis com o Debug Adapter Protocol, como Neovim ou Emacs, podem fazer o mesmo. [Configure](../tools/language-server.md#debugging) com `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Com jdb

Qualquer depurador da JVM pode parar um programa Onion e mostrar suas variáveis. Inicie o programa de modo que ele espere por um:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Conecte-se de outro terminal. O `jdb` vem com o JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Comando | O que faz |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | define um ponto de parada, por linha ou por método |
| `locals`, `print i` | mostra as variáveis, ou um só valor |
| `next`, `step`, `cont` | vai para a próxima linha, entra em uma chamada ou continua |
| `catch java.lang.IllegalArgumentException` | para onde ela é lançada |

- Para um jar, passe a mesma opção ao Java: `java -agentlib:jdwp=... -jar app.jar`.
- Execute `unset ONION_JAVA_OPTS` quando terminar. Senão, todo comando `onion` vai esperar por um depurador.
- **Mantenha o endereço `127.0.0.1`.** Quem consegue acessar a porta pode executar código como se fosse você.

<!-- en: 6fdef30d5e -->
## Um programa que trava ou é lento

As ferramentas do JDK funcionam com um programa Onion em execução:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` cita suas funções e linhas, como um rastreamento. Execute duas vezes, com alguns segundos de intervalo: a linha que aparece nas duas é onde o programa está esperando.

Para ver onde o tempo é gasto, grave com o Flight Recorder e abra o arquivo no [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Para medir uma só parte, use `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Só em produção

- Registre com campos, para poder pesquisar: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` dá a cada requisição um `id`. A linha de uma exceção traz o mesmo.
- [Em produção](production.md) trata de logs, métricas e verificações de saúde.

<!-- en: e5c4aa8ce5 -->
## O compilador está errado

Se ele falhar internamente, ou se um programa fizer algo diferente do que diz o código, é um bug do Onion. Deixe o programa o mais curto possível e [avise-nos](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Próximos passos

- [Executor de scripts](../tools/script-runner.md) - Todas as opções do `onion`
- [Códigos de erro](../reference/error-codes.md) - O que significa um erro de compilação
