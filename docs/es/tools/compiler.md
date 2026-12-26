<!-- en: 2c45f0b593 -->
# Compilador (onionc)

El comando `onionc` compila archivos fuente de Onion en archivos de clase de la JVM.

<!-- en: 27f0dd6101 -->
## Uso

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Opciones

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Define el classpath de compilación. Se usa cuando tu código hace referencia a bibliotecas de Java externas o a otras clases de Onion ya compiladas.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Indica la codificación de caracteres de los archivos fuente. Por defecto es UTF-8 en todas las plataformas y JDK (también en JDK 17, cuya codificación por defecto es MS932 en un Windows configurado en japonés).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Define el directorio de salida de los archivos de clase. Si no se indica, las clases se escriben en el directorio actual.

```bash
onionc -d build/classes MyProgram.on
```

Los archivos de clase se organizan por nombre de módulo:
- Tipo Unix: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Limita el número de errores de compilación que se muestran. Útil en proyectos grandes con muchos errores.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Indica la clase que extiende la clase sintetizada de un script de nivel superior. Solo tiene sentido cuando el archivo no declara ninguna clase.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Muestra el tiempo de cada fase de la compilación (análisis, reescritura, comprobación de tipos, generación de código) mientras se ejecuta.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Escribe en stderr el AST analizado. Útil para depurar la sintaxis y el análisis.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Escribe en stderr un resumen del AST con tipos (clases, campos, métodos).

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Emite un perfil de la compilación con el tiempo por fase, el número de archivos fuente, el tamaño del classpath y el número de clases generadas.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Elige el formato del perfil de compilación.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Escribe el perfil de compilación en `stderr`, en `stdout` o en un archivo.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Controla las advertencias. `error` las trata como errores de compilación.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Silencia categorías concretas de advertencias, por código o por nombre.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Cada código admite su forma `W####` o el nombre para `--Wno` que aparece abajo. Una descripción marcada como **(reservado)** corresponde a un código que el compilador acepta aquí pero nunca emite: todavía no hay ninguna pasada que lo detecte, así que silenciarlo no tiene efecto.

