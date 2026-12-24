<!-- en: 30948890a4 -->
# Ejemplos de scripting y línea de comandos

Onion va bien para scripts de línea de comandos y pequeñas tareas de automatización. Esta página muestra patrones prácticos para analizar argumentos, ejecutar procesos y leer y escribir archivos.

<!-- en: cc857aecb2 -->
## Analizar argumentos de la línea de comandos

Usa el módulo `Args` para analizar indicadores, opciones y argumentos posicionales.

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

Ejecútalo con:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Leer y escribir archivos

Usa los literales de recurso `file"..."`, o la función `file(...)` para rutas dinámicas.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

También se admiten archivos CSV:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Ejecutar comandos del shell

El módulo `Proc` facilita ejecutar programas externos y capturar su salida.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

También puedes ejecutar tuberías a través del shell:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Importaciones estáticas para scripts más limpios

Importa métodos estáticos concretos para no repetir el nombre de la clase:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

También puedes importar todos los miembros estáticos de una clase:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Ejemplo completo: línea de comandos y archivo de configuración

**`ConfigApp.on`** combina el análisis de argumentos con un archivo de configuración YAML.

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

Ejecútalo con:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Ejemplo de tubería de procesos

**`ShellPipeline.on`** ejecuta `wc`, `sort` y `head` como una tubería.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Conversor de unidades con métodos de extensión

**`UnitConverter.on`** usa métodos de extensión para añadir conversiones de unidades a `Double`.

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
## Leer un log e informar de las líneas que no se pudieron leer

`parseAll` descarta sin dejar rastro una línea mal formada. Un shape devuelve un `Outcome` por línea, así que tienes tanto las filas como los motivos por los que falló el resto, con números de línea.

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
## Editar una configuración sin destruirla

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

Los comentarios, las líneas en blanco, el orden de las claves, los espacios y las claves desconocidas se conservan; `diff` muestra una sola línea. `--plan` muestra la lectura y la escritura antes de que ocurra nada.

<!-- en: 33ccf282a7 -->
## Próximos pasos

- [JSON y HTTP](json-http.md) - Scripts para la red y los formatos de datos
- [Manejo de errores](error-handling.md) - Validar entradas y tratar fallos
- [Ejecutor de scripts](../tools/script-runner.md) - Ejecutar scripts directamente
