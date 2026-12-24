<!-- en: 2fb110bd4e -->
# Servidor de lenguaje (`onion-lsp`)

El servidor de lenguaje de Onion ofrece funciones de IDE para archivos `.on`. Lo usa la extensión de VSCode (`vscode-onion/`) y se puede integrar con cualquier editor compatible con Language Server Protocol.

<!-- en: c19d43c8e5 -->
## Iniciar el servidor

```bash
onion-lsp
```

El servidor se comunica por stdin/stdout mediante LSP.

<!-- en: 417a3a7431 -->
## Funciones disponibles

| Función | Descripción |
|---------|-------------|
| Diagnósticos | Errores y advertencias de compilación mientras escribes, para todo el proyecto |
| Información al pasar el cursor | La declaración, el tipo inferido y el comentario de documentación de un nombre; documentación de palabras clave y tipos integrados |
| Ir a la definición | Salta a lo que designa un nombre, en cualquier archivo del proyecto |
| Buscar referencias | Todos los usos de un nombre en el proyecto, incluidas las pruebas |
| Resaltado | Los demás usos, en el archivo, del nombre bajo el cursor |
| Autocompletado | Miembros después de `.`, `?.` y `::`; en los demás sitios, palabras clave, elementos integrados, módulos y símbolos del usuario |
| Símbolos del documento | Esquema de clases, interfaces, métodos, enums, registros y campos |
| Símbolos del espacio de trabajo | Busca símbolos en los documentos abiertos y sus proyectos |
| Ayuda de firmas | Firmas de métodos mientras escribes una llamada |
| Renombrar símbolo | Renombra lo que hay bajo el cursor en todos los archivos del proyecto |
| Correcciones rápidas | Correcciones para un error, como añadir una importación |
| Indicaciones en línea | Tipos inferidos y nombres de parámetros, mostrados en el texto |
| Formato | Normaliza los espacios, con la misma implementación que `onion fmt` |
| Tokens semánticos | Colorea cada identificador según lo que el documento declara que es |

<!-- en: c9dce5a45a -->
### Diagnósticos del proyecto

Un archivo con un `onion.toml` en un directorio superior se comprueba junto con todos los archivos de `src/`, tal como los compila `onion build`. No hace falta guardar ni construir nada antes.

- Un documento abierto en el editor cuenta con su texto sin guardar, incluidos los archivos nuevos.
- Cuando renombras un método en un archivo, los que aún usan el nombre antiguo muestran el error. También los archivos que no has abierto.
- Los archivos cerrados solo muestran errores. Los abiertos muestran también advertencias.
- Mientras un archivo no se puede analizar, muestra sus errores de sintaxis. Los demás archivos siguen usando su última versión analizable.
- Un archivo de `tests/` se comprueba contra `src/` mientras está abierto.

La comprobación se ejecuta en segundo plano, así que nunca frena la escritura.

<!-- en: e590ca1843 -->
### Completado de miembros

Después de `.`, `?.` o `::`, la lista contiene los miembros de lo que hay delante, y nada más.

| Escribes | Obtienes |
|---|---|
| `s.` con un `String` | sus métodos y los métodos de extensión de `String` |
| `xs.map { x -> x.` | los miembros del tipo del elemento |
| `this.` | también los miembros privados |
| `IO::`, `Color::` | métodos estáticos, campos estáticos, constantes de enum |

- Los tipos vienen del compilador, así que cuentan la inferencia y las comprobaciones de null.
- Cada entrada muestra sus parámetros y su tipo: `map((Int) -> U): List[U]`.
- Un método sobrecargado aparece una sola vez, con el número de las demás sobrecargas.
- La línea puede estar incompleta, y también los bloques que la rodean.
- Cuando el tipo es desconocido, la lista recurre a los métodos y campos que declaran los documentos abiertos.

<!-- en: 013fe79784 -->
### Definición e información del cursor

Ambas preguntan al compilador qué designa un nombre, en lugar de buscar la misma palabra.

- `a.run()` lleva al `run` de la clase de `a`, y a la sobrecarga que eligen los argumentos.
- Una variable local, un parámetro o un parámetro de tipo lleva a la declaración de su propio ámbito.
- En un proyecto, la definición puede estar en un archivo que no has abierto.
- Un nombre de una biblioteca no tiene una definición a la que saltar. Al pasar el cursor se ve su firma.
- Al pasar el cursor sobre una variable declarada sin tipo se ve el tipo que infirió el compilador.
- También se ve el comentario `/** … */` que hay sobre una clase, un método o un campo.

