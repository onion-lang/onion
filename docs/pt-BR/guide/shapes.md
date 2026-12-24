<!-- en: fa95b38a87 -->
# Shapes

Um **shape** descreve como um texto e um valor tipado se correspondem. Você o declara uma vez; a análise, a escrita e o relato de falhas vêm todos dessa única descrição.

<!-- en: 18daa864af -->
## `from re"…"` ou `shape`? {#from-re-or-shape}

Os dois derivam, de uma expressão regular, um analisador para um registro. A diferença está no que uma falha entrega a você.

| Você precisa de | Escreva |
|---|---|
| um valor ou `null`; pular linhas ruins | `record R(...) from re"…"` → `R::parse`, `R::parseAll` |
| o motivo da falha de uma linha, ou escrever de volta com `print` | `record R(...) { shape name = re"…" }` → `R::name()` |
| vários formatos para um registro | várias cláusulas `shape` (`from` pode ficar ao lado delas) |

Em resumo: `from` quando só importam as correspondências; `shape` quando o resto também importa.

<!-- en: a750fa35e5 -->
## `derive!(Json, Yaml)` ou `shape doc = json`? {#derive-or-json-shape}

Os dois transformam um registro em JSON e de volta. A diferença está no alcance e no que uma falha entrega a você.

|  | `derive!(Json, Yaml)` | `shape doc = json` |
|---|---|---|
| Componentes | escalares, datas, enums, `T?` | escalares, datas, enums, `T?`, `List`, `Map`, registros aninhados |
| Falha | `null` | `Outcome` com todos os defeitos e seus caminhos |
| Formatos | JSON e YAML | JSON; também `= yaml`, `= toml` |
| Chamada | `u.toJson()`, `User::fromJson(s)` | `Doc::doc().print(d)`, `Doc::doc().parse(s)` |
| Extras | `toMap` / `fromMap` | `jsonSchema()`, leis |

- **`derive!(Json, Yaml)`:** um registro plano, você quer a chamada de uma linha ou precisa de YAML.
- **`shape doc = json`:** o registro tem listas ou registros aninhados, você precisa dizer *por que* uma entrada falhou ou precisa de um JSON Schema.

<!-- en: 8a2247b95e -->
## O problema que ele resolve

Ler uma linha de log em um registro sempre foi possível:

```onion
record Access(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val rows = Access::parseAll(logText)
```

Rode isso em mil linhas com cinco corrompidas e você obtém 995. As outras cinco sumiram: não foram contadas nem relatadas, e não há como distinguir isso de um arquivo que sempre teve 995 linhas. `Access::parse` em uma delas retorna `null`, que é também o que retorna para uma linha que nem é uma entrada de log de acesso.

<!-- en: f7052a78f6 -->
## Declarando um shape

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}
```

`shape name = ...` dá um nome a essa fronteira, então um registro pode ter quantos precisar:

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
  shape tabbed = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
  shape doc    = json
}
```

`shape` é uma palavra-chave contextual: continua utilizável como identificador comum.

<!-- en: fadba0313c -->
## Leitura

`parse` retorna um `Outcome`: um valor, ou **todos** os motivos para não haver um.

```onion
val o = Access::common().parse(line)
if o.isOk() { println(o.get().path()) }
else        { println(o.describe()) }
```

Um defeito sabe de onde veio e o que era esperado:

```onion
Access::common().parse("10.0.0.1 GET")
// ip: ... no. The whole line did not match:
//   expected "match of /(\S+) (\w+) (\S+) (\d+)/", found "10.0.0.1 GET"

Access::common().parse("10.0.0.1 GET /x 99999999999")
//   status: expected Int, found 99999999999      <- a broken field, not a non-match
```

Essa distinção é a que `from re"..."` não consegue expressar: ele retorna `null` nos dois casos.

<!-- en: 01a9d23661 -->
## Lendo muitas linhas

