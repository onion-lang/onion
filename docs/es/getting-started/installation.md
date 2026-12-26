<!-- en: 046cef0142 -->
# Instalación

Esta guía te ayuda a instalar y configurar el lenguaje de programación Onion en tu sistema.

<!-- en: baa24277b8 -->
## Instalar

Un solo comando. No necesita Java ni permisos de administrador, y funciona en una máquina vacía.

**Linux y macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Abre una terminal nueva y pruébalo:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Qué hace el instalador:

- **Onion:** descarga la última versión y la comprueba con las sumas de verificación publicadas. Obtienes `onion`, `onionc`, `onion-repl` y, para los editores, `onion-lsp`.
- **Java:** usa tu JDK 17 o posterior. Si no hay ninguno, descarga un JDK ([Eclipse Temurin](https://adoptium.net/)) que solo utiliza Onion. Tu propio Java se queda como está.
- **PATH:** añade los comandos al `PATH`, en el archivo de inicio de tu shell o en la configuración de usuario de Windows.

|  | Linux y macOS | Windows |
|---|---|---|
| Dónde se instala | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Actualizar | Ejecuta el comando otra vez | Ejecuta el comando otra vez |
| Otra ubicación | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Una versión concreta | `--version=0.170.0` | `-Version 0.170.0` |
| Sin descargar un JDK | `--no-jdk` | `-NoJdk` |
| Añadir la extensión de VS Code | `--vscode` | `-VSCode` |
| No tocar el `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Desinstalar Onion | `--uninstall` | `-Uninstall` |

Las opciones van al final:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Otras formas de instalar

<!-- en: 8dae5e9d9c -->
### Descargar el ZIP

Necesita un JDK 17 o posterior.

1. Descarga `onion-dist-<version>.zip` de la [página de versiones](https://github.com/onion-lang/onion/releases).
2. Extrae el archivo:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Añade su directorio `bin` al `PATH`.

<!-- en: d096ce56f4 -->
### Compilar desde el código fuente

Necesita un JDK 17 o posterior, y nada más.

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

<!-- en: ee2d96d297 -->
## Tiempo de arranque y opciones de la JVM

Onion inicia una JVM en cada ejecución, y buena parte de ese tiempo se va en cargar el compilador. Onion guarda esas clases en un archivo de arranque ([compartición de datos de clases](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)), que reduce el tiempo de ejecutar `run/Hello.on` de unos 0,32 s a 0,15 s (JDK 21).

No tienes que hacer nada para ello:

- La primera ejecución crea el archivo en segundo plano. Tarda unos dos segundos.
- Después de actualizar Onion o el JDK, la siguiente ejecución crea uno nuevo.
- Es `lib/onion.jsa` (unos 20 MB), junto a `onion.jar`. Si no puedes escribir ahí, va al directorio de caché de Onion (`$ONION_CACHE_DIR`, o `~/.cache/onion` en Linux).

`ONION_CDS_ARCHIVE=<path>` pone el archivo en otro lugar, y `ONION_CDS_ARCHIVE=off` lo desactiva.

Las demás opciones de la JVM van en `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` hace que el lanzador deje de ocultar los mensajes de la JVM sobre clases compartidas. Así puedes averiguar por qué se ignora un archivo.

<!-- en: 994d935ab4 -->
### Codificación de la consola (Windows)

En Windows, `onion`, `onionc`, `onion repl` y los comandos de proyecto escriben su salida y sus diagnósticos en UTF-8 cuando la salida no es una consola de Windows: una tubería, un archivo o una terminal como Git Bash (mintty). Una consola real (cmd.exe, PowerShell, Windows Terminal, la terminal de VS Code) conserva su propia página de códigos, que ya se muestra bien. stdout y stderr se evalúan por separado, así que `onion script.on > out.txt` escribe UTF-8 en el archivo y los diagnósticos de la consola siguen siendo legibles. En las demás plataformas solo importa que falte la configuración regional: en un contenedor o con cron, Java convertiría cada `é` en `?`, en la salida, los argumentos y los nombres de archivo. Ahí Onion usa UTF-8. Los archivos fuente se leen como UTF-8, salvo que `-encoding` indique otra cosa.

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

<!-- en: 0ea7605785 -->
### Visual Studio Code

Busca "Onion Language" en la vista de extensiones, o abre [su página en el Marketplace](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). VSCodium, Cursor y Windsurf la encuentran en [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Abre un archivo `.on` y la extensión te ofrecerá instalar también Onion.

Desde una terminal, `--vscode` hace que el instalador añada también la extensión, en cualquiera de estos editores.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Abre un archivo `.on`, haz clic a la izquierda de un número de línea para poner un punto de interrupción y pulsa F5. Tendrás errores, autocompletado, referencias y un depurador ([servidor de lenguaje](../tools/language-server.md)).

- **Si Onion está en otro lugar,** define `ONION_HOME` con el directorio que contiene `bin`, o pon en `onion.serverPath`, en VS Code, la ruta de `onion-lsp`.
- **Para añadir la extensión a mano,** saca `editors/onion-lang.vsix` de la distribución y ejecuta `code --install-extension onion-lang.vsix`. Las versiones la incluyen desde la 0.171.0.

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
