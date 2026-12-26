<!-- en: 3e830ef17f -->
# Guía de desarrollo

Cómo cambiar el compilador, la biblioteca o la documentación, y cómo comprobar el cambio.

<!-- en: c6144136c5 -->
## Primeros pasos

<!-- en: 7d19e7915b -->
### Requisitos previos

- JDK 17 o posterior
- Git
- Un editor de texto. La extensión de VS Code en `vscode-onion/` resalta los archivos `.on`

<!-- en: f915ecbf92 -->
### Clonar el repositorio

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Construir el proyecto

```bash
./build.on build
```

Esto descarga las dependencias y construye el compilador en `target/standalone/dist`. En Windows, ejecuta `java -jar bootstrap/seed/onion-seed.jar build.on build`. [Compilar desde el código fuente](building.md) enumera todas las tareas.

<!-- en: 0beceb94d8 -->
## Estructura del proyecto

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Flujo de trabajo

<!-- en: 36218d9ec0 -->
### 1. Crea una rama para tu cambio

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Haz los cambios

Escribe en Onion los cambios del compilador y las pruebas. Añade una prueba que falle sin tu cambio.

<!-- en: febd6eea24 -->
### 3. Construye

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Ejecuta las pruebas

Mientras trabajas, [ejecuta las suites que hayas tocado](building.md#one-suite). Antes de abrir un PR, ejecútalo todo:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Prueba a mano

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Respeta el estilo

Sigue el código que lo rodea: 2 espacios de sangría y líneas de 120 caracteres como máximo.

<!-- en: 4a5fb4daa1 -->
### 7. Confirma los cambios

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Sube la rama y crea el PR

```bash
git push origin feature/my-new-feature
```

Después crea un Pull Request en GitHub.

<!-- en: 93e0241dcd -->
## Tareas de desarrollo habituales

<!-- en: 567ef6380b -->
### Modificar el analizador sintáctico

Cambia el archivo que contiene la regla, en `src/main/onion-late/onion/compiler/parser/`. Después construye y ejecuta `FastPathParserParity_test.on` y `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Añadir una función al lenguaje

1. Cambia el archivo de `parser/` que contiene la regla.
2. Cambia `AST.on` y, si hace falta, `TypedAST.on`.
3. Cambia la comprobación de tipos en `Typing.on` y `typing/`.
4. Cambia la generación de bytecode en `backend/BytecodeGenerationPhase.on` y `backend/asm/`.
5. Añade pruebas y ejecuta `./build.on test-bootstrap`.

Antes de usar sintaxis nueva en el propio compilador, construye un compilador que la admita y renueva la semilla con `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Añadir una prueba

Crea `src/test/onion/tests/MyFeature_test.on`. La construcción ejecuta todos los archivos `*_test.on` de ese directorio.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Construye el compilador y después ejecuta la prueba:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Depurar el compilador

Mira lo que ha producido una fase:

| Comando | Qué muestra |
|---|---|
| `onionc --dump-ast file.on` | El árbol después del análisis sintáctico |
| `onionc --dump-typed-ast file.on` | Un resumen del árbol después de comprobar los tipos |
| `onionc --profile-compile file.on` | El tiempo que tardó cada fase |
| `javap -c -p Name.class` | El bytecode |

Un error con el código `I0000` es un fallo del compilador. Su mensaje nombra la fase que falló.

También puedes conectar un depurador de la JVM. Esto espera a uno en el puerto 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Organización del código

[Arquitectura del compilador](../reference/compiler-architecture.md) recorre las fases una por una y nombra los archivos de cada una.

<!-- en: 966372983f -->
## Estrategia de pruebas

Las pruebas son clases de Onion basadas en `onion.test.FunSuite`. Las clases auxiliares de `src/test/onion/src` la extienden:

| Extiende | Para probar |
|---|---|
| `ShellSuite` | Lo que un programa devuelve (`runScript`) o imprime (`captureScript`) |
| `CompilerSuite` | Diagnósticos: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Una sugerencia en los mensajes en inglés y en japonés |
| `CliSuite` | Una herramienta de línea de comandos |
| `CorpusSuite` | Archivos de este repositorio, como `run/` y `docs/` |

Los mensajes de error dependen de la configuración regional, y la CI ejecuta la suite en inglés y en japonés. Comprueba códigos de error como `E0000`, no el texto del mensaje.

La ejecución completa también compila los programas de ejemplo y los ejemplos de la documentación.

<!-- en: 060d66a4f3 -->
## Documentación

<!-- en: db6d50f783 -->
### Documentación del código

Usa comentarios de documentación en las API públicas de Onion.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Documentación para el usuario

Cambia la página de `docs/` y la página japonesa de `docs/ja/` en el mismo PR. Pon un ejemplo de código donde ayude; las pruebas lo compilan.

<!-- en: 966f6ea5e7 -->
### Traducciones

Edita la página inglesa y la japonesa, y no toques los demás idiomas. Estos siguen al inglés sección por sección:

- Cada sección traducida indica el texto inglés del que procede: `<!-- en: 0123456789 -->`.
- Cuando la sección inglesa cambia, el sitio muestra ahí el nuevo texto en inglés.
- Así, una traducción nunca queda desfasada y nunca detiene tu PR.

Compila una vez la herramienta del sitio y usa su comando `translate`:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` marca con `todo` cada sección por traducir: `<!-- en: 0123456789 todo -->`.
2. Traduce el texto que hay bajo la marca y borra la palabra `todo`. Conserva el resto de la marca.
3. Deja como están el código, los enlaces y los niveles de los títulos. Los comentarios del código se pueden traducir. `site build` avisa de cualquier otra diferencia.

**Un idioma nuevo** necesita tres cosas: su código en `translations` dentro de `docs/site.json`, un `docs/<code>/language.json` con su nombre, las palabras del menú y los títulos de las páginas, y un `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commits y Pull Requests

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) dice cómo nombrar un commit, qué necesita un Pull Request y qué ocurre después. Comunica un problema de seguridad como indica [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), nunca en un issue.

<!-- en: fe87a5f758 -->
## Publicación de versiones

[RELEASING.md](../RELEASING.md) enumera los pasos.

<!-- en: 28b031ee7a -->
## Próximos pasos

- [Compilar desde el código fuente](building.md) - Instrucciones detalladas de construcción
- [Arquitectura del compilador](../reference/compiler-architecture.md) - El interior del compilador
- [Especificación del lenguaje](../reference/specification.md) - Detalles del lenguaje