```onion
val each = Access::common().eachLine(logText)

val rows    = Outcome::values(each)     // the 995 that read
val defects = Outcome::defects(each)    // the 5 that did not, with line numbers

foreach d: Defect in defects {
  println("line " + d.origin().line() + ": " + d.expected())
}
```

Use `lines()` quando um resultado parcial não fizer sentido: é tudo ou nada, e relata juntos os defeitos de todas as linhas ruins.

<!-- en: 8c2aa9eb3d -->
## Escrita

Um shape escreve além de analisar, e as duas coisas concordam:

```onion
val s = Access::common()
s.parse(s.print(row)).get() == row     // true
```

Nem todo padrão consegue escrever. `\s+` como separador não tem uma forma escrita única (quantos espaços?), então esse shape é só de leitura e diz isso:

```onion
record Pt(x: Int, y: Int) {
  shape loose = re"(-?\d+)\s+(-?\d+)"
}

Pt::loose().canPrint()     // false
```

É uma pergunta que você pode fazer, e não um método que falta em silêncio.

Alguns shapes conseguem escrever e, ainda assim, recusam um valor específico quando escrevê-lo quebraria a ida e volta. `lines()` e `sepBy(separator)` juntam o texto de cada elemento com um delimitador (uma quebra de linha ou o separador), para que, na releitura, um limite real se distinga do conteúdo de um elemento. Se o texto de um elemento já contém esse delimitador, a junção criaria em silêncio um elemento falso. Em vez de escrever errado, os dois lançam `IllegalArgumentException` indicando o índice do elemento:

```onion
val intList: Shape[List[Int]] = intShape.sepBy(",")
intList.print(evilInts)   // throws: element at index 1 contains the separator, ...
```

`shape name = config` tem a mesma proteção um nível acima: uma linha `key = value` vai até o fim da linha, então um valor cujo texto contém uma quebra de linha também não pode ser representado. `print` e `printLossless` lançam uma exceção que nomeia o campo, em vez de inserir uma entrada falsa.

<!-- en: a0f46e4061 -->
## Documentos

Nomear um formato em vez de um padrão lê um documento estruturado, com os nomes dos componentes como chaves:

```onion
record Person(name: String, age: Int) {
  shape doc = json
}

Person::doc().parse("{\"age\": 30}")
//   name: expected String, found absent
```

Os formatos aceitos são `json`, `yaml`, `toml` e `config`. Um nome desconhecido é um erro de compilação (E0076).

<!-- en: d1e2b8041e -->
### Listas, registros aninhados e chaves ausentes

Um shape `json`, `yaml` ou `toml` lê estrutura, não só escalares. Além dos tipos escalares, seus componentes podem ser:

