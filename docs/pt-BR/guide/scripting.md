<!-- en: 592c9d6056 -->
# Scripts

O Onion foi feito para substituir scripts de shell quando o bash já não dá conta deles. Esta página percorre de ponta a ponta as ferramentas para escrever scripts.

<!-- en: 275a0da261 -->
## Executar scripts

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Scripts podem usar um shebang:

```onion
#!/usr/bin/env onion
println("hello")
```

As instruções de nível superior são executadas em ordem; `args` contém a linha de comando. Com erros de compilação, o código de saída é diferente de zero.

<!-- en: fa4e5194d6 -->
## Argumentos da linha de comando

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

Chame `flag(..)` e `option(..)` **antes** de `positional()`. `--verbose a.txt` pode ser um sinalizador seguido de um arquivo ou uma opção com valor; o analisador decide quando você pergunta. Se `flag("verbose")` for a única pergunta, `a.txt` volta para `positional()`. Se você ler `positional()` primeiro, `a.txt` ainda não está lá.

<!-- en: c64dc96ceb -->
## Executar comandos externos

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

As variantes `Proc::runIn(dir, ...)` recebem um diretório de trabalho. `Proc::command("make").eachLine { l -> ... }` entrega a saída à medida que ela chega, e `Proc::command("node", "api.js").start()` executa um comando [ao mesmo tempo que o script](../reference/stdlib.md#proc-module).

<!-- en: 5c0426ca91 -->
## Perguntas, cores e progresso

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Tudo isso se comporta bem em um pipe e na CI: sem cores, sem barra, e uma pergunta com resposta predefinida a usa. Veja [o módulo Terminal](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Arquivos e padrões glob

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON e HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` devolve um valor navegável: entre em objetos e arrays por índice e depois converta com `asString` / `asInt` / `asDouble` / `asBoolean`; `isNull()` indica caminhos ausentes em vez de lançar uma exceção.

<!-- en: ebf03e4cff -->
## Literais com prefixo

`re"..."` / `file"..."` / `http"..."` são literais de string BRUTOS (as barras invertidas passam intactas, sem precisar escrever `\\d`) que viram as chamadas `re(...)`, `file(...)`, `http(...)`:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

O literal e a função são equivalentes, então para valores dinâmicos basta usar `file(path)`.

O prefixo não se limita a `re`/`file`/`http`: **qualquer identificador** seguido imediatamente de uma string bruta é um literal que vira `prefix("...")`. Você pode criar os seus definindo uma função com esse nome, sem nenhum mecanismo extra:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

O identificador precisa estar colado às aspas (`prefix"..."`); com um espaço (`prefix "..."`), é um identificador comum seguido de uma string. Uma palavra reservada seguida de uma string não muda: `return"x"` continua sendo `return "x"`, e não uma chamada. Um prefixo não definido dá o erro normal de "método não encontrado", não um erro léxico.

<!-- en: d2171cc26b -->
## Registros com padrão

Associe uma expressão regular a um registro e um analisador tipado é derivado dela: os grupos de captura são convertidos para os tipos dos componentes:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

Para saber por que uma linha falhou em vez de receber `null`, use uma cláusula `shape`. O guia de shapes tem uma tabela sobre [qual usar](shapes.md#from-re-or-shape).

<!-- en: 6014fea5de -->
## Derivar a serialização com `derive!`

`derive!(Json)` / `derive!(Yaml)` geram as duas direções de um formato a partir da forma do registro, sem serializador escrito à mão. `derive!` é uma macro (o `!` marca a expansão no local de uso), não uma classe de tipos. Escreva com `u.toJson()` e leia com `User::fromJson(s)`.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Todos os formatos compartilham um mesmo núcleo `toMap` / `fromMap`; para acrescentar um formato, basta um tipo da biblioteca padrão com `parse` / `stringify` sobre o `Map` compartilhado, e a macro não muda. `derive!(...)` e uma cláusula `from re"..."` podem conviver em um registro. Os tipos de componente aceitos são os escalares String / Int / Long / Double / Float / Boolean / Short / Byte, um enum, um valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e o `T?` de qualquer um deles; uma lista ou um registro aninhado é erro de compilação (E0062). Um marcador desconhecido é E0063.

<!-- en: 57c99ab3eb -->
## Verificações que a compilação executa

O compilador executa um `static def` que devolve `Boolean` e declara `ensures result` toda vez que compila o script. A especificação fica ao lado do código, e não em uma suíte de testes separada:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Sem parâmetros:** o método deve devolver `true`.
- **Com parâmetros:** o compilador gera valores de amostra, e o método deve devolver `true` para todos. `roundtrip` verifica se `parse` lê de volta o que `format` escreveu.
- **Uma verificação que falha** é um erro de compilação (E0113). A mensagem mostra os valores que falharam.
- **Um tipo de parâmetro do qual não se podem gerar amostras** também é E0113, e não uma omissão silenciosa.

<!-- en: 3ba22ea000 -->
## Operador de pipeline

`e |> f` chama `f(e)`; `e |> f(a)` insere `e` como primeiro argumento. Uma quebra de linha antes de `|>` continua o pipeline:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## CLI automática

De um `main` de nível superior com parâmetros tipados é derivada toda a interface de linha de comando: os parâmetros obrigatórios são posicionais, os que têm valor padrão viram opções `--name` (os `Boolean` viram chaves liga/desliga) e, em caso de erro, uma linha de uso é gerada:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

As opções aceitam `--name value` e `--name=value`; `--help` (ou `-h`) mostra o uso gerado e encerra. Um parâmetro em camelCase também é uma opção em kebab-case: `def main(makeSample: Boolean = false)` aceita `--make-sample` (a que aparece no uso) e `--makeSample`.

Uma `List` recebe vários valores. Sem valor padrão, ela recolhe os argumentos restantes; com um, é uma opção que pode ser repetida:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

O `Int` que `main` devolve é o código de saída, então um shell ou uma tarefa de CI consegue detectar uma falha:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Juntando tudo

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
