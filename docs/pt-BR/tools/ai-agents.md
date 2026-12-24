<!-- en: 0adba3b5cc -->
# Onion com um agente de IA

Um agente de IA como o Claude Code ou o Codex adivinha como é o Onion a partir de Java, Scala e Kotlin, e erra. O `onion mcp` permite que ele pergunte: verifica código, consulta métodos e lê a documentação da versão que você tem instalada.

<!-- en: 8b91556a0a -->
## Configuração

Instale o Onion, em versão posterior à 0.170.0, e depois o plugin do seu agente:

| Agente | O que fazer |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion` e depois `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion` e depois `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion` e depois `agy plugin install ./onion/plugins/onion` |
| Outros | Inicie `onion` com o argumento `mcp`, pela entrada e pela saída padrão |

O plugin traz:

| Parte | O que faz | Onde |
|---|---|---|
| Skill | Ensina a linguagem em uma página, só quando o agente escreve Onion | Os três |
| Servidor MCP | As ferramentas abaixo | Os três |
| Verificação após cada edição | Executa `onion check` no projeto e entrega os erros ao agente, que os corrige sem perguntar | Claude Code, Codex |
| Servidor de linguagem | Ir para a definição, encontrar referências | Claude Code |

- **O Codex pergunta uma vez** se você confia na verificação. Veja-a com `/hooks`.
- **A verificação não diz nada** quando não há erros, e não inicia nada para arquivos que não sejam `.on`.
- **Sem o plugin,** `claude mcp add onion -- onion mcp` ou `codex mcp add onion -- onion mcp` acrescenta apenas as ferramentas.

Para compartilhar as ferramentas com todos os que trabalham em um projeto, inclua um `.mcp.json` na raiz dele:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion` precisa estar no `PATH`. Caso contrário, escreva o caminho completo.

<!-- en: 5e963057cd -->
## O que o agente recebe

| Ferramenta | O que faz |
|---|---|
| `check` | Os erros e avisos de um trecho, de arquivos ou do projeto inteiro. Não executa nada |
| `run` | Executa um trecho, um script ou o projeto; devolve o código de saída e a saída |
| `test` | Executa os testes do projeto, ou os que têm um nome dado |
| `debug` | Executa e mostra as variáveis: em uma exceção, em uma linha ou em cada linha de uma função |
| `members` | Os métodos de um tipo com suas assinaturas, como os de `List[Int]` |
| `docs` | Pesquisa esta documentação e devolve as partes que respondem. Também uma página, ou uma seção dela |
| `explain` | O que significa um código de erro |

- **Caminhos relativos** partem do diretório em que o servidor foi iniciado.
- **`run`, `test` e `debug` executam código com as suas permissões.** Os agentes normalmente perguntam antes de chamá-los. `onion mcp --read-only` os deixa de fora.
- **Eles param sozinhos:** depois de 60 segundos, ou no limite que o agente indicar, de até 10 minutos. A saída é cortada em 30.000 bytes por fluxo.
- **`check` pode baixar** as bibliotecas citadas por um projeto ou por uma linha `//> using dep`.

<!-- en: 6e2185b66c -->
## Instruções para um projeto

Os agentes leem primeiro um arquivo como `AGENTS.md` ou `CLAUDE.md`. Poucas linhas bastam:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Olhar dentro de um programa

Um agente não consegue usar um depurador clicando. `debug` responde em uma única chamada: executa o programa, anota as variáveis onde foi pedido e segue em frente.

| A pergunta | Os argumentos |
|---|---|
| Por que ele lança uma exceção? | `{"path": "cart.on"}` |
| Quais são os valores aqui? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Qual linha deixa o resultado errado? | `{"path": "cart.on", "trace": ["total"]}` |
| Por que este teste falha? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Onde ele trava? | `{"path": "cart.on", "timeoutSeconds": 5}` |

A linha de comando oferece o mesmo: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## A linguagem em uma página

Este programa funciona como está. Ele mostra as partes que mais diferem de Java, Scala e Kotlin.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### Erros comuns

| Errado | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| `x => x * 2` em uma lambda | `x -> x * 2`; `=>` pertence a `case` |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| `A(int x) { }` como construtor | `def this(x: Int) { }` |
| `point.x` em um registro | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Verificar a partir de outro agente

`onion check --hook` lê o que o agente acabou de fazer, como JSON na entrada padrão, e verifica os arquivos `.on` citados. Se houver erros, ele os imprime na saída de erro e termina com `2`.

| Agente | O evento que ele lê |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## Sem MCP

A linha de comando dá as mesmas respostas: [`onion check`](project-cli.md#onion-check) com `--format json`, [`onion explain`](project-cli.md#onion-explain) e [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