- `List[S]` de um escalar `S`: um array JSON desse escalar
- `R`, um registro que declara o próprio shape json, yaml ou toml: um objeto aninhado
- `List[R]` de um registro assim: um array de objetos
- uma enumeração com `case` que declara um shape json: [um entre vários objetos](#one-of-several)
- um enum sem `case`: o nome de uma constante
- um valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID` ou `URI`: [veja abaixo](#dates-money-and-enums)
- `Map[String, T]` de qualquer um deles: um objeto com chaves quaisquer
- `T?` de qualquer um deles: a chave pode faltar ou ser `null`, e então o componente é `null`

```onion
record Action(owner: String, task: String) {
  shape doc = json
}

record Summary(title: String, decisions: List[String], actions: List[Action], lead: Action?) {
  shape doc = json
public:
  static def nested(): Boolean
    ensures result
  {
    val v = new Summary("sync", ["ship"], [new Action("sato", "review")], null)
    return Summary::doc().parse(Summary::doc().print(v)).get() == v
  }
}
```

Um registro aninhado é lido pelo seu **primeiro** shape json na ordem de declaração, ou pelo primeiro shape yaml ou toml quando não tem nenhum json. O registro pode ser declarado em qualquer lugar e até conter a si mesmo (`record Node(name: String, kids: List[Node])`).

As falhas continuam se acumulando, e cada uma dá o caminho completo de onde ocorreu. Um elemento ruim nunca esconde os irmãos:

```onion
Summary::doc().parse("{\"title\": \"t\", \"decisions\": [\"a\", 3], \"actions\": [{\"owner\": \"o\"}, 5]}")
//   decisions[1]: expected String, found 3
//   actions[0].task: expected String, found absent
//   actions[1]: expected object, found 5
```

Um shape `yaml` lê do mesmo jeito um fluxo de trabalho ou um arquivo compose, um shape `toml` um `Cargo.toml`, e cada defeito indica a linha:

```onion
record Step(name: String?, uses: String?, run: String?) { shape doc = yaml }
record Job(steps: List[Step]) { shape doc = yaml }

val job = Job::doc().parse(Files::readText("job.yaml"))
job.defects().forEach { d -> println(d) }
// <input>:4: steps[1].run: expected String, found 5
```

<!-- en: 65ae96a76b -->
### Datas, dinheiro e enums

Estes tipos não precisam de um shape próprio:

```onion
import {
  java.math.BigDecimal
  java.time.LocalDate
}

enum State { DRAFT, SENT, PAID }

record Invoice(number: String, due: LocalDate, state: State, amounts: Map[String, BigDecimal]) {
  shape doc = json
}

val text = """{"number": "A-1", "due": "2026-01-31", "state": "SENT", "amounts": {"JPY": 1200, "USD": 19.99}}"""
val invoice = Invoice::doc().parse(text).get()
println(invoice.due().plusDays(30L))       // 2026-03-02
println(invoice.amounts()["USD"])          // 19.99

Invoice::doc().parse(text.replace("SENT", "sent")).defects().forEach { d -> println(d) }
// <input>:1: state: expected "DRAFT" or "SENT" or "PAID", found "sent"
```

| Componente | No documento |
|---|---|
| `LocalDate`, `LocalTime`, `LocalDateTime`, `OffsetDateTime`, `Instant` | texto ISO 8601; em TOML, uma data própria do formato |
| `Duration` | `1h30m`, `2d 4h`, `1.5s`, `250ms`, ou texto ISO 8601 como `PT1H30M`. É escrito em ISO 8601 |
| `BigDecimal`, `BigInteger` | um número, lido com todos os dígitos; um texto que contenha um número também é lido |
| um enum | o nome exato da constante |
| `UUID`, `URI` | texto |

<!-- en: 5c7ade45af -->
### Valores padrão

O valor padrão de um componente é usado quando a chave está ausente em um documento `json`, `yaml`, `toml` ou `config`:

```onion
record Service(host: String, port: Int = 8080, note: String? = "none") {
  shape doc = json
}

println(Service::doc().parse("{\"host\": \"a\"}").get())
println(Service::doc().parse("{\"host\": \"a\", \"note\": null}").get())
// Service(host=a, port=8080, note=none)
// Service(host=a, port=8080, note=null)
```

- Uma chave presente é lida como sempre. Um valor errado é um defeito e não recorre ao padrão.
- Um `null` explícito é mantido em um `T?`. Em qualquer outro componente, é um defeito.
- Um valor padrão pode ler um componente anterior: `record Span(from: Int, to: Int = from + 1)`.
- `print` escreve todos os componentes. `parseLossless` e `printLossless` de um shape `config` não acrescentam linha por um padrão que foi usado. Um shape `config` não pode escrever `null` em um componente com valor padrão, e lança `IllegalArgumentException`.
- Shapes de expressão regular e `derive!` não usam valores padrão.

<!-- en: c64a14effd -->
### O que cada formato lê

Só `json`, `yaml` e `toml` leem listas, mapas e registros aninhados. Um shape de expressão regular ou `config` lê um valor por componente: um escalar, uma data, um enum, um `BigDecimal`, um `UUID`:

```onion
import { java.time.Instant }

enum Level { INFO, WARN, ERROR }
record Line(at: Instant, level: Level, text: String) from re"(\S+) (\w+) (.*)"

val line = Line::parse("2026-12-24T10:00:00Z WARN disk is full")
println(line?.level())                                        // WARN
println(Line::parse("2026-12-24T10:00:00Z LOUD disk"))        // null: no such Level
```

Como todos os shapes de um registro leem os mesmos componentes, um registro que os mistura tem o mesmo limite. E0061 nomeia a cláusula que não consegue ler o componente.

Um shape de expressão regular ou `config` aceita `T?`, como os demais: uma chave ausente, ou um grupo de captura que não participou da correspondência, é lida como `null`, e não como o valor substituto não nulo que um componente não anulável ausente recebe (`""` para uma `String`). `derive!(Json, Yaml)` também aceita `T?`: uma chave ausente ou um null do JSON é lido como `null`, e um componente `null` é escrito como um `null` real de JSON/YAML, sem omitir a chave. Nos dois casos, uma chave presente com o tipo errado faz o registro inteiro falhar.

<!-- en: c74b8c01ce -->
### Um entre vários {#one-of-several}

Uma enumeração com `case` lê um objeto que é de um entre vários tipos. A chave `type` diz qual:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Left(number: Int)
  case Closed
}

Event::doc().parse(text) match {
  case Outcome.Ok(Renamed(title)) => println("now " + title)
  case Outcome.Ok(event) => println("something else: " + event)
  case Outcome.Bad(defects) => foreach d in defects { println(d) }
}
```

| Valor | Texto |
|---|---|
| `new Renamed("Plan")` | `{"type":"Renamed","title":"Plan"}` |
| `new Closed()` | `{"type":"Closed"}` |

- A cláusula fica antes do primeiro `case`.
- Um `type` desconhecido ou ausente é um defeito em `type` que lista os casos.
- O JSON Schema é um `anyOf`, e o tipo TypeScript é uma união.

<!-- en: d62ad7f053 -->
### Um JSON Schema para saída estruturada

Um shape json pode descrever os documentos que lê como um JSON Schema, a forma aceita pelo modo de saída estruturada de um LLM. Assim, o registro é a única descrição da resposta, em vez de um registro mais um esquema escrito à mão que precisa ser mantido em sincronia:

```onion
Summary::doc().jsonSchema()
// {"type":"object",
//  "properties":{"title":{"type":"string"},
//                "decisions":{"type":"array","items":{"type":"string"}},
//                "actions":{"type":"array","items":{"type":"object", ... }},
//                "lead":{"anyOf":[{"type":"object", ... },{"type":"null"}]}},
//  "required":["title","decisions","actions"],
//  "additionalProperties":false}
```

Todo objeto é fechado (`additionalProperties: false`) e exige todos os componentes não anuláveis sem valor padrão; um anulável admite `null`. Inteiros viram `integer`, e `Double`/`Float` viram `number`. O esquema é texto JSON; `Json::parse` o transforma em um mapa para incluir no corpo de uma requisição.

`hasJsonSchema()` responde se um shape consegue fazer isso. Só um shape json consegue; o `jsonSchema()` dos demais lança uma exceção em vez de descrever documentos que não lê.

`describe(component, text)` anexa uma `"description"` a um componente, para a orientação por campo que um esquema escrito à mão traz. A qualidade da saída estruturada depende dela, e nenhuma mudança na linguagem é necessária:

```onion
val schema = Summary::doc()
  .describe("title", "a one-line summary of the decision")
  .describe("risk", "1 (low) to 5 (high)")
  .jsonSchema()
```

Ele retorna um novo shape; a análise e a escrita não mudam, e as chamadas se encadeiam. Lança `UnsupportedOperationException` onde `jsonSchema()` falharia, e `IllegalArgumentException` para um nome de componente que o shape não tem.

<!-- en: 05c294239e -->
## Arquivos e URLs

```onion
val one  = file"person.json".read(Person::doc())
val many = file"access.log".eachLine(Access::common())
val api  = http"https://example.com/p".read(Person::doc())
```

Todo defeito traz o caminho ou a URL, então uma falha diz *qual* recurso foi. Um arquivo ilegível também é um defeito, não uma exceção: ler algo que pode não estar lá é o caso normal em uma fronteira.

O método é `read`, e não `as`, porque `as` é a palavra-chave de conversão.

<!-- en: c690ea02eb -->
## Shapes sem perda: L1 e L2

Todo shape que escreve garante **L1**, a lei de ida e volta: `parse(print(v)) == Ok(v)`. A lei inversa, **L2**, `print(parse(t)) == t`, é falsa em geral, por motivos comuns: `"007"` é um `Int` perfeitamente válido que é escrito como `"7"`, e dois documentos que diferem só nos espaços são analisados do mesmo jeito. Um shape que também satisfaz L2 é **sem perda**, e é sobre isso que se constrói o editar e escrever de volta.

`shape name = config` é o primeiro shape sem perda: um documento `key = value` com comentários. `parseLossless` retorna o valor junto com um `Residue`, tudo o que o shape não consumiu: comentários, linhas em branco, ordem das chaves, espaçamento, chaves desconhecidas e a grafia original de cada valor. `printLossless` junta os dois novamente:

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
public:
  static def l2(): Boolean
    ensures result
  {
    val t = "# prod\nhost = h\nport = 007\ndebug = true\n"
    val r = Server::cfg().parseLossless(t).get()
    return Server::cfg().printLossless(r.value(), r.residue()) == t
  }
}
```

O ponto principal é o predicado `ensures result`: L2 não é um comentário, é verificada automaticamente na compilação, e um shape que deixasse de satisfazê-la deixaria de compilar. A edição passa pelo mesmo par: ao mudar um componente, só o lugar do valor dele é reescrito; um componente *sem mudança* mantém a grafia original, então `007` continua `007`, a menos que o programa realmente mude a porta.

A ausência de perda é uma afirmação, não um padrão: `isLossless()` responde com honestidade, um shape com perda recusa `parseLossless` em vez de fingir com um resíduo vazio, e um resíduo só é aceito pelo shape que o produziu.

Um valor `String` em um arquivo de configuração segue uma única regra: texto entre aspas duplas é lido literalmente, e todo o resto perde os espaços das pontas. `print` só põe aspas quando é preciso (espaços nas pontas, início com `"` ou ` #` no texto), então uma ida e volta L1 nunca perde um espaço:

