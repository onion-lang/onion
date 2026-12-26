<!-- en: 58942a6267 -->
# Efectos

Un efecto es algo que una llamada puede hacer en el mundo exterior al programa, como leer un archivo o usar la red. El compilador calcula los efectos de cada método, y `--effects` los imprime:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` compila e imprime. `onion --effects` imprime y después ejecuta el script.

Esta página enumera los efectos, explica de dónde salen y qué promete y qué no promete el análisis. Un `tool` los usa para declarar lo que puede hacer: consulta la [guía de tools](../guide/tools.md).

<!-- en: a3866f3c85 -->
## El vocabulario

Un método tiene un conjunto de efectos. El conjunto vacío se imprime como `pure`.

| Efecto | Lo que puede hacer la llamada |
|---|---|
| `read` | Leer el sistema de archivos |
| `write` | Escribir en el sistema de archivos. `Files::copy` tiene `read` y `write` |
| `net` | Usar la red, en cualquier dirección |
| `exec` | Iniciar, reemplazar o terminar un proceso: `Proc::run`, y también `System::exit` |
| `env` | Leer el entorno del proceso: variables de entorno, propiedades del sistema, el directorio de trabajo, estadísticas de la JVM |
| `clock` | Leer el reloj o esperar un tiempo: `DateTime::now`, `Timing::sleep` |
| `rand` | Obtener un valor de una fuente aleatoria |
| `console` | Usar la entrada estándar, la salida estándar o la salida de errores |
| `unknown` | Cualquier cosa: el compilador no tiene datos sobre esta llamada |

Un método de Java que nadie ha clasificado es `unknown`, no `pure`. Un `tool` que haga una llamada así debe permitir `unknown` de forma explícita.

Hay un efecto más, `mutate`, que es interno. Significa que la llamada escribe en memoria que sigue existiendo cuando termina: un campo, un elemento de un array, una colección, un `StringBuilder`. Se refiere al estado del propio programa, así que un `tool` nunca lo declara (`requires { mutate }` es E0079). Una expresión de un [contrato](specification.md) no puede tenerlo.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Un constructor que rellena su propio `this` no modifica nada, porque nadie más tiene todavía el objeto. Por eso `new Counter(1)` es `pure`.

<!-- en: 69fa931ead -->
## De dónde salen los datos

El compilador incluye una tabla, `onion/effect-table.txt`. Cada línea clasifica un método, o una clase entera con `*`. La línea de un método tiene prioridad sobre la de su clase:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

La tabla abarca:

- **Toda la biblioteca estándar.** Las clases con efectos son `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` y `ToolCli`. Entre los métodos de extensión incorporados, `getOrPut` de `Map` (`onion.prelude.Extension$Map_K_V`) es `mutate`.
- **Los valores y colecciones habituales del JDK**, y `java.time`, cuyos métodos `now` son `clock`.
- **El acceso a archivos del JDK**: los flujos de archivos y `File` de `java.io`, y `java.nio.file.Files`. Los envoltorios como `BufferedReader` siguen siendo `unknown`, porque pueden envolver un socket o `System.in`.
- **Llamadas del JDK con efectos conocidos**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep` y `PrintStream`, el tipo de `System::out`.

Para las clases que guardan un estado modificable, como `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` y `StringJoiner`, el valor por defecto es `mutate`. Solo figuran como `pure` los métodos que se sabe que no modifican el objeto, y también los constructores. Así, un método añadido en un JDK posterior nunca es `pure` por error.

La tabla distingue tipos, no objetos. Un `PrintStream` cuenta como `console` aunque escriba en un archivo. Cuando eso importe, usa `Files` e `IO`.

<!-- en: da175cbc5d -->
## Las bibliotecas pueden clasificar sus propias llamadas

El jar de una biblioteca puede llevar su propia tabla, con el mismo formato, en:

```text
META-INF/onion/effect-table.txt
```

El compilador la lee de cada jar del classpath de compilación: `-classpath`, las líneas `//> using dep` de un script y las `[dependencies]` de un proyecto. Un `tool` que llama a la biblioteca declara entonces los efectos reales, como `requires { net, env }`, en lugar de `unknown`.

Un efecto puede indicar un operando fijo, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- El operando es todo lo que hay entre el primer `:` y la siguiente `,`, sin los espacios de los extremos.
- No puede estar vacío, y `pure` y `unknown` no admiten ninguno.
- `--plan` lo muestra, y `--contract` lo incluye en `staticOperands`, para cada llamada a ese método. Se suma a los operandos leídos de la propia llamada (consulta [Operandos que el código fuente deja escritos](../guide/tools.md#operands-the-source-spells-out)).

El compilador aplica estas reglas a la tabla de una biblioteca:

- **Solo sus propias clases.** Una línea solo cuenta si el archivo de la clase está en el mismo jar. Las demás se ignoran, con una advertencia por jar, **W0018**.
- **La tabla incorporada tiene prioridad para `onion.*` y `java.*`.** Aun así, una biblioteca puede clasificar una clase de `onion.*` que la tabla incorporada no cubra, como `onion.llm.Llm`.
- **El primer jar del classpath es el dueño de la clase.** Cuando dos jars clasifican la misma clase, solo cuentan las líneas del primero.
- **Una tabla mal formada se ignora entera.** La advertencia **W0017** indica el jar y la línea. Las llamadas al jar vuelven a ser `unknown`, así que un `tool` que lo use falla con E0077.

El compilador solo lee estas tablas para un programa que declara un `tool`, o con `--effects`. No mira en los directorios del classpath. `--Wno W0017,W0018` silencia las dos advertencias.

<!-- en: 3b1b297eb1 -->
## Cómo se calcula el conjunto de un método

El compilador examina cada llamada del cuerpo y une sus efectos:

- Una llamada a una biblioteca toma sus efectos de la tabla.
- Una llamada a un método o constructor de tu programa toma los efectos calculados para él, a través de cualquier número de llamadas, incluida la recursión.
- Una llamada que ninguno de los dos explica es `unknown`.

Dos casos pueden sorprenderte:

- **Una lambda** cuenta para el método que la crea, no para el que la llama.
- **Un argumento por defecto** cuenta para cada llamador que lo omite. Con `def f(n: Long = System::currentTimeMillis())`, `f` es `pure` y quien llama a `f()` tiene `clock`.

El resultado dice lo que un método *puede* hacer, no lo que hará en una ejecución concreta. Una rama que nunca se ejecuta también cuenta. La pregunta es «¿qué permito al ejecutar esto?», así que un efecto de más no hace daño y uno de menos sí.

<!-- en: 5e3e6e11ef -->
## Lo que esto no promete

- **No es un entorno aislado.** Nada impide que un programa se ejecute. Los efectos sirven para que tú, o un `tool`, puedan decidir si debería hacerlo.
- **No se siguen la reflexión, los cargadores de clases ni el código nativo.** La llamada que llega a ellos es `unknown`.
- **La tabla describe la biblioteca estándar tal como se distribuye.** Si aportas una clase propia llamada `onion.Files`, la tabla sigue respondiendo por ella.
- **Los operandos no están completos.** `--plan` muestra también los operandos que puede leer en el código fuente: el servidor de una URL literal, un comando de `Proc`, el nombre pasado a `System::getenv`, una ruta literal. Un operando que no es un literal se imprime como `(operand not statically known)` y nunca se adivina.
