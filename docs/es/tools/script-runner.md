<!-- en: cb639ffce9 -->
# Ejecutor de scripts (onion)

El comando `onion` compila y ejecuta archivos fuente de Onion directamente en memoria, sin crear archivos `.class`.

<!-- en: 8129b272ec -->
## Uso

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Opciones

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Define el classpath de compilación y ejecución.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Indica la codificación de caracteres de los archivos fuente. Por defecto es UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Limita el número de errores de compilación que se muestran.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Indica la clase que extiende la clase sintetizada de un script de nivel superior. Solo tiene sentido cuando el archivo no declara ninguna clase.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Muestra el tiempo de cada fase de la compilación (análisis, reescritura, comprobación de tipos, generación de código) antes de ejecutar el script.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Escribe en stderr el AST analizado antes de ejecutar el script.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Escribe en stderr un resumen del AST con tipos (clases, campos, métodos) antes de ejecutar el script.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Emite un perfil de la compilación antes de ejecutar el script.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Elige si el perfil sale como texto o JSON.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Escribe el perfil de compilación en `stderr`, en `stdout` o en un archivo.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Controla las advertencias. `error` las trata como errores de compilación.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Silencia categorías concretas de advertencias, por código o por nombre.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Controla cómo se generan muestras para un predicado con parámetros (un `static def` que declara `ensures result`). Una muestra que falla informa de los ajustes que la produjeron, así que la ejecución se puede repetir con exactitud; aumentar el número de muestras amplía la búsqueda.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Acepta las cláusulas de contrato (`requires` y `ensures` en un método, `invariant` y `history` en una clase) y las comprueba estáticamente. Es una característica preliminar (RFC #2557). El valor por defecto es `check`. Con `--contracts off`, una cláusula es un error que nombra esta opción, así que un contrato nunca se ignora en silencio.

`check` comprueba los tipos de las cláusulas y ejecuta las comprobaciones estáticas. **Nada se exige cuando se ejecuta el programa.** `runtime` hace lo mismo y además conserva una guarda para cada cláusula `requires`: cuando una es falsa, el método lanza `onion.ContractViolation` (un `AssertionError`) antes de ejecutar su cuerpo, con la cláusula y el método en el mensaje. Todavía no hay guardas para `ensures`, `invariant` y `history`. `verify` (demostraciones) es un nombre reservado: la línea de comandos lo rechaza hasta que compruebe algo.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Escribe en stderr el conjunto de efectos inferido de cada método compilado (`read write net exec env clock rand console unknown`; vacío significa puro).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Imprime la traza original de la JVM para un error de ejecución no capturado, en lugar del informe de diagnóstico.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Ejecuta el script y lo vuelve a ejecutar automáticamente cada vez que cambia su archivo. Los errores de compilación y las excepciones se imprimen sin detener la vigilancia; pulsa Ctrl-C para terminar.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Dependencias (`//> using dep`)

Un script declara en su propia cabecera las bibliotecas de Maven que necesita, con la sintaxis de scala-cli, en lugar de tomarlas de `-classpath`:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Una biblioteca que no está en Maven Central necesita también su repositorio:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` admite una o más coordenadas `"group:artifact:version"`, y `using repository`, una o más URL absolutas `http`, `https` o `file`. Los valores pueden ir con o sin comillas, y se permite un `// comment` al final. También se aceptan los plurales `deps` y `repositories`.
- Los repositorios se consultan **antes** que Maven Central, en el orden escrito, igual que los `[[repositories]]` de un proyecto. La resolución usa el mismo Apache Ivy que un proyecto.
- Los jars resueltos, incluidos los transitivos, están en el classpath al compilar y al ejecutar, también con `--effects`, `--plan`/`--help` de un tool, `--watch` y `ONION_DAEMON=1` (el proceso residente compila con los mismos jars).
- Las directivas solo se leen del **bloque de comentarios inicial**: una línea `#!` opcional y, después, líneas en blanco y comentarios, antes de cualquier código. Allí, una línea `//>` debe ser una directiva bien formada, y una línea `//> using` después del código es un error, no un comentario ignorado. Una directiva mal formada indica el script, la línea y la columna, y detiene la ejecución antes de compilar.
- Las versiones deben ser exactas: se rechaza un rango (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` o `1.+`, y también el mismo módulo en dos versiones. Es la regla que aplica `[dependencies]` en `onion.toml`, con el mismo código, así que un script acepta las coordenadas que acepta un proyecto. No se admite la forma `group::artifact` de Scala; escribe el nombre completo del artefacto.
- El progreso de las descargas se imprime en stderr.
- `onionc` lee las mismas directivas de los archivos que compila, con el mismo analizador y la misma caché (consulta [el compilador](compiler.md)), y `onionc --print-classpath` imprime el classpath resultante.
- El servidor de lenguaje también las lee: un script independiente se valida contra los jars a los que resuelven sus directivas (consulta [el servidor de lenguaje](language-server.md)).

**Un script no tiene archivo de bloqueo.** Las directivas fijan cada dependencia directa, pero las versiones transitivas son las que elija la resolución en ese momento, así que dos máquinas pueden ejecutar el mismo script con jars transitivos distintos. Si eso importa, conviértelo en un [proyecto](project-cli.md): `[dependencies]` en `onion.toml` y un `onion.lock` subido al repositorio.

Para no repetir la resolución de dependencias, Onion guarda el classpath de cada conjunto de directivas (un hash de las dependencias ordenadas y de los repositorios en su orden) en `script-deps/`, dentro del directorio de caché de Onion, y lo reutiliza mientras existan todos los jars que enumera. El directorio de caché es `$ONION_CACHE_DIR` (o `-Donion.cache.dir`) si está definido; si no, `%LOCALAPPDATA%\onion\cache` en Windows, `~/Library/Caches/onion` en macOS y `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) en los demás. Borrarlo es siempre seguro; la siguiente ejecución vuelve a resolver.

<!-- en: 634634929b -->
## Argumentos del programa

Los argumentos que siguen al archivo fuente se pasan a tu programa:

```bash
onion MyScript.on arg1 arg2 arg3
```

Accede a ellos en tu código:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Punto de entrada

El ejecutor de scripts determina el punto de entrada automáticamente:

<!-- en: 0fee08590f -->
### 1. Método main explícito

Si una clase tiene un método `main`, ese es el punto de entrada:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Primera clase con main

Si varias clases tienen métodos `main`, se usa el primero:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Declaraciones y expresiones de nivel superior

Si no hay un método `main` explícito, el punto de entrada es la primera declaración o expresión de nivel superior:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Ejemplos

<!-- en: 7625fa73c2 -->
### Script sencillo

**hello.on:**
```onion
println("Hello, World!")
```

Ejecutar:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Con argumentos

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Ejecutar:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Cálculos rápidos

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Ejecutar:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Procesamiento de archivos

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Ejecutar:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Compilación en memoria

El comando `onion`:

1. Compila los archivos fuente a bytecode
2. Carga las clases en memoria
3. Ejecuta el punto de entrada
4. No crea archivos `.class`

Es ideal para:
- Scripts rápidos
- Probar fragmentos de código
- Tareas de automatización
- Programas de un solo uso

<!-- en: 18d4e59b02 -->
### La segunda ejecución no compila

`onion` guarda las clases compiladas de un script en `scripts/`, dentro del [directorio de caché de Onion](#dependencies-using-dep). Un script sin cambios arranca desde ellas, más o menos en la mitad de tiempo.

- El script se vuelve a compilar cuando cambian su texto, sus opciones, Onion, el JDK, o un jar o archivo de clase que usa.
- Las advertencias se imprimen en cada ejecución, se compile o no.
- Un contrato, como un `static def` que declara `ensures result`, se comprueba al compilar el script, así que no en una ejecución que reutiliza las clases.
- `--verbose` y las opciones que imprimen algo sobre la compilación compilan siempre.
- `ONION_SCRIPT_CACHE=off` lo desactiva. Borrar el directorio es siempre seguro.

<!-- en: 607dcb0e59 -->
## Varios archivos fuente

`onion` ejecuta un solo archivo; lo que le sigue se pasa al programa. Compila antes los demás archivos y pon sus clases en el classpath:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Para más de unos pocos archivos, crea un [proyecto](project-cli.md): `onion run` los compila juntos.

<!-- en: 660ef21289 -->
## Manejo de errores

<!-- en: 1e391359c0 -->
### Errores de compilación

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Errores de ejecución

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) ejecuta el script y muestra las variables en el lugar del fallo.

<!-- en: 7ef9265f9f -->
## Depurar con puntos de interrupción

Un editor puede hacerlo por ti: consulta [Depuración](language-server.md#debugging). Esta sección usa `jdb`.

Cualquier depurador de la JVM puede detener un script, avanzar paso a paso y mostrar sus variables. Inicia el script de modo que espere a un depurador en el puerto 5005:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Después conéctate desde otra terminal. `jdb` viene con el JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- La clase es el nombre del archivo más `Main`: `script.on` pasa a ser `scriptMain`.
- El código de una lambda está en su propia clase, como `scriptMain$Closure1`.
- No definas `ONION_DAEMON` mientras depuras.

<!-- en: 8887b6ee99 -->
## Comparación con onionc

| Función | onion | onionc |
|---------|-------|--------|
| Crea archivos .class | No | Sí |
| Ejecución | Inmediata | Requiere el comando `java` |
| Uso | Scripts, pruebas | Producción, bibliotecas |
| Velocidad | Rápido con programas pequeños | La misma tras la primera ejecución |
| Distribución | Requiere el código fuente | Puede distribuir .class/.jar |

<!-- en: f36216fd38 -->
## Buenas prácticas para scripts

<!-- en: 10122aff01 -->
### Línea shebang (sistemas tipo Unix)

Haz que los scripts sean ejecutables:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Dar permiso de ejecución:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Mensajes de error

Ofrece mensajes de error útiles:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Códigos de salida

Devuelve códigos de salida adecuados:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Próximos pasos

- [Compilador (onionc)](compiler.md) - Compilar a archivos de clase
- [REPL](repl.md) - Programación interactiva
- [Ejemplos](../examples/basic.md) - Scripts de ejemplo