| No arquivo | É lido como |
|---|---|
| `name = "Alice"` | `Alice` |
| `name =   Alice  ` | `Alice` |
| `name = "  Alice  "` | `  Alice  ` |
| `name = Alice   # admin` | `Alice` |
| `name = "A #1"  # admin` | `A #1` |
| `name = a#b` | `a#b` |

Um espaço seguido de `#` inicia um comentário no fim da linha, em qualquer componente. Ponha entre aspas um valor que precise de ` #`. Uma edição por `printLossless` mantém o comentário da linha.

Dentro das aspas, `\"` é uma aspa e `\\` uma barra invertida; qualquer outra barra invertida fica como está. Um valor entre aspas sem a `"` final, ou com uma `"` solta dentro, é um `Defect` na sua linha.

<!-- en: 3c7a3189b5 -->
### Editando um arquivo pela lente

`Lossless` é uma lente: `edit` concentra a mudança no valor, e `render` remonta o texto a partir do resíduo. Com `file"..."` fornecendo uma leitura fiel byte a byte, “mudar uma chave da configuração sem destruí-la”, a tarefa que todo editor de configuração improvisado erra, são três linhas; e, dentro de uma `tool`, a escrita é um efeito declarado e verificado:

```onion
val lens = file(path).readLossless(Server::cfg()).get()
val out  = lens.edit { v -> v.copy(port = 9090) }.render()
Files::writeText(path, out)
```

