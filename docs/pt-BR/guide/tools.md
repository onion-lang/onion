<!-- en: 46413d8519 -->
# Tools e capacidades

Um `tool` é uma função com uma fronteira: ele diz de antemão o que pode fazer com o mundo fora do programa, e o compilador garante que isso seja cumprido.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

A cláusula `requires` lista *capacidades*: efeitos que o corpo pode produzir, cada um ligado, se você quiser, ao parâmetro pelo qual age. Se o corpo, ou qualquer coisa que ele chame, mesmo indiretamente, produzir um efeito que a cláusula não declara, o programa não compila.

<!-- en: 4fc16c5691 -->
## O acordo: inferência em toda parte, declaração na fronteira

Funções comuns nunca levam anotações de efeito. O compilador deduz o que cada uma pode fazer olhando o corpo e juntando os resultados ao longo das chamadas (a [referência de efeitos](../reference/effects.md) descreve o vocabulário e a análise). Você declara efeitos em um único lugar, a fronteira de um `tool`, e a verificação compara a declaração com o que foi deduzido:

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

Não há polimorfismo de efeitos, nem variáveis de efeito em assinaturas comuns, nem tratadores. Essa contenção é proposital: o objetivo é uma promessa verificável na borda de um programa, não um sistema de efeitos para a linguagem inteira.

<!-- en: 26be005acf -->
## Como é uma violação

Um tool que só declara `read` e depois escreve não compila, e o diagnóstico cita o efeito, o método chamado e a chamada exata que o introduziu:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

A verificação também é honesta no outro sentido. Uma capacidade que o corpo não tem como exercer é um erro, não um enfeite: um tool que declara `net` e nunca acessa a rede declara demais e recebe `E0078`. E uma capacidade que não está no vocabulário, ou que cita um parâmetro que o tool não tem, é `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` precisa ser admitido, não ignorado

Um método Java pelo qual a tabela de efeitos não pode responder tem efeitos *desconhecidos*; nenhuma tabela jamais cobrirá o JDK e todos os jars de um classpath. Tratar o desconhecido como proibido acabaria com a interoperabilidade; tratá-lo como inofensivo tornaria a garantia uma mentira. Por isso, `unknown` se propaga como qualquer outro efeito e precisa ser admitido explicitamente na fronteira:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Sem a cláusula, o local da chamada recebe `E0077` citando `unknown`. Com ela, o contrato do tool é verdadeiro: "isto faz algo que a análise não consegue delimitar".

<!-- en: e5539d9ba4 -->
## Quanto custa um tool em execução: nada

Os efeitos são verificados durante a checagem de tipos e apagados ali. Um `tool` é compilado exatamente para o mesmo bytecode da função equivalente; os testes do compilador garantem isso desmontando os dois e comparando instrução por instrução. A fronteira é uma promessa em tempo de compilação, não um ambiente isolado em execução: chamar um tool não custa nada, e em execução ele não impede nada. O que ele garante é mais restrito e mais útil: *um tool que compila não pode fazer às escondidas mais do que sua declaração diz*.

<!-- en: 3b0f24eeab -->
## Dois detalhes que vale conhecer

Os efeitos de uma closure são atribuídos à função que a *cria*, não à que acaba por invocá-la. Se um tool constrói uma lambda que imprime, ele precisa de `console` mesmo que a lambda só seja invocada em outro lugar: o local de criação é o que o verificador sempre consegue ver.

Além disso, `tool` e `requires` são palavras-chave contextuais: só `tool name(` abre uma declaração e só `requires {` abre a cláusula, então as duas continuam disponíveis como identificadores comuns no código existente.

<!-- en: 724fefb8fb -->
## Da declaração à linha de comando

Um script que declara tools no nível superior, e que não tem `main` próprio nem instruções de nível superior, *é* um programa de linha de comando. O compilador deriva tudo das declarações. Aqui, `ingest` também recebe `count: Int = 3` e `loud: Boolean = false`, e declara `console`:

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

O contrato é a única fonte. `--contract` o imprime tal como é, para um agente ler; `--help`, a análise das opções, a conversão de tipos e as mensagens de erro são derivados dele em execução, e a chamada tipada ao seu tool é derivada da mesma declaração na compilação. Parâmetros obrigatórios são posicionais; os que têm valor padrão viram opções `--name` (`--count 5` ou `--count=5`); os `Boolean` viram chaves liga/desliga. Um parâmetro em camelCase atende tanto pela opção em kebab-case quanto pelo próprio nome: `maxRows` é `--max-rows` ou `--maxRows`, e `--help` mostra a forma em kebab-case; dois parâmetros que dividiriam uma opção (`parseURL` e `parseUrl`) são um erro de compilação (`E0093`). Um valor padrão ausente na linha de comando é avaliado como a expressão original, na linguagem; ele nunca passa por uma string.