En código que el compilador aún no puede resolver, ambas recurren a las declaraciones con el mismo nombre.

<!-- en: 4d595d9cc9 -->
### Referencias

Buscar referencias muestra los lugares que designan lo mismo, no la misma palabra.

- Busca en `src/` y `tests/`, estén abiertos o no. En un script, busca en el script.
- El método de una interfaz, los métodos que lo implementan y sus sobrescrituras cuentan como uno solo.
- Los comentarios y las cadenas quedan fuera; el código de una interpolación `#{ … }` cuenta.

<!-- en: 5a79cc8bb9 -->
### Renombrar

Renombrar cambia un nombre en todos los lugares donde designa lo mismo, en todos los archivos del proyecto, incluidas las pruebas.

- Otra variable, campo o método con el mismo nombre conserva el suyo.
- El método de una interfaz se renombra junto con sus implementaciones y sobrescrituras.
- Los comentarios y las cadenas no cambian. El código de una interpolación `#{ … }` sí se renombra.
- Una palabra reservada se escribe entre comillas invertidas: `` `class` ``.

**El resultado se compila antes de que lo veas.** Cada nombre debe seguir significando lo mismo. Si no, el cambio se rechaza y el mensaje explica por qué:

| Se rechaza cuando | Ejemplo |
|---|---|
| el nombre nuevo choca con otro, o quedaría capturado | renombrar `a` como `b` donde `b` es un parámetro |
| una biblioteca declara el nombre, o un método que sobrescribe | `toString` |
| un archivo no se puede analizar | corrige antes el error de sintaxis |
| código con errores usa el nombre de una forma desconocida | corrige antes el error |

Renombrar no ve los nombres que están fuera del código. Comprueba tú mismo una clave JSON o YAML que `derive!` toma de un componente de un registro, y una opción de línea de comandos tomada de un parámetro.

<!-- en: c61ecfbc0d -->
### Correcciones rápidas

Pon el cursor sobre un error y abre la bombilla (`Ctrl+.` en VS Code).

| Error | Corrección |
|---|---|
| un nombre mal escrito | cambiarlo por el nombre parecido que da el mensaje |
| E0003, un tipo desconocido | importarlo, del proyecto, sus dependencias, la biblioteca estándar o el JDK |
| `readText(p)`, que no se importa por defecto | escribir `Files::readText(p)` |
| E0070, un valor que puede ser null | `?.`, `?[` o `!!` |
| E0042, un `match` al que le faltan casos | añadir los casos |
| E0067, una última expresión que no se devuelve | añadir `return` |
| E0037, métodos abstractos sin implementar | escribirlos, con sus tipos e importaciones |

- Una importación entra en el `import { … }` del archivo por orden alfabético, o crea uno.
- Una clase tiene una corrección de importación por cada paquete que contiene ese nombre. Los paquetes habituales van primero.
- Los casos y métodos añadidos lanzan `UnsupportedOperationException` hasta que los escribas.

<!-- en: ea6c7a9559 -->
### Indicaciones en línea

El editor muestra lo que el código omite. El texto gris no forma parte del archivo.

| Escribes | Ves |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Un tipo que la línea ya muestra no recibe indicación: `val n = 1`, `val b = new StringBuilder()`.
- Solo los argumentos literales reciben el nombre del parámetro. Un nombre de una letra se omite.
- También se omite el nombre de un parámetro único, salvo que el literal sea `true`, `false` o `null`.
- Un número que viene de un mapa o de un método de Java se muestra como `Int`, aunque puede ser null.

Para desactivarlas en VS Code, define `"editor.inlayHints.enabled": "off"`.

<!-- en: cefc433f2e -->
### Tokens semánticos

Los colores propios de un editor se guían por el aspecto de una palabra, así que `Greeter`, `greet` y `count` parecen iguales. El servidor colorea cada nombre según lo que el documento declara que es: clase, interfaz, enum, registro, método, campo o variable local.

- **Un nombre del que no está seguro conserva el color del editor.** Eso incluye una palabra que solo es clave en algunos lugares, como `conforms`.
- **Tu tema debe admitirlo.** En VS Code, `"editor.semanticHighlighting.enabled": true` lo activa con cualquier tema.

<!-- en: d3d3738f47 -->
### Formato

El editor da formato a un archivo exactamente como `onion fmt`, así que un editor y una comprobación de CI siempre coinciden.