Depois disso, `diff` mostra exatamente uma linha alterada. A demonstração (`run/ConfigEditDemo.on`) roda isso como uma tool, então `--plan` mostra a leitura e a escrita antes que qualquer coisa aconteça.

<!-- en: 6023207c41 -->
## Verificando um shape na compilação

Uma `static def` que retorna `Boolean` e declara `ensures result` roda na compilação, então a propriedade de ida e volta pode ser verificada automaticamente. Com parâmetros, ela é verificada por amostragem:

```onion
record Pt(x: Int, y: Int) {
  shape text = re"(-?\d+),(-?\d+)"
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::text().parse(Pt::text().print(p)).get() == p
}
```

Um predicado com um parâmetro de tipo que não pode ser amostrado é um erro (E0113), não uma omissão silenciosa: uma verificação que não roda não pode parecer uma que passou.

<!-- en: 13975a5aed -->
## Escrevendo seu próprio shape

As derivações incluídas (`re""`, `json`, `yaml`, `toml`, `config`) são de propósito um conjunto fechado, e suas leis vêm junto. Para um formato que o compilador não conhece (registros de largura fixa, quadros binários, um protocolo próprio), implemente `onion.Shape[T]` diretamente:

```onion
class FixedWidth conforms Shape[Person] {
public:
  def this {}
  def parse(text: String, origin: Origin): Outcome[Person] { ... }
  def canPrint(): Boolean = true
  def print(v: Person): String { ... }
  def describe(): String = "fixed-width Person"
}

def fixedWidthL1(): Boolean
  ensures result
{
  val s = new FixedWidth()
  val v = new Person("KOTA", 42)
  return s.parse(s.print(v)).get() == v
}
```

