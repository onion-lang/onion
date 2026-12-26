<!-- en: 46413d8519 -->
# Tools y capacidades

Un `tool` es una función con una frontera: dice de antemano qué puede hacerle al mundo exterior al programa, y el compilador se asegura de que lo cumpla.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

La cláusula `requires` enumera *capacidades*: efectos que el cuerpo puede producir, cada uno ligado, si quieres, al parámetro a través del cual actúa. Si el cuerpo, o cualquier cosa que llame, por indirecta que sea, produce un efecto que la cláusula no declara, el programa no compila.

<!-- en: 4fc16c5691 -->
## El trato: inferencia en todas partes, declaración en la frontera

Las funciones corrientes nunca llevan anotaciones de efectos. El compilador deduce qué puede hacer cada una mirando su cuerpo y uniendo los resultados a través de las llamadas (la [referencia de efectos](../reference/effects.md) describe el vocabulario y el análisis). Los efectos se declaran en un único lugar, la frontera de un `tool`, y la comprobación compara la declaración con lo deducido:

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

No hay polimorfismo de efectos, ni variables de efecto en las firmas corrientes, ni manejadores. Esa contención es deliberada: se busca una promesa comprobable en el borde de un programa, no un sistema de efectos para todo el lenguaje.

<!-- en: 26be005acf -->
## Qué aspecto tiene una infracción

Un tool que solo declara `read` y luego escribe no compila, y el diagnóstico nombra el efecto, el método llamado y la llamada exacta que lo introdujo:

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

La comprobación también es honesta en el otro sentido. Una capacidad que el cuerpo no puede ejercer es un error, no un adorno: un tool que declara `net` y nunca toca la red declara de más y recibe `E0078`. Y una capacidad que no está en el vocabulario, o que nombra un parámetro que el tool no tiene, es `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` se admite, no se da por inexistente

Un método de Java del que la tabla de efectos no puede responder tiene efectos *desconocidos*; ninguna tabla cubrirá jamás el JDK y todos los jar de un classpath. Tratar lo desconocido como prohibido acabaría con la interoperabilidad; tratarlo como inofensivo convertiría la garantía en una mentira. Por eso `unknown` se propaga como cualquier otro efecto y debe admitirse expresamente en la frontera:

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Sin la cláusula, el lugar de la llamada recibe `E0077` con el nombre `unknown`. Con ella, el contrato del tool es veraz: «esto hace algo que el análisis no puede acotar».

<!-- en: e5539d9ba4 -->
## Lo que cuesta un tool en ejecución: nada

Los efectos se comprueban durante la comprobación de tipos y ahí se borran. Un `tool` se compila exactamente al mismo bytecode que la función equivalente; las pruebas del compilador lo garantizan desensamblando ambos y comparándolos instrucción por instrucción. La frontera es una promesa en tiempo de compilación, no un entorno aislado en ejecución: llamar a un tool no cuesta nada, y en ejecución no impide nada. Lo que garantiza es más limitado y más útil: *un tool que compila no puede hacer a escondidas más de lo que dice su declaración*.

<!-- en: 3b0f24eeab -->
## Dos detalles que conviene conocer

Los efectos de un cierre se atribuyen a la función que lo *crea*, no a la que acaba invocándolo. Si un tool construye una lambda que imprime, necesita `console` aunque la lambda solo se invoque en otro sitio: el lugar de creación es el que el comprobador siempre puede ver.

Además, `tool` y `requires` son palabras clave contextuales: solo `tool name(` abre una declaración y solo `requires {` abre la cláusula, así que ambas siguen sirviendo como identificadores corrientes en el código existente.

<!-- en: 724fefb8fb -->
## De la declaración a la línea de comandos

Un script que declara tools en el nivel superior, y que no tiene `main` propio ni sentencias de nivel superior, *es* un programa de línea de comandos. El compilador deriva todo de las declaraciones. Aquí `ingest` recibe además `count: Int = 3` y `loud: Boolean = false`, y declara `console`:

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

El contrato es la única fuente. `--contract` lo imprime tal cual para que lo lea un agente; `--help`, el análisis de opciones, la conversión de tipos y los mensajes de error se derivan de él en ejecución, y la llamada tipada a tu tool se deriva de la misma declaración al compilar. Los parámetros obligatorios son posicionales; los que tienen valor por defecto se convierten en opciones `--name` (`--count 5` o `--count=5`); los `Boolean`, en interruptores. Un parámetro en camelCase responde tanto a su opción en kebab-case como a su propio nombre: `maxRows` es `--max-rows` o `--maxRows`, y `--help` muestra la forma kebab-case; dos parámetros que compartirían una opción (`parseURL` y `parseUrl`) son un error de compilación (`E0093`). Un valor por defecto que no aparece en la línea de comandos se evalúa como la expresión original, en el lenguaje; nunca pasa por una cadena.

