<!-- en: 4e04d60125 -->
# CLI de proyectos

El comando `onion` crea, construye, ejecuta, prueba y comparte proyectos. Un proyecto es un directorio con un `onion.toml`, los archivos fuente en `src/` y las pruebas en `tests/`. No hay nada más que configurar.

Un solo archivo no necesita proyecto: `onion file.on` [lo ejecuta](script-runner.md).

<!-- en: 3513672f8c -->
## Inicio rápido

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` crea:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Lo generado queda en `hello/target/`, que `onion clean` elimina. No se inicializa ningún repositorio Git y nunca se sobrescribe una ruta existente.

El manifiesto generado:

```toml
[package]
name = "hello"
version = "0.1.0"
```

El programa generado:

```onion
def main(): void {
  println("Hello, hello!")
}
```

La prueba generada:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Comandos

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` enumera todos los comandos con una línea para cada uno. `onion help <command>`, o `onion <command> --help`, muestra cómo se escribe y qué significan sus opciones:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Un comando mal escrito recibe una sugerencia y termina con `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Lo que sigue a `--` pertenece al programa: `onion run -- --help` muestra la ayuda del propio programa.

<!-- en: 1f5f4633be -->
### `onion init`

Convierte el directorio actual en un proyecto:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **El nombre** es el del directorio, con los demás caracteres convertidos en `-`. `onion init <name>` lo fija.
- **Nada de lo que existe cambia.** `src/main.on` solo se escribe cuando `src/` no tiene ningún archivo `.on`, y `tests/main_test.on` solo cuando `tests/` no tiene pruebas.
- **Los archivos `.on` fuera de `src/`** se enumeran, no se mueven. Mueve los que pertenezcan al proyecto.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Crea en su lugar una aplicación web: una API JSON con tipos, una página que la usa y una prueba. Consulta [Aplicaciones web](../guide/web-apps.md).

- `onion init --web` la crea en el directorio actual.
- Se niega, sin escribir nada, cuando existe `src/`, `tests/` o `web/`.

<!-- en: 9b0bc14b4d -->
### Cuando `onion run` falla

Una excepción que nadie capturó se muestra con su archivo, su línea y las llamadas que llevaron hasta ella. El código de salida es `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` añade la traza de pila de Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Ejecuta solo las pruebas cuyo nombre contiene alguno de los textos dados:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Lo que se busca** es el nombre que imprime `onion test`: `<file> / <suite> / <test>`. Se distinguen mayúsculas y minúsculas.
- **La ruta de un archivo** ejecuta el archivo entero: `onion test math_test`.
- **Los archivos sin suite** solo se ejecutan cuando su ruta coincide.
- **Que nada coincida es un error**, con código de salida `1`, así que un nombre mal escrito no parece un éxito.
- Todos los archivos de prueba se siguen compilando. Uno que no compila solo se menciona, salvo que su ruta coincida.
- Un archivo que declara una suite se inicia para encontrar sus pruebas, así que se ejecuta su propio código de nivel superior.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Escribe los resultados como JUnit XML, para que la CI pueda mostrar qué pruebas fallaron:

```bash
onion test --report-xml target/test-reports/junit.xml
```

El resumen y el código de salida no cambian. Un informe que no se puede escribir es un error por sí mismo.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Muestra qué líneas de `src/` ejecutaron las pruebas:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Archivo | Para |
|---|---|
| `target/coverage/index.html` | Personas: el porcentaje de cada archivo, y su código con las líneas que se ejecutaron y las que no |
| `target/coverage/cobertura.xml` | CI: el formato Cobertura, que leen GitLab, Jenkins, Azure DevOps y Codecov |

- **Solo cuentan las líneas con código.** Una línea en blanco, un comentario o una llave de cierre no cuentan.
- **Una línea cuenta como ejecutada cuando se ejecutó algo de su código.** `if a { b() } else { c() }` en una línea no dice qué rama se ejecutó.
- **Con nombres de pruebas,** el informe cubre solo esas pruebas. Cada ejecución reemplaza el informe.
- **No se mide:** las propias pruebas, las dependencias, los inicializadores de campos ni los programas que una prueba inicia como otro proceso.
- El código de salida sigue diciendo solo si las pruebas pasaron.

<!-- en: 44bb7890e0 -->
### `onion check`

Encuentra los errores y las advertencias sin ejecutar nada:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **En un proyecto** comprueba todos los archivos de `src/` y `tests/`. `onion build` no compila las pruebas.
- **Con rutas** comprueba esos scripts y directorios. Un archivo de un proyecto se comprueba con todo su proyecto; un script, por sí solo.
- **Tu código no se ejecuta,** y no se escribe nada en el proyecto. Tampoco se evalúan los predicados de contrato que evalúa una construcción: `onion build` todavía puede informar de `E0113`. La excepción son los demás proyectos de Onion de los que depende por ruta o por git: se construyen antes, como en una construcción.
- **El código de salida** es `1` cuando hay un error. `--deny-warnings` hace que también lo sea con una advertencia.
- **`--hook`** es para un agente de programación, después de una edición: [Agentes de IA y Onion](ai-agents.md#checking-from-another-agent).

| `--format` | Para |
|---|---|
| `text` | Personas. Es el valor por defecto |
| `json` | Programas: `diagnostics` contiene el archivo, la posición, la gravedad, el código y el mensaje de cada uno |
| `github` | GitHub Actions, que muestra cada mensaje en su línea del pull request |

<!-- en: bc6826affa -->
### `onion debug`

Ejecuta el proyecto (`onion debug run`), sus pruebas (`onion debug test <name>`) o un script, e informa de las variables en excepciones, líneas y funciones. Consulta [Depuración](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Dice qué significa un código de error o de advertencia, según la documentación de la versión instalada:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

No necesita red. Con la configuración regional japonesa, el texto está en japonés.

<!-- en: 600cb420d4 -->
### `onion mcp`

Inicia un servidor de Model Context Protocol, para que un agente de IA pueda comprobar y ejecutar código de Onion y consultar información. Consulta [Agentes de IA y Onion](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Busca bibliotecas de Onion en una lista pública e imprime el comando que añade cada una:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Cada palabra debe coincidir** con el nombre, la descripción o la dirección. No se distinguen mayúsculas y minúsculas. Sin ninguna palabra, se imprime la lista entera.
- **Solo aparecen bibliotecas de Onion.** Las de Java, búscalas en [central.sonatype.com](https://central.sonatype.com).
- **Para añadir tu biblioteca**, abre un pull request que agregue unas líneas a [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Debe estar en Maven Central, o en un repositorio git con una etiqueta de versión. Aparecer en la lista no significa que se haya revisado el código.

<!-- en: 43cd83827d -->
### `onion add`

Añade una dependencia a `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Sin versión** toma la más nueva que no sea preliminar, de los repositorios del proyecto y después de Maven Central. `group:artifact:version` indica una.
- **Primero comprueba.** Una biblioteca que no se puede resolver no cambia nada.
- **Una biblioteca que ya está** recibe la versión nueva en el mismo sitio.
- **`--test`** la añade [solo para las pruebas](#test-dependencies).
- **`--path <dir>`** añade [otro proyecto de Onion](#another-project-by-path) con su propio nombre.
- **`--git <url>`** añade [un proyecto de Onion de un repositorio git](#a-project-from-git) con su propio nombre. Toma la etiqueta de versión más nueva, como `v1.2.0`; `--tag` y `--rev` indican una.
- **El resto del archivo queda como está**, incluidos los comentarios.

El siguiente `build`, `run` o `test` pone al día `onion.lock`.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` enumera las dependencias que tienen una versión más nueva. `update` toma las que no deberían romper tu código:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Compatible** significa el mismo primer número: de 2.10 a 2.15. Antes de 1.0 significa los mismos dos primeros: de 0.4.1 a 0.4.9. Es una convención; una biblioteca puede no respetarla, así que ejecuta tus pruebas.
- **`--major`** toma la versión más nueva, sea cual sea su número.
- **Los nombres** limitan la actualización: `onion update gson`. Escribe `group:artifact` cuando dos bibliotecas compartan el nombre corto.
- **Todo o nada.** Si las versiones nuevas no se pueden resolver juntas, `onion.toml` queda como estaba.
- **Una dependencia git** pasa a una etiqueta de versión más nueva. Las que tienen `rev` o `path` no se tocan.
- **Las versiones preliminares se omiten**, salvo que ya uses una. Una variante se conserva: `-jre` nunca pasa a `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Quita dependencias de `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Cambian las tablas de una base de datos paso a paso. La [guía de bases de datos](../guide/database.md#change-the-schema) muestra cómo usarlos, y la [referencia](../reference/stdlib.md#schema-migrations), qué puede decir una migración.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **El nombre dice qué escribir.** `Create<Table>`, `Add<What>To<Table>` y `Remove<What>From<Table>` usan las columnas. Cualquier otro nombre da un `change` vacío.
- **Una columna** es `<name>:<type>`. `!` después del tipo prohíbe NULL. `:index` o `:uniq` al final añade un índice. Los tipos son `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` y `references`.
- **El nombre del archivo** es la hora en UTC y el nombre de la clase. La construcción falla cuando la clase tiene otro nombre.
- **La base de datos** es `--database <url>` o, si no, `DATABASE_URL`. Ambos admiten una dirección JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` o `sqlite:<file>`. Su controlador debe estar en `[dependencies]`.
- `db:migrate --to <version>` avanza o retrocede hasta una versión. `--to 0` lo deshace todo.
- `db:rollback` y `db:migrate:redo` admiten `--steps <n>`.
- **`db/schema.on`** se escribe después de cada uno de estos tres cuando cambian las tablas. `--no-dump` lo deja como está, para un servidor que no tiene el código fuente. `db:schema:dump` lo escribe en cualquier momento.
- `db:schema:load` crea las tablas de `db/schema.on` en una base de datos vacía. `db:seed` ejecuta `db/seeds.on`, que crea `onion generate seeds`. `db:setup` hace las dos cosas.
- `--verbose` añade a un error la traza de pila de Java.

<!-- en: 6ad80e04ef -->
### `onion package`

Escribe el proyecto como un solo jar que se ejecuta solo con Java, versión 17 o posterior. Allí no hace falta instalar Onion:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **El archivo** es `target/<name>-<version>.jar`. `-o <file.jar>` lo escribe en otro lugar, relativo al directorio actual.
- **El jar contiene** las clases del proyecto, sus dependencias resueltas y la biblioteca de ejecución de Onion. El compilador no se incluye.
- **Inicia lo mismo que `onion run`**, así que el proyecto necesita exactamente un [punto de entrada](#entrypoint-convention). Los argumentos van directos al programa: `java -jar app.jar --help`.
- **El código de salida** es `1` cuando `main` devuelve un número distinto de cero o lanza una excepción. Una excepción no capturada imprime la traza de pila de Java.
- **Las mismas entradas dan los mismos bytes.** Las entradas del jar tienen una hora y un orden fijos.

Los jars de las dependencias se unen en ese único jar:

| En más de un jar | Qué ocurre |
|---|---|
| `META-INF/services/*` | Se unen las listas de proveedores |
| Cualquier otro archivo | Gana el primero, en el orden del classpath |
| La firma, el manifiesto o el `module-info.class` de un jar | Se omite |

<!-- en: bfd8c085e9 -->
#### Un programa nativo

`onion package --native` escribe un archivo ejecutable que no necesita Java y arranca en milisegundos:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Necesita `native-image` de [GraalVM](https://www.graalvm.org/downloads/) para JDK 21 o posterior. Onion lo busca en `GRAALVM_HOME`, después en `JAVA_HOME` y después en el `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Se ejecuta en | Cualquier sistema con Java 17 | El sistema y el procesador en que se construyó |
| Arranque | Unos 0,1 segundos o más | Unos pocos milisegundos |
| Cálculos largos | Más rápido: la JVM optimiza mientras se ejecuta | A menudo más lento |
| Adecuado para | Servidores, trabajos con datos | Herramientas de línea de comandos, contenedores pequeños |

**Una biblioteca que busca clases por su nombre puede fallar en ejecución.** Muchas traen las listas que necesita `native-image`. Para una que no las traiga, consulta [su guía](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). La biblioteca de Onion, los registros y JSON no necesitan nada.

<!-- en: f17562d822 -->
### `onion publish`

Pone una biblioteca en Maven Central, donde cualquiera puede añadirla con `onion add group:name`. Para compartir una sin tener cuenta, basta [un repositorio git](#a-project-from-git).

**Una sola vez:**

1. Inicia sesión en [central.sonatype.com](https://central.sonatype.com) y verifica un espacio de nombres. Si entras con GitHub, obtienes `io.github.<user>`.
2. Crea un token de usuario en [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Define `CENTRAL_USERNAME` y `CENTRAL_PASSWORD` con sus dos mitades.
3. Crea una clave GPG con `gpg --gen-key` y envía su parte pública a un servidor de claves: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` pide la frase de contraseña; define `PGP_PASSPHRASE` donde no pueda pedirla, como en CI.
4. Di qué es la biblioteca, en `onion.toml`. Todas las claves son obligatorias:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**En cada versión:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Una publicación es permanente.** No se puede cambiar ni borrar. Por eso `onion publish` se detiene antes del último paso, y tú pulsas Publish en la página. `--release` hace también ese paso.
- **`--dry-run`** no necesita cuenta ni clave. `target/publish` es entonces un repositorio Maven: escribe su URL `file:` en los [`[[repositories]]`](#repositories) de otro proyecto para probar la biblioteca.
- **Qué se publica:** las clases, un POM con las dependencias, el código fuente y las páginas que crea `onion doc`. Los usuarios pueden llamar por su nombre a las funciones de nivel superior de la biblioteca.
- **Cada archivo necesita un `module`.** Sin él, una clase podría chocar con la de otra biblioteca.
- **El programa del propio proyecto queda fuera:** el archivo que inicia `onion run`. La biblioteca no debe usarlo.
- **Las dependencias también deben estar publicadas.** Se rechazan las dependencias `path` y `git` y las versiones snapshot.

<!-- en: db99ae7e8c -->
### `onion fmt`

Ordena los espacios. En un proyecto da formato a todo lo que hay en `src/` y `tests/`:

```bash
onion fmt
```

Con rutas, da formato a esos archivos y directorios, también fuera de un proyecto:

```bash
onion fmt scripts/
```

`--check` no escribe nada, enumera los archivos que cambiarían y termina con `1` si hay alguno. Úsalo en CI:

```bash
onion fmt --check
```

| Cambia | Antes | Después |
|---|---|---|
| Un espacio antes de una coma o un punto | `f(a , b)` | `f(a, b)` |
| Un espacio después de un signo menos | `f(- 1)` | `f(-1)` |
| Falta el salto de línea al final del archivo |  | se añade |

Todo lo demás queda igual, byte por byte:

- **La sangría.** Una línea puede continuar la anterior sin ningún paréntesis, así que las llaves no bastan para saber cuál es la sangría correcta.
- **Los saltos de línea.** Un salto de línea puede terminar una sentencia, así que moverlo podría cambiar el programa.
- **Los espacios junto a paréntesis y corchetes.** A menudo alinean columnas.

Antes de escribir un archivo comprueba que el texto nuevo tiene los mismos tokens y comentarios que el anterior. Si no, el archivo queda como estaba y el comando informa de un fallo propio.

<!-- en: c649cc5f66 -->
### `onion migrate`

Reescribe código que aceptaba un Onion anterior para que compile hoy. Cambia los archivos directamente e imprime cada cambio:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Qué | Antes | Después |
|---|---|---|
| Coincidencia de patrones | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| El propio objeto | `self` | `this` |
| Un tipo función | `Function1[Int, Int]` | `Int -> Int` |
| El valor final de un bloque `do` | `ret a + b` | `yield a + b` |
| Un entero aleatorio | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| El `law` de un registro | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Un `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Nombra juntos los archivos de un mismo programa:** `onion migrate src/ tests/`. Migra uno a uno los scripts sin relación entre sí. En un directorio se buscan los archivos `.on`.
- **`--check`** no escribe nada, imprime lo que cambiaría y termina con `1` si algo cambiaría.
- **Solo cambia el código.** Las cadenas, los comentarios y los espacios quedan como están. También se cambia el código dentro de `#{...}` en una cadena.
- **Decide el compilador.** Cuando una palabra antigua como `ret` o `self` puede ser un nombre tuyo, el archivo solo cambia si no compila tal como está y sí compila después.
- **No adivina.** Lo que no puede decidir se imprime con su línea y el error del compilador, y el archivo queda como estaba. El código de salida es entonces `1`. Corrige ese error, o cambia la línea a mano.
- **`-classpath <path>`** indica las clases que vienen de otro lugar, como el jar de una biblioteca.

[Migrar a 1.0](../migration/pre-1.0.md) explica todos los cambios, incluidos los que no tienen reescritura automática.

<!-- en: 535f6fe38b -->
### `onion doc`

Escribe la documentación de la API en HTML. En un proyecto documenta `src/` en `target/doc`:

```bash
onion doc
```

`-d <dir>` la escribe en otro lugar. Con archivos fuente funciona también fuera de un proyecto:

```bash
onion doc -d api src/main.on src/util.on
```

Las páginas muestran los comentarios `/** … */` de clases, interfaces, registros, enums y métodos.

<!-- en: 41bb212611 -->
### Dónde funcionan los comandos, y códigos de salida

Los comandos de proyecto buscan `onion.toml` en el directorio actual y después en cada uno de los superiores. Por eso funcionan también desde `src/` o cualquier otro directorio del proyecto.

| Código de salida | Significado |
|---|---|
| `0` | Funcionó |
| `1` | Falló el proyecto, el manifiesto, la construcción, una prueba o el programa |
| `2` | La línea de comandos es incorrecta |

<!-- en: 7cea14741c -->
## Manifiesto

`onion.toml` necesita `[package]` con dos claves:

- `name`: una letra y después letras, dígitos, `_` y `-`.
- `version`: una versión [SemVer 2.0](https://semver.org/spec/v2.0.0.html), como `0.1.0`.

Una clave o tabla que Onion no conoce es un error, así que una mal escrita no pasa inadvertida.

<!-- en: 08007a2308 -->
### `[dependencies]`

Bibliotecas de Maven, una por línea, como `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Pon el nombre entre comillas,** porque contiene dos puntos.
- **Las versiones son exactas.** Un rango (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` y `latest.*` son errores. Se acepta una versión `-SNAPSHOT`.
- **Las bibliotecas que necesita una biblioteca** vienen con ella, al compilar y al ejecutar.
- **Una biblioteca que no se encuentra** hace fallar la construcción, con un mensaje que la nombra.

Un script suelto escribe en su lugar `//> using dep "group:artifact:version"` al principio: consulta [Ejecutor de scripts](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Bibliotecas que solo usan las pruebas, escritas como en `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` escribe la entrada por ti.

- **`onion test` y `onion check`** las usan para los archivos de `tests/`, y también el editor.
- **`build`, `run`, `package` y `publish`** las ignoran. No se descargan, no están en el jar empaquetado y no se exigen a quienes usan tu biblioteca.
- **Ganan las versiones del programa.** Cuando ambos necesitan una biblioteca, las pruebas se ejecutan con la versión con la que se ejecuta el programa. La primera ejecución avisa cuando no es la que escribiste.
- **`onion.lock` las fija** en una parte propia, `[test]`. Un cambio en `[dependencies]` elimina esa parte, así que ejecuta `onion test` antes de confirmar el archivo.
- Una biblioteca en las dos tablas es un error. También lo es un proyecto por ruta o por git: escríbelo en `[dependencies]`.

<!-- en: bc5451d4ac -->
### Otro proyecto por su ruta

`[dependencies]` también puede nombrar otro proyecto de Onion por su directorio:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

La clave es el `name` del `onion.toml` de ese proyecto. La ruta es relativa al `onion.toml` de este proyecto.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Qué puedes usar:** sus clases y, por su nombre, sus funciones de nivel superior. Quedan fuera las funciones de su propio programa (el archivo que iniciaría `onion run`).
- **Cuándo se construye:** `build`, `run`, `test` y `package` lo construyen antes, como haría `onion build` en su directorio. Un cambio allí también reconstruye este proyecto.
- **Sus propias dependencias vienen con él**, tanto rutas como coordenadas de Maven. El `onion.lock` de este proyecto registra las de Maven. Cuando dos proyectos piden versiones distintas de una biblioteca, se usa la más nueva.
- **Los nombres de clase deben ser distintos.** Una clase presente en los dos proyectos es un error que la nombra. El código de nivel superior de un archivo cuenta como una clase: `util.on` en ambos proyectos choca como `utilMain`. Cambia el nombre de uno, o empiézalo con `module <name>`. Dos programas `src/main.on` no son un problema, mientras nadie más use el de la biblioteca.
- Los proyectos que dependen unos de otros en círculo son un error.

<!-- en: 78750e408d -->
### Un proyecto desde git

Un proyecto de Onion en un repositorio git también es una dependencia. Nadie tiene que publicarlo en ningún sitio:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Se usa como [un proyecto indicado por su ruta](#another-project-by-path). Para compartir una biblioteca así, súbela con su `onion.toml` en la raíz del repositorio y etiqueta el commit.

- **`tag` o `rev`:** indica uno. `rev` es un commit completo, 40 dígitos hexadecimales. No se acepta una rama, porque se mueve.
- **La URL** es `https://`, `ssh://`, `git@host:path` o `file://`. Los repositorios privados funcionan con tus propias claves ssh y tu asistente de credenciales de git. Se rechaza una contraseña en la URL.
- **`onion.lock` registra el commit** de cada etiqueta. Si después se mueve la etiqueta, nada cambia hasta que borres `onion.lock`.
- **El comando `git` debe estar instalado.** Solo se usa para un commit que esta máquina aún no tiene. Los archivos se guardan en el directorio de caché de Onion, así que no se vuelven a descargar después de `onion clean`.
- **Dos bibliotecas que piden versiones distintas** de una tercera son un error. Añade a tus propias `[dependencies]` la que quieras usar; tu entrada gana. También puede ser un `path`, para probar un cambio tuyo.
- Una biblioteca solo puede nombrar otros proyectos por su ruta dentro de su propio repositorio. No se descargan los submódulos de git ni se siguen los enlaces simbólicos.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Más repositorios de Maven. Se consultan en el orden escrito, **antes** que Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

La URL es absoluta y empieza por `http`, `https` o `file`. Escribe un `[[repositories]]` para cada uno.

<!-- en: 8794df4ab6 -->
### Dónde se guardan las bibliotecas

Las bibliotecas descargadas se guardan en `ivy/`, dentro del directorio de caché de Onion, y las usan todos los proyectos. `ONION_CACHE_DIR` cambia ese directorio. Una biblioteca de un repositorio `file` se usa donde está.

<!-- en: 59a8163c6b -->
### `onion.lock`

Una construcción escribe `onion.lock` junto a `onion.toml`. **Súbelo al repositorio**, y todos construirán con las mismas bibliotecas.

- **Registra** la versión y el SHA-256 de cada biblioteca, incluidas las que necesitan tus bibliotecas.
- **Se reescribe** cuando cambias una versión en `[dependencies]` o un repositorio. Cambiar el orden de las líneas no cuenta.
- **Para una [dependencia git](#a-project-from-git)** contiene el commit que designaba la etiqueta.
- **`onion clean` no lo toca.**
- **La red no hace falta** una vez que una construcción ha encontrado las bibliotecas, hasta que cambie `onion.lock`, falte el archivo de una biblioteca o ejecutes `onion clean`.

La construcción se detiene cuando el contenido de un archivo no es el que dice `onion.lock`:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

También se detiene cuando las versiones son distintas:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Organización de los archivos fuente

| Archivos | Son |
|---|---|
| `src/**/*.on` | El programa. Hace falta al menos uno |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | También parte del programa: [la base de datos](../guide/database.md) |
| `tests/**/*_test.on` | Las pruebas. Puede no haber ninguna |

No se siguen los enlaces simbólicos.

<!-- en: d647ebb9d6 -->
## Caché de construcción

`onion build` compila el proyecto una vez y guarda el resultado en `target/`. `run` y `test` también lo usan:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Todo se vuelve a compilar** cuando cambia un archivo fuente, `onion.toml`, una biblioteca, la versión de Java o el propio Onion. Nunca necesitas `onion clean` para eso.
- **Una construcción que falla** conserva las clases de la última que funcionó.

<!-- en: 11ca4b4626 -->
## Convención del punto de entrada

`onion run` inicia el único archivo de `src/` que es un programa:

1. `src/main.on`, cuando tiene una sentencia en el nivel superior, como `println("hi")` o `val n = 1`.
2. Un archivo que declara una función de nivel superior `main`.
3. Un archivo que declara un `tool` de nivel superior y no tiene ni `main` ni sentencias en el nivel superior.

Si no hay ninguno, o hay más de uno, se detiene y dice qué encontró.

Los argumentos que siguen a `--` van al programa. Una [herramienta](../guide/tools.md) responde entonces igual que en un script:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

La línea de uso muestra el nombre del proyecto.

<!-- en: 58c0e45301 -->
## Pruebas

<!-- en: 4448331518 -->
### Pruebas con nombre en Onion

Guarda esto como `tests/math_test.on` y ejecuta `onion test`. La biblioteca estándar incluye `onion.test.FunSuite`. No hace falta ningún framework de pruebas externo.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

El constructor registra los casos. `run()` los ejecuta en el orden de declaración. Una aserción fallida no impide que se ejecute el caso siguiente. Cada caso tiene su propio resultado en la terminal y en `--report-xml`. El archivo comparte una sola captura de la salida, que se muestra una vez si hay un fallo o con `--verbose`.

- `assert(condition)` admite un mensaje opcional. `fail(message)` falla de inmediato.
- `assertEquals(actual, expected)` y `assertNotEquals(actual, expected)` comparan valores, incluidos los arrays.
- `intercept(ExceptionType::class) { ... }` devuelve la excepción que coincide. Otra excepción, o ninguna, hace fallar la prueba.
- Sobrescribe `beforeAll()`, `beforeEach()`, `afterEach()` o `afterAll()` para preparar y limpiar. La limpieza se ejecuta incluso si hay un fallo.
- `evaluate()` devuelve los resultados individuales sin imprimir. Usa `run()` en la línea de comandos.
- Ejecuta un archivo suelto con `onion tests/math_test.on`. Lanza el primer fallo después de ejecutar todos los casos.
- Un fallo muestra su mensaje y la línea de tu código. Pasa `--stacktrace` a `onion` para ver la traza completa de la JVM.

<!-- en: 893f229005 -->
### Pruebas basadas en archivos

Un archivo de prueba no necesita una suite. Pasa cuando se ejecuta hasta el final:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Una prueba llama por su nombre a las clases y funciones de nivel superior del proyecto:

- Una función que declara el archivo de prueba gana a la del proyecto.
- Cuando dos archivos del proyecto declaran una función que encaja, la llamada es E0005.
- Las sentencias de nivel superior del proyecto no se ejecutan en una prueba. Por eso, una función llamada que lee un `var` de nivel superior encuentra `0`, `false` o `null`. Lo mismo ocurre si lee un `val`, salvo que su valor sea una constante como `val limit = 10`.
- Una prueba no ve las funciones de otro archivo de prueba.

Los archivos se ejecutan uno tras otro, en el orden de sus nombres. Que uno falle no detiene a los demás. Lo que imprime una prueba se muestra cuando falla, o con `--verbose`. Un fallo indica la línea:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Limpieza

`onion clean` borra el directorio `target/` del proyecto y nada más:

```text
$ onion clean
Cleaned target
```

Se niega cuando `target` es un enlace simbólico.

<!-- en: de49c232a8 -->
## Compatibilidad con los scripts y el REPL

El nombre de un comando solo cuenta como primer argumento y escrito exactamente. `onion build.on` ejecuta el script `build.on`, y `onion repl` inicia el [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Todavía no disponible

Un proyecto aún no puede hacer esto:

- varios módulos o un espacio de trabajo en un proyecto; usa en su lugar [una ruta](#another-project-by-path)
- otros directorios que no sean `src/` y `tests/`
- compilar solo los archivos que cambiaron
- volver a ejecutarse cada vez que cambia un archivo; un script sí puede, con `onion --watch`
- scripts o hooks en `onion.toml`

<!-- en: 1c65830e39 -->
## Próximos pasos

- [Ejecutor de scripts (onion)](script-runner.md) - Ejecutar directamente un solo archivo de Onion
- [Compilador (onionc)](compiler.md) - Compilar a archivos de clase
- [REPL](repl.md) - Programación interactiva