| Código | Nombre | Descripción |
|------|------|--------------|
| `W0001` | `unused-variable` | Variable sin usar |
| `W0002` | `unused-import` | Importación sin usar (reservado) |
| `W0003` | `unreachable-code` | Código inalcanzable |
| `W0004` | `deprecated`, `deprecated-feature` | Característica obsoleta (reservado) |
| `W0005` | `shadowed-variable` | Variable ocultada por otra |
| `W0006` | `unused-parameter` | Parámetro sin usar |
| `W0007` | `empty-block` | Bloque vacío (reservado) |
| `W0008` | `redundant-cast` | Conversión redundante (reservado) |
| `W0009` | `possible-null-deref`, `null-deref` | Posible desreferencia de null (reservado) |
| `W0010` | `unnecessary-conversion` | Conversión de tipo innecesaria (reservado) |
| `W0011` | `unchecked-cast` | Conversión no comprobada: la comprobación en ejecución no puede verificar sus argumentos de tipo |
| `W0012` | `null-to-non-nullable` | null asignado a un tipo no anulable |
| `W0013` | `suspicious-interpolation` | Sintaxis de interpolación de cadenas sospechosa |
| `W0014` | `discarded-toplevel` | Sentencias de nivel superior ignoradas porque hay un main definido |
| `W0015` | `platform-unboxing` | Valor empaquetado de la plataforma desempaquetado implícitamente a un primitivo no nulo |
| `W0016` | `ineffective-tail-recursive` | Hay una anotación `@TailRecursive`, pero no se pudo optimizar el método o su grupo de recursión mutua |
| `W0017` | `malformed-effect-table` | La tabla de efectos del jar de una biblioteca está mal formada y se ignoró |
| `W0018` | `foreign-effect-entry` | La tabla de efectos del jar de una biblioteca nombra clases ajenas al jar; esas entradas se ignoraron |
| `W0019` | `discarded-builder-result` | Se descarta el resultado de un método constructor inmutable, o una copia modificada como `xs.sort()` o `s.trim()`, así que la llamada no tiene efecto |
| `W0020` | `extension-method-shadowed` | El nombre y el número de parámetros de un método de extensión coinciden con un miembro existente, así que la extensión nunca se llama |
| `W0021` | `history-not-proved` | Un método puede romper una history; el solucionador encontró un contraejemplo |
| `W0022` | `shape-not-sampled` | No se comprobó el contrato de un Shape: no se pueden generar muestras de su tipo de valor |
| `W0023` | `predicate-not-run` | La compilación no ejecutó un predicado de contrato o la comprobación de ida y vuelta de un Shape: accede al mundo exterior o no terminó a tiempo |
| `W0024` | `history-not-checked` | Un método escribe en un campo que nombra una history, y ninguna comprobación determinó si la history se sigue cumpliendo |
| `W0025` | `override-breaks-contract` | Una sobrescritura puede romper el contrato que hereda; el solucionador encontró un contraejemplo |
| `W0026` | `contract-not-enforced` | `--contracts runtime` no exige en ejecución una cláusula de contrato |
| `W0028` | `ensures-not-proved` | Un método puede romper su `ensures`; el solucionador encontró un contraejemplo |
| `W0030` | `unmarked-nullable-overload` | Un método sin `override` difiere de uno heredado solo en `?` o en el empaquetado, así que es una sobrecarga y no una sobrescritura |
| `W0031` | `unknown-import-package` | Una importación con comodín nombra un paquete que no contiene ninguna clase |
| `W0032` | `top-level-val-other-entry` | Ya no se emite: una clase que lee un `val` de nivel superior lo encuentra inicializado |
| `W0033` | `function-type-spelling` | Un tipo función está escrito como `Function1[A, B]`; escribe `A -> B` (`onion migrate` lo reescribe) |
| `W0034` | `split-by-pattern` | `split(".")` lee `.` como una expresión regular; escribe `split(re"\.")` |
| `W0027` | `contract-trusted` | Se confía en un contrato sin verificarlo (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Controla cómo se generan muestras para un predicado con parámetros (un `static def` que declara `ensures result`). Una muestra que falla informa de los ajustes que la produjeron, así que la ejecución se puede repetir con exactitud; aumentar el número de muestras amplía la búsqueda.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Acepta las cláusulas de contrato (`requires` y `ensures` en un método, `invariant` y `history` en una clase) y las comprueba estáticamente. Es una característica preliminar (RFC #2557). El valor por defecto es `check`. Con `--contracts off`, una cláusula es un error que nombra esta opción, así que un contrato nunca se ignora en silencio.

`check` comprueba los tipos de las cláusulas y ejecuta las comprobaciones estáticas. **Nada se exige cuando se ejecuta el programa.** `runtime` hace lo mismo y además conserva una guarda para cada cláusula `requires`: cuando una es falsa, el método lanza `onion.ContractViolation` (un `AssertionError`) antes de ejecutar su cuerpo, con la cláusula y el método en el mensaje. Todavía no hay guardas para `ensures`, `invariant` y `history`. `verify` (demostraciones) es un nombre reservado: la línea de comandos lo rechaza hasta que compruebe algo.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Escribe en stderr el conjunto de efectos inferido de cada método compilado (`read write net exec env clock rand console unknown`; vacío significa puro).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Omite los nombres de las variables locales en los archivos de clase, para que ocupen menos. Un depurador puede seguir avanzando paso a paso por el código, pero no muestra variables.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Imprime el classpath con el que ejecutar las clases compiladas y termina sin compilar nada. La línea va a stdout, separada con el separador de rutas de la plataforma (`:`, o `;` en Windows), y contiene, en este orden y una sola vez cada entrada:

1. el directorio de salida: el valor de `-d`, o `.` si no hay ninguno, ya que ahí escribe `onionc` las clases;
2. las entradas de `-classpath`, si se indicó;
3. los jars a los que resuelven las directivas `//> using dep` de los archivos dados, incluidos los transitivos (consulta Dependencias más abajo).

Las directivas se resuelven igual que al compilar y con la misma caché, así que consultarlo no añade coste después. El progreso de las descargas y los errores van a stderr; una directiva mal formada o un archivo ilegible terminan con un código distinto de cero y sin imprimir el classpath.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Dependencias (`//> using dep`)

`onionc` lee las directivas `//> using dep` y `//> using repository` de los archivos que compila, exactamente como el [ejecutor de scripts](script-runner.md): el mismo analizador, la misma regla de versiones exactas, la misma resolución y la misma caché del classpath. Los jars resueltos, incluidos los transitivos, se añaden al classpath de compilación después de las entradas de `-classpath`.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Cuando se compilan varios archivos juntos, sus directivas se **unen**: una biblioteca que declare cualquiera de ellos está en el classpath de todos, y los repositorios se consultan en el orden en que los nombran los archivos y sus líneas. El mismo módulo en dos versiones es un error, estén las dos declaraciones en un archivo o en dos, y el error nombra ambos archivos. Un error en una directiva detiene `onionc` antes de compilar nada.

`onionc` solo compila: para ejecutar las clases, los mismos jars deben estar en el classpath de `java`. [`--print-classpath`](#--print-classpath) imprime ese classpath; un [proyecto](project-cli.md) (`onion run`) o el ejecutor de scripts lo ponen por ti.

<!-- en: 0d19ab4631 -->
## Ejemplos

<!-- en: 05cbdf832f -->
### Compilación básica

Compilar un solo archivo:

```bash
onionc Hello.on
```

El archivo de clase se escribe en el directorio actual. Un archivo que declara `class Hello` produce `Hello.class`. Un archivo con sentencias propias produce `HelloMain.class`.

<!-- en: e97095ba33 -->
### Varios archivos

Compilar varios archivos fuente:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Con directorio de salida

Organizar la salida:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Los archivos de clase aparecen en `out/classes/`.

<!-- en: d481e44220 -->
### Con classpath

Hacer referencia a bibliotecas externas:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Ejemplo completo

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Ejecutar programas compilados

Después de compilar, ejecuta con Java. El programa necesita `onion.jar`, que está en el directorio donde se instaló Onion. En Windows, escribe `;` en lugar de `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Para entregar un solo JAR que se ejecute con `java -jar`, crea un [proyecto](project-cli.md) y usa `onion package`. Incluye en el JAR las bibliotecas y el entorno de ejecución de Onion.

<!-- en: b44dc46271 -->
## Organización en módulos

Onion usa nombres de módulo (paquetes) parecidos a los de Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Compilar:
```bash
onionc -d build MyClass.on
```

Salida:
```
build/com/example/myapp/MyClass.class
```

Ejecutar:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Errores de compilación

Cada error indica el archivo, la línea y la columna, su código y la línea del programa. A menudo hay una pista:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` explica un código con un ejemplo. Consulta también los [códigos de error](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Compilación incremental

`onionc` compila todos los archivos indicados cada vez. En proyectos grandes, considera:

1. Convertirlo en un [proyecto](project-cli.md): `onion build` encuentra por sí mismo los archivos fuente y las bibliotecas
2. Compilar las partes por separado, como [se describe más abajo](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Integración con herramientas de compilación

<!-- en: 3d5bf82102 -->
### Ejemplo de Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Ejemplo de script del shell

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Salida del compilador

<!-- en: 90080937b7 -->
### Compilación correcta

Que no haya salida suele significar que todo fue bien:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Errores de compilación

Los errores y las advertencias se escriben en la salida de error estándar, y el código de salida no es 0. Si hay un error, no se escribe ningún archivo de clase.

<!-- en: c7a3b6f9d1 -->
## Compilación separada y enlace

Las unidades de Onion se pueden compilar por separado y enlazar al cargarlas mediante el classpath: no hace falta pasar todos los archivos en una sola llamada a `onionc`. Compila una biblioteca y después sus clientes contra los archivos `.class` generados.

Compila primero la biblioteca:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Después compila un cliente, poniendo la salida de la biblioteca en el classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Enlazar es trabajo de la JVM: ejecuta con todos los directorios de salida (y `onion.jar` como entorno de ejecución) en el classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Clases, interfaces, registros, enums, herencia, miembros estáticos **y tipos genéricos** cruzan los límites entre unidades. Un tipo genérico conserva sus parámetros de tipo, porque `onionc` escribe firmas genéricas de la JVM en el archivo `.class`:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Compila las unidades en orden de dependencia (una unidad debe compilarse después de las que menciona). No hay caché de compilación incremental: vuelve a compilar las unidades dependientes cuando cambie la API pública de una.

<!-- en: 5ad690b57d -->
## Próximos pasos

- [Ejecutor de scripts](script-runner.md) - Ejecutar scripts de Onion directamente
- [REPL](repl.md) - Programación interactiva
- [Compilar desde el código fuente](../contributing/building.md) - Construir el compilador
