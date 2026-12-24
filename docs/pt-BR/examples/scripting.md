<!-- en: 30948890a4 -->
# Exemplos de scripts e linha de comando

O Onion funciona bem para scripts de linha de comando e pequenas tarefas de automação. Esta página mostra padrões práticos para ler argumentos, executar processos e ler e gravar arquivos.

<!-- en: cc857aecb2 -->
## Ler argumentos da linha de comando

Use o módulo `Args` para ler indicadores, opções e argumentos posicionais.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

Execute com:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Ler e gravar arquivos

Use os literais de recurso `file"..."`, ou a função `file(...)` para caminhos dinâmicos.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

Arquivos CSV também são aceitos:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Executar comandos do shell

O módulo `Proc` facilita executar programas externos e capturar a saída.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

Você também pode executar pipelines pelo shell:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Importações estáticas para scripts mais limpos

Importe métodos estáticos específicos para não repetir o nome da classe:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Você também pode importar todos os membros estáticos de uma classe:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Exemplo completo: linha de comando e arquivo de configuração

**`ConfigApp.on`** combina a leitura de argumentos com um arquivo de configuração YAML.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

Execute com:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Exemplo de pipeline de processos

**`ShellPipeline.on`** executa `wc`, `sort` e `head` como um pipeline.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Conversor de unidades com métodos de extensão

**`UnitConverter.on`** usa métodos de extensão para acrescentar conversões de unidades a `Double`.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## Ler um log e informar as linhas que não puderam ser lidas

`parseAll` descarta sem deixar vestígios uma linha malformada. Um shape devolve um `Outcome` por linha, então você tem tanto as linhas lidas quanto os motivos da falha das demais, com números de linha.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## Editar uma configuração sem destruí-la

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

Comentários, linhas em branco, ordem das chaves, espaços e chaves desconhecidas são preservados; `diff` mostra uma única linha. `--plan` mostra a leitura e a gravação antes que algo aconteça.

<!-- en: 33ccf282a7 -->
## Próximos passos

- [JSON e HTTP](json-http.md) - Scripts para rede e formatos de dados
- [Tratamento de erros](error-handling.md) - Validar entradas e tratar falhas
- [Executor de scripts](../tools/script-runner.md) - Executar scripts diretamente