- Ajusta los espacios de la puntuación. No cambia la sangría, no mueve saltos de línea ni toca los tabuladores. [Por qué](project-cli.md#onion-fmt)
- Antes de cambiar el archivo, comprueba que el texto nuevo tiene los mismos tokens que el anterior. Si no, el archivo queda como está.

<!-- en: 16588c2b2a -->
### Classpath y dependencias de un script (`//> using`)

Un archivo con un `onion.toml` en un directorio superior se valida como lo compila `onion build`: con los demás archivos fuente del proyecto y las dependencias que declara `onion.toml`. Un archivo sin él es un script independiente, que se valida contra `.` y los jars a los que resuelven sus [directivas `//> using dep`](script-runner.md): el mismo analizador, la misma resolución y la misma caché que `onion script.on` y `onionc`, así que el editor ve el mismo classpath que una ejecución.

- **Una descarga nunca bloquea el editor.** Hasta que llegan las bibliotecas, una nota en las líneas de las directivas lo indica y los errores del script se retienen. Después, el archivo se comprueba de nuevo.
- **Una directiva mal formada** es un error en su línea y columna, con el mensaje que imprimen `onion` y `onionc`. El resto del archivo se sigue validando, contra los últimos jars que resolvió el script.
- **Una dependencia que no se puede resolver** es un error en las líneas de las directivas, con el mensaje de la resolución, y el archivo se valida sin ella. El fallo se recuerda en vez de reintentarse con cada tecla; guardar el archivo lo reintenta.
- **Dentro de un proyecto no se usan las directivas**, porque `onion build` tampoco las usa; una advertencia en sus líneas indica que declares la dependencia en `onion.toml`. (`onion file.on` y `onionc file.on` sí las leen cuando reciben el archivo directamente.)

<!-- en: f0f09cdc5b -->
## Depuración

`onion-lsp --debug-adapter` es un depurador para editores. Habla el [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) por stdin/stdout. Necesita un JDK; no basta un entorno de Java sin el módulo `jdk.jdi`.

| Puedes | Notas |
|---------|-------|
| Detenerte en una línea | también solo cuando se cumple una condición (`count > 10`), o escribir un mensaje (`count is {count}`) sin detenerte |
| Detenerte en una excepción | por defecto, en una no capturada; si lo pides, también en las capturadas |
| Avanzar paso a paso | por encima, hacia dentro y hacia fuera. La biblioteca estándar y las clases de Java se atraviesan sin parar, pero no una lambda que ellas llamen |
| Ver variables | los registros, las listas y los mapas muestran su contenido. Una lambda muestra también las variables que comparte con el método que la rodea |
| Evaluar una expresión | en la lista de inspección, al pasar el cursor o en la consola: campos, llamadas a métodos, operadores, índices, `new`. Lambdas, no |

Una configuración `launch` admite estas claves:

| Clave | Valor |
|-----|-------|
| `program` | el script que se ejecuta |
| `command` | `"run"` o `"test"` en lugar de `program`: ejecuta el proyecto o sus pruebas |
| `args` | argumentos, como lista |
| `cwd` | el directorio de ejecución; por defecto, el del script |
| `env` | variables de entorno |
| `classpath` | entradas adicionales de classpath para un script, como lista |
| `vmArgs` | opciones para Java, como lista |
| `console` | `"internalConsole"` muestra la salida en el depurador. Por defecto, un editor que pueda abre una terminal, donde el programa también puede leer entrada |

Una configuración `attach` admite `host` (`127.0.0.1`), `port` (`5005`) y `cwd`, el directorio del proyecto. Inicia el programa de modo que [espere a un depurador](../guide/debugging.md#with-jdb). Al desconectarte, continúa.

Por ejemplo, en Neovim con [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Símbolos admitidos

El servidor de lenguaje indexa los siguientes símbolos de los documentos abiertos:

- Clases, interfaces, enums y registros
- Métodos (`def`)
- Campos de clase (`val` / `var`)
- Argumentos de métodos y variables locales

Se usan para el autocompletado, los símbolos del documento y los del espacio de trabajo. Estos últimos cubren también las clases, los métodos y los campos de los demás archivos del proyecto de un documento abierto.

<!-- en: 9caa180455 -->
## Integración con VSCode

Instala la [extensión Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Inicia `onion-lsp` cuando abres un archivo `.on`, y depura el archivo cuando pulsas F5: el `src/` de un proyecto como `onion run`, su `tests/` como `onion test`, y cualquier otro archivo como script. En [Instalación](../getting-started/installation.md#visual-studio-code) se explica cómo obtenerla.
