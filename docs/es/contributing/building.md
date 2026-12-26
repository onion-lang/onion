<!-- en: 5688e59e83 -->
# Compilar desde el código fuente

Necesitas Git y un JDK, versión 17 o posterior. No hay que instalar nada más.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

La construcción es `build.on`, un script de Onion. Lo ejecuta el compilador semilla incluido en el repositorio, `bootstrap/seed/onion-seed.jar`.

En Windows, inícialo a través de Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Tareas

Ejecuta `./build.on <task>` desde la raíz de tu copia del repositorio.

| Tarea | Qué hace | Resultado en `target/standalone/` |
|---|---|---|
| `build` | Construye el compilador, la biblioteca y las herramientas | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Ejecuta `test-onion`, `test-llm` y `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Prueba el compilador, la biblioteca y las herramientas | `onion-tests.xml` |
| `test-bootstrap` | Ejecuta solo la comprobación de que el compilador se reproduce a sí mismo byte a byte. `test-onion` la incluye |  |
| `test-llm` | Construye y prueba la [batería LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Prueba los scripts del propio repositorio y construye este sitio |  |
| `assembly` | Empaqueta el compilador y sus dependencias en un solo JAR | `onion-assembly.jar` |
| `dist` | Empaqueta la distribución | `onion-dist.zip` |
| `maven` | Prepara lo que una versión publica en Maven Central | `maven/` |
| `release` | Ejecuta `test`, `assembly` y `dist` juntas | todo lo anterior excepto `maven/` |
| `update-seed` | Sustituye la semilla por el compilador recién construido | `bootstrap/seed/onion-seed.jar` |

Una construcción tarda unos 15 segundos. El conjunto completo de pruebas tarda unos 8 minutos con 4 núcleos.

| Opción | Significado |
|---|---|
| `--language en` o `--language ja` | La configuración regional con la que se ejecutan las pruebas. Por defecto, la de la máquina |
| `--offline` | Falla en lugar de descargar una dependencia que falta |
| `--with-maven` | Con `test`, hace también lo que hace `maven` |
| `--version X.Y.Z` | La versión que escribe `maven`; por defecto, `0.0.0-local` |

La primera construcción descarga las dependencias de Maven Central. `project/dependencies.lock` fija cada una con su suma de comprobación.

Cada construcción parte del código fuente, así que no hay nada que limpiar. Borra `target` para eliminar todo el resultado, incluidas las dependencias descargadas.

<!-- en: c7fed0a915 -->
## Cómo funciona la construcción

1. La semilla compila `src/main/onion`.
2. La semilla compila `src/main/onion-late` contra esas clases.
3. El nuevo compilador vuelve a compilar los dos árboles. El resultado contiene solo estas clases.

Los dos árboles de Onion deben usar solo sintaxis que la semilla entienda. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) explica el orden.

<!-- en: df42b71eff -->
## Usar el resultado

`target/standalone/dist` es una instalación completa:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` funciona por sí solo. `java -jar` inicia el compilador, `onionc`. Para ejecutar un script, indica el punto de entrada:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Ejecutar una sola suite de pruebas {#one-suite}

Primero construye. Después compila una vez las clases auxiliares comunes y ejecuta cualquier archivo de pruebas como un script:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Ejecútalo desde `src/test/onion`; las pruebas localizan el repositorio desde ahí.
- Tras un cambio en el compilador, vuelve a ejecutar `./build.on build` desde la raíz.
- Para la configuración regional japonesa, define `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` necesita además el controlador de la base de datos H2. Asigna a `CLASSPATH` el `h2-*.jar` de `target/standalone/dependencies`, que descarga `./build.on test-onion`.

<!-- en: 6e1d173384 -->
## Pruebas de rendimiento

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

El informe se escribe en `target/readiness/benchmark-v3.json`. Para comprobar rápidamente que funciona, usa los ajustes mínimos:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

El conjunto mide:

- la compilación de `run/Hello.on`, `run/TodoManager.on` y `run/StatsApp.on` en una JVM ya caliente;
- un proceso nuevo de `onion run/Hello.on`, incluidos el arranque y el cierre de la JVM;
- las entradas a una sesión del REPL que no deja de crecer;
- la compilación conjunta de los 20 archivos de `benchmarks/fixtures/automation-project/`.

Cada una se mide 25 veces con un límite de 30 segundos. El proceso nuevo tiene 3 calentamientos y las demás 8; `--warmups N` los cambia todos. El informe guarda los tiempos sin procesar, la mediana y el p95, y los ajustes y la máquina con que se midieron.

Estos límites son el primer hito práctico:

| Medición | Mediana | p95 |
|---|---:|---:|
| Proceso nuevo de `onion Hello.on` | 1.5 s | 2.5 s |
| Compilar `Hello.on`, en caliente | 150 ms | 300 ms |
| Compilar `StatsApp.on`, en caliente | 750 ms | 1.2 s |
| Siguiente entrada del REPL | 100 ms | 250 ms |
| Proyecto de 20 archivos y unas 2.000 líneas | 2.0 s | 3.0 s |

Solo se exigen en la máquina de referencia: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, dos procesadores, 4 GiB de memoria, un montón máximo de 2 GiB y G1. Allí, un resultado por encima de un límite hace fallar la prueba. En otras máquinas el informe dice `informational`.

Para ver en qué se va el tiempo de una compilación, usa `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

`benchmarks/runtime/Idioms.on` mide, en cambio, el código generado. Compara la forma natural de escribir algo con un bucle hecho a mano; una proporción cercana a 1 significa que la forma natural no cuesta nada:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

El servidor web tiene sus propios scripts, para comparar su velocidad con nginx y para someterlo a carga durante horas: consulta [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) compara programas pequeños con los mismos en Go y Rust.

<!-- en: b0d46fb087 -->
## Solución de problemas

| Mensaje | Qué hacer |
|---|---|
| `run this from the root of the checkout` | Entra con `cd` en el directorio que contiene `build.on` |
| `Missing offline dependency` | Ejecútalo una vez sin `--offline` |
| `HTTP 429 fetching ...` | Maven Central está limitando tu dirección; inténtalo más tarde |
| `Unexpected contents: ...` | Borra el archivo que indica y vuelve a construir |
| `UnsupportedClassVersionError` | `java -version` muestra un JDK anterior al 17; en macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Próximos pasos

- [Guía de desarrollo](development.md) - Contribuir a Onion
- [Arquitectura del compilador](../reference/compiler-architecture.md) - Funcionamiento interno
- [Pruebas](development.md#testing-strategy) - Escribir pruebas
