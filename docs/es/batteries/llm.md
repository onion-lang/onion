<!-- en: 8520e57242 -->
# Batería LLM (`onion-llm`)

`onion-llm` es la primera *batería* de Onion: una biblioteca opcional que se publica como artefacto de Maven propio, junto a `onion.jar` y no dentro de él. Llama a Claude mediante la Messages API de Anthropic y lee la respuesta como un registro con tipos, con el mismo `Shape` que ya lee tus archivos JSON:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

El registro es la única descripción de la respuesta. `Summary::doc().jsonSchema()` se envía como formato de la salida estructurada, así que el modelo queda limitado a esa forma. `Summary::doc().parse(...)` lee la respuesta, así que lo que aun así no encaje vuelve como defectos con rutas como `actions[1].owner`, no como una excepción.

<!-- en: 7f2ba5e6dd -->
## Instalación

Las versiones se publican en Maven Central como `org.onion-lang:onion-llm`, con el mismo número de versión que Onion. A un script le basta la línea `//> using dep` (consulta el [ejecutor de scripts](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Un proyecto la incluye en `onion.toml`:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Coordenadas | `org.onion-lang:onion-llm:<version>` |
| Paquete | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Depende de | `com.anthropic:anthropic-java` 2.68.0 (el SDK oficial de Java) |
| Runtime de Onion | `org.onion-lang:onion`, `provided`: los scripts ya se ejecutan con `onion.jar`, así que la batería no trae una segunda copia |

El runtime de Onion es `provided` a propósito. `//> using dep` y `[dependencies]` ponen todas las dependencias transitivas en el classpath, así que una dependencia normal cargaría un segundo compilador (con su ASM, JLine y LSP4J), quizá de otra versión, junto al que ejecuta el script. Un programa en Java o Kotlin que use la batería directamente declara por su cuenta `org.onion-lang:onion`, en la misma versión.

<!-- en: 7ed3376294 -->
### Una versión sin publicar

Para probar una batería que aún no se ha publicado, crea un repositorio de Maven desde una copia del código de Onion:

```bash
./build.on maven --version 0.135.0-local
```

Esto también ejecuta las pruebas de la batería. El repositorio queda en `target/standalone/maven`, dentro de esa copia, y solo contiene la versión que indiques.

Después indica ese repositorio junto a la dependencia, como URL `file:` absoluta. Usa `//> using repository` en un script o `[[repositories]]` en `onion.toml`:

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

En Windows, la URL tiene este aspecto: `file:///C:/Users/you/onion/target/standalone/maven`.

`onion.jar` no cambia: la batería y el SDK solo están en el classpath de los scripts y proyectos que los piden.

<!-- en: 3ce6432584 -->
## La API

`Llm::claude()` devuelve un `Claude`: una descripción inmutable de un cliente. Cada paso del constructor devuelve un `Claude` nuevo y deja el original como estaba, así que puedes compartir un cliente base y especializarlo. Construirlo no tiene efectos; solo `ask` y `text` llaman a la API.

| Método | Significado |
|---|---|
| `Llm::claude()` | Los valores por defecto de más abajo |
| `Llm::claude(model)` | Los valores por defecto con otro modelo |
| `.model(id)` | El identificador del modelo, por ejemplo `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, el límite de la salida |
| `.system(text)` | El prompt de sistema (`null` lo quita) |
| `.fallbacks(on)` | La alternativa ante rechazos en el servidor, activada por defecto |
| `.baseUrl(url)` | Envía las peticiones a otro lugar: una pasarela, un proxy, un servidor local simulado en las pruebas |
| `.apiKey(key)` | Usa esta clave en lugar de obtenerla del entorno |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: una respuesta leída con un shape `json` |
| `.text(prompt)` | `Result[String, LlmError]`: una respuesta de texto libre |

Un paso del constructor que recibe un valor incorrecto (`effort("extreme")`, `maxTokens(0)`, un `baseUrl` relativo) lanza `IllegalArgumentException` allí donde está escrito. Lo mismo hace `ask` con un shape sin JSON Schema: solo lo tiene un shape `shape name = json` (`Shape.hasJsonSchema()`), y pasar un shape de expresión regular o de config es un error de programación, no algo que se deba descubrir en una respuesta. El constructor de `Http::request` sigue las mismas reglas.

<!-- en: bd992bc019 -->
### Valores por defecto

| Ajuste | Por defecto | Se cambia con |
|---|---|---|
| Modelo | `claude-opus-5-5` | `.model(...)` |
| Esfuerzo (effort) | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Alternativa ante rechazos | **activada**: `fallbacks: "default"` con la cabecera beta `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Credenciales | `ANTHROPIC_API_KEY` o un perfil de `ant auth login` | `.apiKey(...)` |
| Reintentos | los del SDK: 2 reintentos con esperas crecientes ante 429, 5xx y fallos de conexión | — |

La alternativa ante rechazos está activada por defecto. Cuando un clasificador de seguridad rechaza una petición, la API la vuelve a ejecutar en el servidor con el modelo alternativo que Anthropic recomienda para esa categoría, en lugar de devolverte el rechazo. Solo ves `LlmError.Refusal` cuando todos los modelos de la cadena la han rechazado. `.fallbacks(false)` no envía ni el campo `fallbacks` ni la cabecera beta, así que una petición rechazada vuelve directamente como rechazo.

La batería nunca envía un parámetro `thinking`. Claude Opus 5.5 siempre razona, y responde con un 400 tanto a `thinking: {type: "disabled"}` como a un presupuesto de tokens. El control es el esfuerzo: menos esfuerzo significa menos razonamiento. Las peticiones no usan streaming.

Las credenciales se obtienen como en `fromEnv()` del SDK: `ANTHROPIC_API_KEY` (o `ANTHROPIC_AUTH_TOKEN`) y, si no, un perfil de `ant auth login`. Se respeta `ANTHROPIC_BASE_URL`, y `.baseUrl(...)` tiene prioridad sobre ella. Si no hay ninguna credencial, la petición sale igualmente, sin autenticar, y vuelve como `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Cómo se lee una respuesta

Cada llamada comprueba la respuesta en un orden fijo:

1. `stop_reason: "refusal"` se convierte en `LlmError.Refusal`, con la categoría y la explicación de `stop_details` cuando la API las da. Un rechazo es un HTTP 200, así que se comprueba antes de leer el contenido.
2. `stop_reason: "max_tokens"` (o `"model_context_window_exceeded"`) se convierte en `LlmError.Truncated`, que conserva el texto parcial.
3. En los demás casos, la respuesta es el texto de los bloques de texto; los bloques de razonamiento se omiten. `text` lo devuelve. `ask` lo lee con `shape.parse`, y un `Outcome.Bad` se convierte en `LlmError.Invalid` con todos los defectos y el texto original.

<!-- en: 411b743897 -->
## Errores

`LlmError` es una interfaz sellada con cinco registros anidados. Un patrón nombra un tipo anidado con un punto, y en un `match` sobre un tipo sellado se comprueba que no falte ningún caso. Por eso el `match` del principio de esta página no necesita `case _`, y olvidar un caso es un error de compilación (E0042).

| Caso | Componentes | Cuándo |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | No hubo respuesta HTTP: la conexión falló o se cortó, la respuesta no se pudo leer o no se pudo resolver una fuente de credenciales configurada |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | La API respondió con un estado de error. `errorType()` es el tipo de error de la API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` es true para 429 y 5xx; el SDK ya los ha reintentado |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Los dos componentes pueden ser null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | La salida llegó a `max_tokens`: aumenta `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | La respuesta no se puede leer con el shape |

Cada caso tiene además `describe()`, que lo resume en una línea.

El tipo del error de la API es `errorType()`, no `type()`: `type` es una palabra reservada en Onion, así que `e.type()` no se podría analizar.

Los errores son valores: `ask` y `text` los devuelven en un `Err` y nunca los lanzan. Las excepciones son los errores de programación de arriba (`IllegalArgumentException`) y un hilo interrumpido.

<!-- en: 90ba1f8fa3 -->
## Efectos y `--plan`

El jar de la batería incluye una tabla de efectos en `META-INF/onion/effect-table.txt`:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Construir un cliente es `pure`. `ask` y `text` son `net` (hacia `api.anthropic.com`) y `env` (leen `ANTHROPIC_API_KEY`). Los valores de error son `pure`.

El compilador lee esta tabla del jar que está en el classpath (consulta la [referencia de efectos](../reference/effects.md)). Por eso un `tool` que llama a Claude declara los efectos reales, y omitir `net` o `env` es un error (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` muestra lo que tocaría el tool, sin llamar a la API:

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## Probar sin clave de API

Dirige el cliente a un servidor local que responda como la Messages API. Para eso existen `baseUrl` y `apiKey`. Una prueba que nunca deba llegar a la red puede arrancar un `onion.Server`, servir una respuesta preparada y detenerlo después:

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

Una respuesta preparada tiene la forma de la Messages API: `content` con un bloque de razonamiento seguido de uno de texto, y un `stop_reason`. Para un rechazo, `content` está vacío, `stop_reason` es `"refusal"` y `stop_details` lleva `category` y `explanation`.

<!-- en: 9bbc546767 -->
## Compilar la batería

La batería está en `batteries/llm`. Nunca forma parte de `onion.jar`. Una sola tarea la compila y la prueba:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Las pruebas nunca llegan a la red. Dirigen el cliente a un `com.sun.net.httpserver.HttpServer` local que devuelve JSON preparado de la Messages API y registra cada petición, de modo que pueden comprobar lo enviado: el modelo, `output_config.effort`, el JSON Schema del shape como `output_config.format`, `fallbacks: "default"` y la cabecera beta.