Os combinadores `eachLine`, `sepBy`, `xmap` e `orElse` vêm de graça, e as falhas usam o mesmo vocabulário `Outcome`/`Defect` de todos os shapes incluídos.

A compilação verifica a ida e volta de um shape escrito por você sem que você peça. Ela gera valores de amostra e exige que `parse(print(v))` devolva `v`:

- Um valor que não volta igual é um erro de compilação (**E0114**), e a mensagem o mostra.
- Sobrescreva `printable(v)` quando o shape só puder imprimir alguns valores.
- Um tipo de valor do qual não se podem gerar amostras dá o aviso W0022, e um shape que faz E/S, o W0023.
- Um shape que só analisa indica isso com `canPrint(): false`, e não é verificado.

Um predicado como `fixedWidthL1` acrescenta um valor escolhido por você. Se for falso, é E0113.

<!-- en: 7b40655664 -->
## Quando usar `Shapes` diretamente

`onion.Shapes` oferece, como API comum, as mesmas quatro construções que `shape name = ...` deriva, para um shape de um tipo que você não declarou:

- `Shapes::regex`: a forma `re"..."`
- `Shapes::json`: a forma `json`; sua sobrecarga de cinco argumentos recebe as marcas de componente estendidas (`List[Int]`, `Nested`, um `?` final) e, por componente, uma função que devolve o shape aninhado
- `Shapes::yaml`: a forma `yaml`
- `Shapes::toml`: a forma `toml`
- `Shapes::config`: a forma `config`, sem perda (`parseLossless`/`printLossless`) como `shape name = config`

<!-- en: 357ead54ab -->
## Veja também

- [Scripts](scripting.md): literais com esquema, `|>`, CLI automática
- [Especificação da linguagem](../reference/specification.md#records)
- `run/BrokenLogDemo.on`: tudo isso em um só programa
