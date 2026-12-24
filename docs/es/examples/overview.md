<!-- en: 69d107ead3 -->
# Panorama de los ejemplos

Este capítulo ofrece ejemplos prácticos de programas en Onion que muestran distintas características del lenguaje y patrones de programación.

<!-- en: 2a2ceffcb7 -->
## Programas de ejemplo

Todos los ejemplos están en el directorio `run/` del repositorio de Onion.

<!-- en: 19d2911712 -->
### Programas básicos

- [Hello World](basic.md#hello-world) - Salida sencilla
- [Arrays](basic.md#arrays) - Manejo de arrays
- [Entrada del usuario](basic.md#user-input) - Leer la entrada

<!-- en: 08d4ee40f5 -->
### Ejemplos orientados a objetos

- [Clases y objetos](oop.md#classes-and-objects) - Fundamentos de la orientación a objetos
- [Herencia](oop.md#inheritance) - Extender clases
- [Interfaces](oop.md#interfaces) - Implementar interfaces

<!-- en: 84f18d4ab0 -->
### Programación funcional

- [Expresiones lambda](functional.md#lambda-expressions) - Funciones anónimas
- [Clausuras](functional.md#closures) - Capturar variables
- [Recursión](functional.md#recursion) - Algoritmos recursivos

<!-- en: 27c761c8b3 -->
### Casos prácticos

- [Scripting y línea de comandos](scripting.md) - Argumentos, ejecución de procesos, lectura y escritura de archivos
- [JSON y HTTP](json-http.md) - Análisis de JSON/YAML, nociones de cliente HTTP
- [Asincronía y concurrencia](async.md) - Futures, composición asíncrona, notación do
- [Manejo de errores](error-handling.md) - Option, Result, patrones de validación

<!-- en: cc749e2e5d -->
## Ejecutar los ejemplos

<!-- en: 428f5d09ae -->
### Con el ejecutor de scripts

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Compilar y ejecutar

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Las sentencias de `Hello.on` se convierten en la clase `HelloMain`. `onion.jar` está en el directorio donde se instaló Onion. En Windows, escribe `;` en lugar de `:`.

<!-- en: 1a6edeabfd -->
## Índice de ejemplos

| Archivo | Descripción | Temas tratados |
|------|-------------|----------------|
| `Hello.on` | Hello World | Entrada y salida básicas |
| `Array.on` | Operaciones con arrays | Arrays, bucles |
| `StringCat.on` | Concatenación de cadenas | Cadenas, arrays |
| `ReadLine.on` | Entrada del usuario | Entrada y salida, cadenas |
| `List.on` | Listas dinámicas | ArrayList, operador `<<` |
| `Foreach.on` | Bucle foreach | Iteración, colecciones |
| `Match.on` | Coincidencia de patrones | Expresión `match` |
| `LineFilter.on` | Filtrado con lambdas | Lambdas, clausuras |
| `LineCounter.on` | Procesamiento de archivos | Recursión, entrada y salida |
| `Factorial.on` | Recursión | Funciones recursivas |
| `Primes.on` | Criba de Eratóstenes y factorización | Arrays de booleanos, bucles for/while |
| `Delegation.on` | Patrón de delegación | Interfaces, forward |
| `Calculator.on` | Calculadora con interfaz gráfica | Swing, manejo de eventos |
| `Bean.on` | Patrón JavaBean | Serialización, getters/setters |
| `OrderReport.on` | Un flujo de datos más grande | Registros, enums, operaciones encadenadas sobre colecciones |
| `DeptReport.on` | Agrupación y agregación de CSV | Csv, registros, `groupBy`, Stats |
| `ExprEval.on` | Evaluador de expresiones | Interfaces, polimorfismo |
| `AdtExpr.on` | Evaluador de expresiones como enum ADT | `case` de un `enum`, `match`, exhaustividad |
| `StatsApp.on` | Procesamiento estadístico | Genéricos, métodos de extensión |
| `TodoManager.on` | Gestor de tareas | Registros, enums, métodos de extensión |
| `ShapeProcessor.on` | Figuras geométricas | Herencia, métodos de extensión |
| `TextAnalyzer.on` | Estadísticas de texto | Métodos de extensión de String/List |
| `WordStats.on` | Estadísticas de frecuencia de palabras | Cadenas, `countBy`, registros |
| `LogSummary.on` | Análisis de logs a partir de un shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | Línea de comandos y archivo de configuración | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | Cliente JSON y HTTP | Http, Json, registros |
| `AsyncDownloader.on` | Futures concurrentes | Future, notación do |
| `ShellPipeline.on` | Tubería de procesos del shell | Proc, lectura y escritura de archivos |
| `ResultValidation.on` | Validación con errores | Option, Result |
| `StaticImports.on` | Importación de métodos estáticos | `import { Class::method }` |
| `UnitConverter.on` | Conversor de unidades de línea de comandos | Métodos de extensión, Args |
| `SetOperations.on` | Álgebra de conjuntos | Métodos de `Set` (unión, intersección, diferencia) |
| `PrimitivePredicate.on` | Filtrado con un predicado de tipo primitivo | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Interfaces funcionales de Java con tipos primitivos | `Predicate`, `Supplier`, `Function` con argumentos de tipo primitivos |
| `SortWithPrimitiveComparator.on` | Ordenación con un comparador de tipo primitivo | `java.util.Comparator[Int]`, puente para lambdas primitivas |
| `CollectionUtilities.on` | Utilidades para mapas y listas | Métodos de `Map` (`mapValues`), ordenación propia |
| `FizzBuzz.on` | El clásico FizzBuzz | Bucles, módulo, condicionales |
| `Fibonacci.on` | Fibonacci recursivo frente a iterativo | Recursión, bucles, `Timing` |
| `DataClass.on` | Demostración de `equals`/`hashCode`/`copy` en registros | Registros, `toString`, `copy` |
| `Bidirectional.on` | Un registro, todas las direcciones | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Lectura de cabeceras CSV y agregación | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Análisis manual de argumentos | `onion.Args` |
| `FileWordCounter.on` | Recuento de palabras de un archivo | Lectura de archivos, `BufferedReader` |
| `Generics.on` | Clase genérica Box | Clases genéricas, parámetros de tipo |
| `PairSample.on` | Clase genérica Pair | Clases genéricas, varios parámetros de tipo |
| `Extension.on` | Métodos de extensión en un tipo integrado | Bloques `extension` |
| `NullSafety.on` | Tipos anulables y navegación segura | `T?`, operador de llamada segura `?.` |
| `ValVarInference.on` | Inferencia de tipos con `val`/`var` | Inferencia local de tipos, mutable e inmutable |
| `PrimitivePrint.on` | Imprimir valores primitivos | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Parámetros de tipo función | Tipos función, lambdas |
| `JavaCollectionsSample.on` | Interoperabilidad con colecciones de Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Interoperabilidad con genéricos de Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Juego de adivinar el número | `BufferedReader`, flujo de control |
| `TodoApp.on` | Lista de tareas interactiva en la terminal | `ArrayList`, entrada y salida por consola |
| `HttpJsonClient.on` | Cliente HTTP y JSON | `onion.Http` |
| `RegexLogParser.on` | Análisis de líneas de log | Patrones de expresión regular `re"..."` en `match` |
| `RecordLaws.on` | Reglas de un registro, comprobadas al compilar | `ensures result` en un `static def` |
| `SchemePrefix.on` | Literales con prefijo definidos por el usuario | Literales de cadena sin escapes `prefix"..."` |
| `ShapeFirst.on` | Recorrido por el scripting a partir de shapes | `re"..."`, encadenado, notación do, línea de comandos automática |
| `FixedWidthDemo.on` | Instancia de `Shape` escrita por el usuario | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Shape JSON/YAML con nombre en un registro | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Edición de configuración sin pérdidas | Lens, `Residue`, conservación de comentarios y orden |
| `BrokenLogDemo.on` | Análisis de logs con fallos parciales | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | Programa de línea de comandos derivado de una declaración `tool` | `tool`, capacidades, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Comprimir y descomprimir zip, ida y vuelta con gzip | `onion.Archive` |

<!-- en: 64374b13fb -->
## Ruta de aprendizaje

<!-- en: 352073fab0 -->
### Principiante

1. Empieza con `Hello.on` - Sintaxis básica
2. Prueba `Array.on` - Estructuras de datos
3. Explora `Foreach.on` - Iteración

<!-- en: 339f59edb9 -->
### Intermedio

1. Estudia `Factorial.on` - Recursión
2. Aprende con `LineFilter.on` - Lambdas
3. Repasa `Bean.on` - Patrones orientados a objetos
4. Prueba `UnitConverter.on` - Métodos de extensión y argumentos

<!-- en: 750008ab2d -->
### Avanzado

1. Analiza `Calculator.on` - Programación de interfaces gráficas
2. Comprende `Delegation.on` - Patrones de diseño
3. Examina `LineCounter.on` - Procesamiento de archivos

<!-- en: 5c60492c7e -->
### Práctico

1. `ConfigApp.on` - Crea un cargador de configuración para la línea de comandos
2. `JsonApiClient.on` - Analiza JSON y llama a API HTTP
3. `AsyncDownloader.on` - Ejecuta tareas de forma concurrente
4. `ShellPipeline.on` - Coordina comandos del shell
5. `ResultValidation.on` - Trata los errores de forma funcional

<!-- en: f428f63719 -->
## Próximos pasos

- [Programas básicos](basic.md) - Programas sencillos
- [Ejemplos orientados a objetos](oop.md) - Código orientado a objetos
- [Programación funcional](functional.md) - Programación funcional
- [Scripting y línea de comandos](scripting.md) - Línea de comandos y automatización de procesos
- [JSON y HTTP](json-http.md) - Red y formatos de datos
- [Asincronía y concurrencia](async.md) - Programación concurrente
- [Manejo de errores](error-handling.md) - Validación y errores