A análise e a conversão de tipos por trás de `--help` e das opções são código gerado que chama `onion.Cli`, um módulo de nível mais baixo que também pode ser usado diretamente; veja o [módulo `Cli`](../reference/stdlib.md#cli-module) na referência da biblioteca padrão.

Um valor padrão que não é um literal (por exemplo, `= retries() + 1`) não tem valor que o contrato possa citar, então sua entrada traz `"defaultComputed":true` em vez da chave `"default"`. `--help` o descreve como `(default: computed at call time)`, e `--plan` relata um operando não informado, ligado a esse parâmetro, como um valor padrão calculado, em vez de inventar ou omitir um valor: a mesma regra de honestidade que `--plan` aplica em todo o resto.

Um `--` sozinho encerra as opções: tudo depois dele é um valor, como quer que esteja escrito, então um tool pode receber um argumento que começa com `--`. As três opções de modo (`--help`, `--contract`, `--plan`) são mutuamente exclusivas, e passar duas é um erro, não uma escolha silenciosa entre elas. Os nomes dos tools precisam ser distintos (`E0082`), pois o nome é o único seletor que a linha de comando tem.

Falhas são códigos de saída, não `System.exit`: um argumento posicional ausente, um valor que não corresponde ao tipo declarado ou uma opção desconhecida imprimem uma mensagem com o argumento e o tipo esperado, e `main` devolve `1`. Quando um script declara vários tools, o primeiro argumento escolhe um pelo nome, como um subcomando, e o contrato traz uma entrada por tool.

O tipo de retorno de um tool decide o que ele imprime e seu código de saída:

| Tipo de retorno | Código de saída | Saída |
|-------------|-----------|--------|
| `Int` | o valor devolvido (o sistema operacional mantém os 8 bits baixos, então `256` sai com `0`) | nenhuma |
| `void` | `0` | nenhuma |
| qualquer outro (`String`, `Long`, `Boolean`, um registro...) | `0` | o valor, em uma linha da saída padrão |

Portanto, um `Int` é um estado, não uma resposta: `return lines.size` em um tool que conta não imprime nada e sai com um código diferente de zero, que um shell ou uma etapa de CI lê como falha. Imprima você mesmo a resposta e devolva `0`:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Todo parâmetro de todo `tool` precisa ser de um tipo conversível a partir da linha de comando (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, uma enumeração ou uma `List` deles), pois não há uma forma geral de analisar um tipo qualquer a partir de uma string. Um `tool` com um parâmetro de outro tipo (um registro, por exemplo) não compila, e a mensagem cita o tool e o parâmetro, em vez de compilar silenciosamente um script que nunca o chama.

Um parâmetro de tipo enumeração recebe o nome de uma de suas constantes, em maiúsculas ou minúsculas:

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

A enumeração precisa ser declarada no próprio módulo do tool, em qualquer um de seus arquivos, e suas constantes não podem ser `case`. `--help` lista as constantes, e o contrato as traz como `"choices"`.

Uma `List` recebe vários valores. Sem valor padrão, ela recebe todos os argumentos restantes; com um, é uma opção que pode ser repetida:

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

Uma lista sem valor padrão precisa ser o último parâmetro obrigatório. Sua entrada no contrato tem `"element":"String","repeated":true` ao lado do tipo.

A linha de capacidades em `--help` e o campo `capabilities` do contrato não são documentação: são a declaração verificada da seção acima. O que o contrato diz que o tool pode fazer é o que o compilador provou que ele não pode ultrapassar.

<!-- en: b7656a8a2d -->
## `--plan`: o que uma execução faria, sem fazê-lo

Esta é a recompensa das capacidades verificadas. Como o compilador sabe o que o corpo pode fazer, a CLI pode relatar o que uma *invocação específica* faria, ou seja, o conjunto de efeitos declarado com os valores reais dos argumentos, e encerrar sem fazer nada disso:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Uma capacidade liga um efeito a um *parâmetro*, então `write derived from dst = …` diz que a escrita passa por `dst`, não que a execução toca exatamente esse caminho: o corpo pode montar `dst + ".1"` a partir dele. Os argumentos são analisados exatamente como em uma execução real: um valor inválido faz o plano falhar como faria a execução falhar, e um operando deixado no padrão mostra o valor padrão do contrato. As regras de honestidade são rígidas nos dois sentidos. Um efeito ambiental (`console`, `clock`, `env`, `rand`) é apenas citado. Um operando que a análise não consegue ligar a um parâmetro é relatado como `(operand not statically known)`, nunca adivinhado. E um corpo que contém `unknown` diz isso com todas as letras:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Um plano que omitisse em silêncio o que não consegue descrever seria pior do que não ter plano. É isso que torna a simulação *confiável*, e não decorativa: uma CLI derivada de uma assinatura é coisa comum; um plano derivado do conjunto de efeitos verificado exige saber o que o corpo faz.

<!-- en: 31469c8a36 -->
### Operandos que o código-fonte deixa escritos

Uma capacidade sem parâmetro (`net`, `exec`, `env`, `read`, `write`) não está ligada a nenhum, mas seu operando muitas vezes está no código-fonte como literal: o servidor da API, o comando externo que o tool executa, a variável de ambiente que ele lê. `--plan` os imprime:

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

O compilador lê, de cada chamada que o tool pode alcançar (seu corpo, as closures que cria e os métodos do próprio programa que chama, direta ou indiretamente):

| Efeito | Operando mostrado | Lido de |
|--------|---------------|-----------|
| `net` | o servidor (e a porta) | a URL de `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (pelas etapas do construtor até `send()`), um recurso `http"…"`, `Net::connect` |
| `exec` | o comando, com `…` para cada argumento que não é literal | as palavras do comando de `Proc::capture`/`run`/`exec`, ou as que vêm depois do diretório em `captureIn`/`runIn`/`execIn` |
| `env` | o nome da variável | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | o caminho | o argumento de caminho das operações de `Files` e de `download`, um recurso `file"…"` |

Um operando é considerado conhecido quando é um literal de string; uma concatenação ou interpolação que *começa* com um literal (`"https://api.github.com/search?q=" + q`; de um prefixo assim só se lê o servidor de uma URL, e só quando o literal vai além dele); um `val` local atribuído uma única vez a partir de um dos anteriores; ou `System::getenv("NAME")`, mostrado como `$NAME` (a URL de um webhook guardada em uma variável de ambiente aparece como `net $SLACK_WEBHOOK_URL`). As informações de usuário em uma URL (`user:password@`) nunca são impressas. Cada operando tem sua própria linha, com o nome do efeito repetido, na ordem em que as chamadas são encontradas: primeiro o corpo do próprio tool, depois os métodos que ele chama.

Uma linha `exec` mostra o comando inteiro: os argumentos literais como estão e `…` no lugar de cada argumento que não é um literal exato (um parâmetro, uma variável de laço, `"updated:>=" + since`); vários em sequência viram um só. Assim, `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` aparece no plano como `exec    gh … list --repo onion-lang/onion`, e é daí que vem a linha de `digest.on` acima. Um comando com mais de 72 caracteres é cortado e termina em `…`; um argumento com espaço ou aspas é mostrado entre aspas simples. O mesmo comando chamado de dois lugares é listado uma única vez.

A lista é um **limite inferior**. O restante (um parâmetro, um `var`, um valor calculado em execução, um literal passado ao parâmetro de uma função auxiliar, já que os argumentos não são seguidos até a função chamada) não é adivinhado. Quando uma chamada com certo efeito tem um operando que a análise não conseguiu ler, os operandos conhecidos são seguidos de uma linha `(operand not statically known)` para o mesmo efeito, de modo que uma lista parcial nunca parece completa. Em uma capacidade ligada a um parâmetro (`write(out)`), a linha `derived from` não muda; os operandos literais do mesmo efeito em outras partes do corpo são listados abaixo dela.

Os mesmos fatos aparecem em `--contract` como uma chave a mais por tool, presente apenas quando algo é conhecido; todas as chaves existentes mantêm seu valor e sua posição:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` é `true` quando ao menos uma chamada com aquele efeito tinha um operando que a análise não conseguiu determinar. Uma entrada `exec` também traz `commands`, a lista completa de argumentos de cada chamada, com `null` para os que não são literais; `known` continua sendo a lista dos nomes de comando:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Bibliotecas podem classificar suas próprias chamadas

Uma chamada a um jar de biblioteca é `unknown` enquanto nada disser o contrário, e a própria biblioteca pode dizer. Um jar no classpath de compilação (`-classpath`, uma diretiva `//> using dep`, as `[dependencies]` de um projeto) pode trazer uma tabela de efeitos em `META-INF/onion/effect-table.txt`, no formato da tabela embutida, com um operando fixo opcional por efeito:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Com esse jar no classpath, um tool que chama `Llm::ask(...)` declara `requires { net, env, console }`, sem `unknown`, e seu plano cita o servidor e a variável, embora nenhum dos dois apareça no script:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Os operandos fixos também entram em `staticOperands` de `--contract`, ao lado dos lidos de literais. Uma biblioteca só pode classificar classes cujo arquivo de classe esteja no próprio jar (outras linhas são ignoradas, com o aviso W0018); para classes de `onion.*` e `java.*`, a entrada embutida sempre prevalece; quando dois jars classificam a mesma classe, vale o que vem antes no classpath; e uma tabela que não pode ser analisada é ignorada por inteiro, com o aviso W0017 indicando o jar e a linha. A [referência de efeitos](../reference/effects.md) traz a gramática completa das linhas e as regras.
