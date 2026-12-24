<!-- en: 1466db9c49 -->
# Lenguaje de programación Onion

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**Scripts que crecen hasta ser programas.** Onion es un lenguaje de tipado estático que se ejecuta en la JVM y llama a Java directamente.

- **Empieza con un solo archivo.** `onion hello.on` comprueba los tipos y lo ejecuta. Un `main` con tipos ya es una línea de comandos con `--help`.
- **Hazlo crecer hasta un proyecto.** `onion init` añade un manifiesto y pruebas, y `onion add` incorpora bibliotecas de Maven. El lenguaje sigue siendo el mismo.
- **Entrégalo.** [`onion package`](tools/project-cli.md#onion-package) genera un único jar que solo necesita Java.

<!-- en: 31c2a15e2b -->
## Características principales

- **Tipado estático** - Detecta errores al compilar, con inferencia de tipos local
- **Seguridad ante null** - Tipos anulables (`T?`), llamadas seguras (`?.`) e indexación segura (`?[]`), Elvis (`?:`), aserción de no nulo (`!!`), conversiones inteligentes y genéricos que distinguen los tipos anulables
- **Tipos de datos** - Registros (genéricos y desestructurables), enums con datos y coincidencia de patrones con comprobación de exhaustividad sobre jerarquías selladas
- **Registros bidireccionales** - Una sola declaración `record ... from re"..." derive!(Json, Yaml)` genera la lectura y la escritura, también en JSON y YAML, en *ambas* direcciones
- **Especificaciones al compilar** - El compilador ejecuta los predicados `ensures result` durante la compilación, de modo que la máquina comprueba invariantes como `parse∘format == id`
- **Clases concisas** - Constructores primarios: `class Point(val x: Int, val y: Int)`
- **Clases de tipos** - `trait` / `instance` con paso de diccionarios para genéricos con restricciones (`sum[T: Numeric]`)
- **Orientación a objetos** - Clases, herencia, interfaces y sobrecarga de métodos
- **Elementos funcionales** - Expresiones lambda, clausuras y funciones de primera clase
- **Composición monádica** - Notación do para los tipos Option, Result y Future
- **Programación asíncrona** - Tipo Future integrado, con combinadores funcionales
- **Interoperabilidad con Java** - Acceso directo a bibliotecas y frameworks de Java
- **Destino JVM** - Compila a bytecode eficiente de la JVM
- **Sintaxis concisa** - Código limpio y legible, con lambdas finales

<!-- en: a82f5f74c7 -->
## Ejemplo rápido

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Primeros pasos

- [Guía de instalación](getting-started/installation.md) - Instala Onion en tu sistema
- [Tutorial Hola, mundo](getting-started/hello-world.md) - Tu primer programa en Onion
- [Inicio rápido](getting-started/quick-start.md) - Lo esencial del lenguaje
- Si vienes de [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) o [Python](guide/from-python.md) - Qué se escribe de otra forma

<!-- en: 19d98fe2b1 -->
## Guía del lenguaje

- [Panorama general](guide/overview.md) - Filosofía y diseño del lenguaje
- [Sintaxis básica](guide/basic-syntax.md) - Variables, operadores y expresiones
- [Variables y tipos](guide/variables-and-types.md) - Sistema de tipos y anotaciones de tipo
- [Seguridad ante null](guide/null-safety.md) - Tipos anulables (`T?`) y el operador de llamada segura (`?.`)
- [Control de flujo](guide/control-flow.md) - if, while, for, foreach, match y la notación do
- [Funciones](guide/functions.md) - Definición de funciones y expresiones lambda
- [Expresiones lambda](guide/lambda-expressions.md) - Clausuras y sintaxis de lambda final
- [Clases y objetos](guide/classes-and-objects.md) - Programación orientada a objetos
- [Herencia](guide/inheritance.md) - Subclases e implementación de interfaces
- [Colecciones](guide/collections.md) - Listas, mapas y operaciones encadenadas integradas
- [Clases de tipos](guide/type-classes.md) - `trait`, `instance` y genéricos con restricciones
- [Interoperabilidad con Java](guide/java-interop.md) - Uso de bibliotecas de Java
- [Shapes](guide/shapes.md) - Fronteras con nombre: leer, escribir y conocer todos los motivos de un fallo de lectura
- [Scripting](guide/scripting.md) - Literales re""/file"", derive!, comprobaciones al compilar, tuberías y línea de comandos automática

<!-- en: 88af174a84 -->
## Trabajar con Onion

- [Pruebas](guide/testing.md) - Pruebas, dobles, servidores y reglas comprobadas al compilar
- [Depuración](guide/debugging.md) - Informes de error, puntos de interrupción y programas que se quedan colgados
- [Bases de datos](guide/database.md) - Registros a partir de SQL, transacciones, pools y pruebas
- [En producción](guide/production.md) - Docker, configuración, registros, métricas, comprobaciones de salud y una parada limpia
- [Guía de estilo](guide/style.md) - Nombres, formato y qué forma elegir

<!-- en: 43798aeac5 -->
## Ejemplos

- [Panorama general](examples/overview.md) - Colección de programas de ejemplo
- [Programas básicos](examples/basic.md) - Hola, mundo; arreglos, bucles y entrada/salida
- [Ejemplos orientados a objetos](examples/oop.md) - Clases, herencia, interfaces y delegación
- [Programación funcional](examples/functional.md) - Lambdas, clausuras, recursión, notación do y Future
- [Scripting y línea de comandos](examples/scripting.md) - Argumentos, ejecución de procesos y archivos
- [JSON y HTTP](examples/json-http.md) - Lectura de JSON/YAML y nociones del cliente HTTP
- [Asincronía y concurrencia](examples/async.md) - Futures, composición asíncrona y notación do
- [Manejo de errores](examples/error-handling.md) - Option, Result y patrones de validación

<!-- en: e584aa913b -->
## Herramientas

- [Compilador (onionc)](tools/compiler.md) - Compila archivos fuente de Onion a archivos .class
- [Ejecutor de scripts (onion)](tools/script-runner.md) - Ejecuta scripts de Onion directamente (compila y ejecuta)
- [CLI de proyectos (onion new/build/run/test/clean)](tools/project-cli.md) - Proyectos de varios archivos, con convención antes que configuración
- [REPL](tools/repl.md) - Consola interactiva para experimentar
- [Integración continua](tools/github-actions.md) - Instala Onion en GitHub Actions y comprueba cada push

<!-- en: 7fb9521d8b -->
## Referencia

- [Especificación del lenguaje](reference/specification.md) - Especificación completa de Onion
- [Biblioteca estándar](reference/stdlib.md) - IO, Option, Result, Future y más
- [Arquitectura del compilador](reference/compiler-architecture.md) - Cómo funciona el compilador
- [Códigos de error](reference/error-codes.md) - Errores de compilación comunes y cómo corregirlos
- [Efectos](reference/effects.md) - El vocabulario de efectos, su tabla y `--effects`
- [Interior del compilador](compiler/tail-call-optimization.md) - Optimización de llamadas de cola

<!-- en: f6a55f6c84 -->
## Contribuir

- [Guía de desarrollo](contributing/development.md) - Cómo contribuir a Onion
- [Compilar desde el código fuente](contributing/building.md) - Construye el compilador desde el código fuente
- [Publicación](RELEASING.md) - Proceso de publicación de versiones

<!-- en: bc9b663c75 -->
## Notas de diseño

- [Clases de tipos](design/type-classes.md) - `trait`/`instance`, coherencia y paso de diccionarios
- [Diseño de los genéricos](GENERICS_DESIGN.md) - Genéricos basados en borrado de tipos
- [Nivel de calidad](quality-bar.md) - Indicadores medibles de calidad práctica

<!-- en: 8aff2b2923 -->
## Historia del proyecto

Onion nació en Java en 2005. Hoy el compilador, las herramientas, las pruebas y el sistema de compilación están escritos en Onion, y el compilador compila su propio código. La biblioteca de ejecución también es Onion.

1. **Análisis sintáctico** - El analizador de Onion, escrito a mano, produce un AST sin tipos.
2. **Reescritura** - Normalización y transformación del AST
3. **Comprobación de tipos** - Inferencia de tipos, resolución de nombres y sobrecargas, y construcción del AST con tipos
4. **Optimización de llamadas de cola** - Convierte la recursión directa en bucles
5. **Optimización de la recursión mutua** - Convierte los grupos `@TailRecursive` en máquinas de estados
6. **Generación de código** - Genera bytecode directamente del AST con tipos mediante ASM
7. **Comprobación de contratos** - Ejecuta comprobaciones, como predicados con muestras, sobre las clases generadas

<!-- en: dbec3506a8 -->
## Comunidad

- [Repositorio en GitHub](https://github.com/onion-lang/onion)
- [Seguimiento de incidencias](https://github.com/onion-lang/onion/issues)
- [Guía para contribuir](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Licencia

Onion es software de código abierto. Consulta [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) para más detalles.

Este software incluye software desarrollado por la [Apache Software Foundation](http://www.apache.org/).
