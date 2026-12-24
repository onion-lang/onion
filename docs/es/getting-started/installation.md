<!-- en: 046cef0142 -->
# Instalación

Esta guía te ayuda a instalar y configurar el lenguaje de programación Onion en tu sistema.

<!-- en: e5609ab74b -->
## Requisitos previos

Onion se ejecuta en la JVM y necesita:

- **Java Development Kit (JDK) 17 o posterior**

Compilarlo desde el código fuente no requiere nada más.

<!-- en: 6973cad77b -->
## Métodos de instalación

<!-- en: 78980b4e37 -->
### Método 1: descargar el binario ya compilado (recomendado)

1. Descarga la última versión desde la [página de versiones de GitHub](https://github.com/onion-lang/onion/releases)
2. Extrae el archivo:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   cd onion-dist
   chmod +x bin/*    # Linux and macOS
   ```
3. Añade el directorio `bin` a tu PATH:
   ```bash
   export PATH=$PATH:/path/to/onion-dist/bin
   ```

<!-- en: f890ea157c -->
### Método 2: compilar desde el código fuente

1. Clona el repositorio:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Construye la distribución. La primera vez se descargan las dependencias, con versiones fijadas.
   ```bash
   ./build.on dist
   ```

   En Windows, ejecuta en su lugar `java -jar bootstrap/seed/onion-seed.jar build.on dist`.

   El archivo resultante es `target/standalone/onion-dist.zip`. También puedes añadir `target/standalone/dist/bin` directamente al PATH.

3. Para empaquetar el compilador y sus dependencias en un único JAR, ejecuta
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Ejecuta el instalador local si quieres los comandos en `~/.local/bin`:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Verificar la instalación

Comprueba que Onion está bien instalado:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: 158625f527 -->
## Tiempo de arranque y opciones de la JVM

Onion arranca una JVM en cada ejecución, y la mayor parte de ese tiempo se va en cargar el compilador. Compartir esas clases con un archivo [AppCDS](https://openjdk.org/jeps/350) lo reduce más o menos a la mitad: medido en JDK 25, `onion run/Hello.on` pasa de 0,73 s a 0,38 s.

El instalador `curl | sh` crea ese archivo por ti. Si instalaste desde el zip de la distribución, créalo una vez después de extraerlo:

```bash
ONION_GENERATE_CDS=1 onion run/Hello.on
```

Eso escribe `lib/onion.jsa` (unos 15 MB) junto a `onion.jar`. La generación pasa por el lanzador a propósito: el archivo solo sirve cuando el classpath coincide con el que se usó al crearlo. Vuelve a crearlo después de actualizar Onion o de cambiar de JDK. Hasta entonces, la JVM rechaza en silencio el archivo obsoleto y funciona con normalidad, solo que sin la mejora.

Las demás opciones de la JVM van en `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` hace que el lanzador deje de ocultar los mensajes de la JVM sobre clases compartidas. Así puedes averiguar por qué se ignora un archivo.

<!-- en: d8a3ec02db -->
### Codificación de la consola (Windows)

En Windows, `onion`, `onionc`, `onion repl` y los comandos de proyecto escriben su salida y sus diagnósticos en UTF-8 cuando la salida no es una consola de Windows: una tubería, un archivo o una terminal como Git Bash (mintty). Una consola real (cmd.exe, PowerShell, Windows Terminal, la terminal de VS Code) conserva su propia página de códigos, que ya se muestra bien. stdout y stderr se evalúan por separado, así que `onion script.on > out.txt` escribe UTF-8 en el archivo y los diagnósticos de la consola siguen siendo legibles. En las demás plataformas no cambia nada. Los archivos fuente se leen como UTF-8, salvo que `-encoding` indique otra cosa.

La entrada estándar sigue la misma regla: `IO::readLine` y los demás lectores de `IO` decodifican una tubería o un archivo como UTF-8 (`echo 日本語 | onion script.on`), y una consola de Windows en su propia página de códigos, tanto en JDK 17 como en JDK 18+. Las demás plataformas leen stdin como UTF-8, como ya hacía JDK 18+. `onion.Files` y `file"…"` siempre leen y escriben texto en UTF-8, sea cual sea el juego de caracteres de la plataforma; para cualquier otro, `Files::readText`/`writeText` aceptan un `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` permite cambiar esa elección:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Sin definir, o con `auto`, se aplica el comportamiento descrito. Para fijar otra codificación, combina `native` con la opción propia de la JVM en `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` y `-Dstderr.encoding=...` en JDK 19+, `-Dsun.stdout.encoding=...` y `-Dsun.stderr.encoding=...` en JDK 17 y 18. La entrada estándar se fija con `-Donion.stdin.encoding=...`, que los lanzadores respetan tal cual; con `native`, stdin se decodifica con el juego de caracteres predeterminado de la JVM, como antes.

<!-- en: ba97e5b705 -->
### El demonio de compilación

Cada ejecución de `onionc` arranca una JVM, carga el compilador y lo compila al vuelo antes de llegar a tu archivo. Con `ONION_DAEMON=1`, `onionc` entrega la línea de comandos a un proceso compilador residente y retransmite su salida y su código de salida. Ese proceso arranca la primera vez que se usa, uno por cada usuario, JDK e instalación de Onion. El demonio mantiene el compilador en caliente entre ejecuciones, así que compilar un solo archivo suele tardar una fracción del tiempo:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

El demonio se detiene solo tras 30 minutos sin trabajo; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (o `status`) lo controla a mano. Escucha en un socket de dominio Unix, en un directorio que solo tú puedes leer (`$XDG_RUNTIME_DIR` o el directorio temporal; se cambia con `ONION_DAEMON_SOCKET`), y para eso necesita Java 16 o posterior. Si no se puede contactar con él o arrancarlo, `onionc` simplemente compila en su propio proceso, como antes. `ONION_DAEMON_JAVA_OPTS` añade opciones de la JVM al propio demonio. `onion script.on` también lo usa: el demonio compila y devuelve las clases, y el programa se ejecuta en tu propio proceso, como siempre.

<!-- en: 663008ccfa -->
## Configuración del IDE

<!-- en: 2698772572 -->
### Visual Studio Code

La extensión de Onion colorea los archivos `.on` y muestra errores, autocompletado y referencias mediante el [servidor de lenguaje](../tools/language-server.md). No está en el Marketplace. Constrúyela una vez; hace falta [Node.js](https://nodejs.org/) 20 o posterior:

```bash
git clone https://github.com/onion-lang/onion.git
cd onion/vscode-onion
npm ci
npm run package                                     # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

- **El servidor de lenguaje** es `bin/onion-lsp` en la distribución ZIP o en una compilación desde el código fuente. El instalador `curl | sh` no lo incluye. Sin él solo tendrás los colores.
- **Para que la extensión lo encuentre**, define `ONION_HOME` con el directorio que contiene `bin`, o pon en `onion.serverPath`, en VS Code, la ruta de `onion-lsp`.

<!-- en: 2d5c74c8b5 -->
### Otros editores

Cualquier editor compatible con Language Server Protocol puede arrancar `onion-lsp`. Se comunica por la entrada y la salida estándar. Consulta [Servidor de lenguaje](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Para desarrollar el propio compilador de Onion:

Abre la raíz del repositorio y configura un JDK. Ejecuta `./build.on test` en la terminal para descargar las dependencias, compilar y ejecutar las pruebas de Onion.

<!-- en: 455dc78d44 -->
## Siguientes pasos

- [Tutorial Hola, mundo](hello-world.md) - Escribe tu primer programa en Onion
- [Inicio rápido](quick-start.md) - Aprende lo esencial
- Si vienes de [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) o [Python](../guide/from-python.md)