El análisis y la conversión de tipos que hay detrás de `--help` y de las opciones es código generado que llama a `onion.Cli`, un módulo de más bajo nivel que también puedes usar directamente; consulta el [módulo `Cli`](../reference/stdlib.md#cli-module) en la referencia de la biblioteca estándar.

Un valor por defecto que no es un literal (por ejemplo, `= retries() + 1`) no tiene un valor que el contrato pueda citar, así que su entrada lleva `"defaultComputed":true` en lugar de la clave `"default"`. `--help` lo describe como `(default: computed at call time)`, y `--plan` presenta un operando sin dar que esté ligado a ese parámetro como un valor por defecto calculado, en lugar de inventar u omitir un valor: la misma regla de honestidad que `--plan` aplica en todo lo demás.

Un `--` suelto termina las opciones: todo lo que sigue es un valor, se escriba como se escriba, así que un tool puede recibir un argumento que empiece por `--`. Las tres opciones de modo (`--help`, `--contract`, `--plan`) se excluyen entre sí, y pasar dos es un error, no una elección silenciosa entre ellas. Los nombres de los tools deben ser distintos (`E0082`), porque el nombre es lo único con lo que la línea de comandos puede elegir.

Los fallos son códigos de salida, no `System.exit`: si falta un argumento posicional, si un valor no corresponde al tipo declarado o si una opción es desconocida, se imprime un mensaje con el argumento y el tipo esperado, y `main` devuelve `1`. Si un script declara varios tools, el primer argumento elige uno por su nombre, como un subcomando, y el contrato lleva una entrada por tool.

El tipo de retorno de un tool decide qué imprime y su código de salida:

| Tipo de retorno | Código de salida | Salida |
|-------------|-----------|--------|
| `Int` | el valor devuelto (el sistema operativo conserva los 8 bits bajos, así que `256` sale con `0`) | ninguna |
| `void` | `0` | ninguna |
| cualquier otro (`String`, `Long`, `Boolean`, un registro...) | `0` | el valor, en una línea de la salida estándar |

Por tanto, un `Int` es un estado, no una respuesta: `return lines.size` en un tool que cuenta no imprime nada y termina con un código distinto de cero, que un shell o un paso de CI interpreta como fallo. Imprime tú la respuesta y devuelve `0`:

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Todo parámetro de todo `tool` debe ser de un tipo convertible desde la línea de comandos (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, una enumeración o una `List` de estos), porque no hay una forma general de analizar un tipo cualquiera a partir de una cadena. Un `tool` con un parámetro de otro tipo (un registro, por ejemplo) no compila, y el mensaje nombra el tool y el parámetro, en lugar de compilar sin avisar un script que nunca lo llama.

Un parámetro de tipo enumeración recibe el nombre de una de sus constantes, en mayúsculas o minúsculas:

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

La enumeración debe declararse en el propio módulo del tool, en cualquiera de sus archivos, y sus constantes no pueden ser `case`. `--help` enumera las constantes, y el contrato las incluye como `"choices"`.

Una `List` admite varios valores. Sin valor por defecto toma todos los argumentos que quedan; con él, es una opción que se puede repetir:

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

Una lista sin valor por defecto debe ser el último parámetro obligatorio. Su entrada en el contrato lleva `"element":"String","repeated":true` junto al tipo.

La línea de capacidades de `--help` y el campo `capabilities` del contrato no son documentación: son la declaración comprobada de la sección anterior. Lo que el contrato dice que el tool puede hacer es lo que el compilador ha demostrado que no puede superar.

<!-- en: b7656a8a2d -->
## `--plan`: qué haría una ejecución, sin hacerla

Aquí está la recompensa de las capacidades comprobadas. Como el compilador sabe lo que puede hacer el cuerpo, la CLI puede decir qué haría una *invocación concreta*, es decir, el conjunto de efectos declarado con los valores reales de los argumentos, y terminar sin hacer nada de ello:

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Una capacidad liga un efecto a un *parámetro*, así que `write derived from dst = …` dice que la escritura pasa por `dst`, no que la ejecución toque exactamente esa ruta: el cuerpo puede construir `dst + ".1"` a partir de ella. Los argumentos se analizan igual que en una ejecución real: un valor incorrecto hace fallar el plan como haría fallar la ejecución, y un operando que se deja en su valor por defecto muestra el del contrato. Las reglas de honestidad son estrictas en los dos sentidos. Un efecto ambiental (`console`, `clock`, `env`, `rand`) se nombra sin más. Un operando que el análisis no puede ligar a un parámetro se presenta como `(operand not statically known)`, nunca se adivina. Y un cuerpo que lleva `unknown` lo dice en voz alta:

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Un plan que omitiera en silencio lo que no puede describir sería peor que no tener plan. Eso es lo que hace que el simulacro sea *fiable* y no decorativo: una CLI derivada de una firma es algo corriente; un plan derivado del conjunto de efectos comprobado exige saber qué hace el cuerpo.

<!-- en: 31469c8a36 -->
### Operandos que el código fuente deja escritos

Una capacidad sin parámetro (`net`, `exec`, `env`, `read`, `write`) no está ligada a ninguno, pero su operando suele estar en el código fuente como literal: el servidor de la API, el comando externo que ejecuta el tool, la variable de entorno que lee. `--plan` los imprime:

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

El compilador lee, de cada llamada que el tool puede alcanzar (su cuerpo, los cierres que crea y los métodos del propio programa que llama, directa o indirectamente):

| Efecto | Operando mostrado | Se lee de |
|--------|---------------|-----------|
| `net` | el servidor (y el puerto) | la URL de `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (a través de los pasos del constructor hasta `send()`), un recurso `http"…"`, `Net::connect` |
| `exec` | el comando, con `…` por cada argumento que no es un literal | las palabras del comando de `Proc::capture`/`run`/`exec`, o las que siguen al directorio en `captureIn`/`runIn`/`execIn` |
| `env` | el nombre de la variable | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | la ruta | el argumento de ruta de las operaciones de `Files` y de `download`, un recurso `file"…"` |

Un operando se considera conocido cuando es un literal de cadena; una concatenación o interpolación que *empieza* por un literal (`"https://api.github.com/search?q=" + q`; de un prefijo así solo se lee el servidor de una URL, y solo si el literal continúa más allá de él); un `val` local asignado una vez con uno de los anteriores; o `System::getenv("NAME")`, que se muestra como `$NAME` (la URL de un webhook guardada en una variable de entorno se imprime como `net $SLACK_WEBHOOK_URL`). Los datos de usuario de una URL (`user:password@`) nunca se imprimen. Cada operando ocupa su propia línea, con el nombre del efecto repetido, en el orden en que se encuentran las llamadas: primero el cuerpo del propio tool y después los métodos que llama.

Una línea `exec` muestra el comando completo: los argumentos literales tal cual y `…` en lugar de cada argumento que no es un literal exacto (un parámetro, una variable de bucle, `"updated:>=" + since`); varios seguidos se reducen a uno. Así, `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` aparece en el plan como `exec    gh … list --repo onion-lang/onion`, y de ahí sale la línea de `digest.on` de arriba. Un comando de más de 72 caracteres se corta y termina en `…`; un argumento con espacios o comillas se muestra entre comillas simples. El mismo comando llamado desde dos lugares aparece una sola vez.

La lista es una **cota inferior**. Lo demás (un parámetro, un `var`, un valor calculado en ejecución, un literal pasado al parámetro de una función auxiliar, porque los argumentos no se siguen hasta la función llamada) no se adivina. Cuando una llamada con cierto efecto tiene un operando que el análisis no pudo leer, tras los operandos conocidos aparece una línea `(operand not statically known)` para el mismo efecto, de modo que una lista parcial nunca parece completa. Con una capacidad ligada a un parámetro (`write(out)`), la línea `derived from` no cambia; los operandos literales del mismo efecto en otras partes del cuerpo se enumeran debajo.

Los mismos datos aparecen en `--contract` como una clave adicional por tool, presente solo cuando se conoce algo; todas las claves existentes conservan su valor y su posición:

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` es `true` cuando al menos una llamada con ese efecto tenía un operando que el análisis no pudo determinar. Una entrada `exec` lleva además `commands`, la lista completa de argumentos de cada llamada, con `null` para los que no son literales; `known` sigue siendo la lista de nombres de comando:

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Las bibliotecas pueden clasificar sus propias llamadas

Una llamada a un jar de biblioteca es `unknown` mientras nada diga otra cosa, y la propia biblioteca puede decirlo. Un jar del classpath de compilación (`-classpath`, una directiva `//> using dep`, las `[dependencies]` de un proyecto) puede incluir una tabla de efectos en `META-INF/onion/effect-table.txt`, con el formato de la tabla incorporada y, si se quiere, un operando fijo por efecto:

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Con ese jar en el classpath, un tool que llama a `Llm::ask(...)` declara `requires { net, env, console }`, sin `unknown`, y su plan nombra el servidor y la variable aunque ninguno de los dos aparece en el script:

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Los operandos fijos se suman también a `staticOperands` en `--contract`, junto a los leídos de literales. Una biblioteca solo puede clasificar clases cuyo archivo de clase esté en su propio jar (las demás líneas se ignoran, con la advertencia W0018); para las clases de `onion.*` y `java.*` siempre gana la entrada incorporada; si dos jar clasifican la misma clase, se usa el que va antes en el classpath; y una tabla que no se puede analizar se ignora entera, con la advertencia W0017, que indica el jar y la línea. La [referencia de efectos](../reference/effects.md) contiene la gramática completa de las líneas y las reglas.
