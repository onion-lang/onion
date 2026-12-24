<!-- en: cc47cf2bc1 -->
# Visión general del lenguaje

**Scripts que crecen hasta ser programas.** Onion es un lenguaje de tipado estático que se ejecuta en la JVM y llama a Java directamente.

Si has escrito Java, Kotlin o Scala, casi toda esta página te resultará familiar: las clases, las interfaces, los genéricos y las lambdas funcionan como esperas. Aquí se repasa ese terreno con rapidez para que llegues pronto a lo que es diferente.

<!-- en: a4292f086d -->
## Para qué sirve Onion

Onion es para programas que empiezan pequeños y quizá no sigan siéndolo. El lenguaje es el mismo en todos los tamaños:

| Etapa | Qué haces | Qué obtienes |
|---|---|---|
| Script | `onion report.on` | Un archivo con los tipos comprobados; un `main` con tipos le da opciones y `--help` |
| Proyecto | `onion init`, `onion test`, `onion add` | Varios archivos, pruebas, bibliotecas de Maven |
| Publicación | `onion package` | Un jar que se ejecuta solo con Java |

Consulta [Scripting](scripting.md) para la primera etapa y la [CLI de proyectos](../tools/project-cli.md) para las otras dos.

<!-- en: 161115a6e2 -->
## Leer datos externos

Tanto los scripts como los servicios leen texto de fuera. La mayoría de los lenguajes te entregan un `String` en la frontera (una línea de registro, un cuerpo JSON, un argumento de la línea de comandos) y te dejan el resto a ti. Onion te pide que describas esa frontera una vez y, de esa única descripción, obtiene la lectura, la escritura, el informe de fallos y la CLI.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Un registro de mil líneas con cinco dañadas te da 995 filas **y** las cinco que no se pudieron leer. La mayoría de las herramientas te dan 995 filas y ninguna señal de que las otras cinco existieran.

Esa idea se explica en [Shapes](shapes.md). Todo lo que sigue es el lenguaje corriente.

<!-- en: acae06ca32 -->
## Objetivos de diseño

1. **Un solo lenguaje para todos los tamaños** - un script se convierte en proyecto sin reescribirlo
2. **Seguridad de tipos estática** - detecta errores al compilar sin dejar de ser conciso
3. **Fronteras honestas** - un fallo al leer datos externos es un valor que dice dónde y por qué
4. **Interoperabilidad con Java** - usa cualquier biblioteca de Java sin envoltorios
5. **Comprobado al compilar** - los predicados marcados con `ensures result` se ejecutan durante la compilación
6. **Rendimiento de la JVM** - un entorno de ejecución maduro, sin otra máquina virtual que instalar

<!-- en: 151398199e -->
## Características del lenguaje

<!-- en: aafcba754a -->
### Tipado estático

Cada variable y cada expresión tienen un tipo conocido al compilar:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

El sistema de tipos incluye:
- Tipos primitivos: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Tipos de referencia: clases e interfaces
- Tipos de array: `Type[]`
- Tipo nulo: tratamiento especial de los valores `null`
- Tipo inferior: `Nothing` para las expresiones que no retornan

<!-- en: 1c93b55d80 -->
### Orientación a objetos

Onion admite por completo la programación orientada a objetos:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Características:
- **Clases** - Encapsulación de datos y comportamiento
- **Herencia** - Herencia simple de clases, implementación de varias interfaces
- **Polimorfismo** - Redefinición y sobrecarga de métodos
- **Control de acceso** - Visibilidad pública o privada
- **Interfaces** - Contratos abstractos

<!-- en: 9a23d6d805 -->
### Elementos funcionales

Aunque está orientado principalmente a objetos, Onion incluye características de programación funcional:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Características:
- **Expresiones lambda** - Funciones anónimas con la sintaxis `(params) -> { body }`
- **Clausuras** - Funciones que capturan variables del ámbito que las rodea
- **Funciones de primera clase** - Funciones como valores mediante las interfaces `Function0` a `Function10`

<!-- en: cfb1f49d72 -->
### La JVM como destino

Onion compila directamente a bytecode de la JVM:

- Los archivos `.class` compilados son clases normales de la JVM
- Se pueden empaquetar en JAR junto con clases de Java
- Hereda las características de rendimiento de la JVM
- Acceso a todo el ecosistema de Java

<!-- en: fe13ae686a -->
### Interoperabilidad con Java

Acceso directo y sin fricciones a Java:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Puntos clave:
- Importa clases de Java con `import { }`
- Crea objetos de Java con `new`
- Llama a los métodos de Java con normalidad
- Implementa interfaces de Java
- Extiende clases de Java
- Usa `::` para acceder a los métodos estáticos

<!-- en: 497e26b67d -->
## Modelo de compilación

El compilador de Onion sigue una arquitectura de varias fases:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Modos de compilación

1. **Compilación de archivos** (`onionc`) - Produce archivos `.class`
2. **Ejecución de scripts** (`onion`) - Compila en memoria y ejecuta de inmediato
3. **REPL interactivo** (`onion repl`) - Evalúa expresiones de forma interactiva

<!-- en: 05a2f2643c -->
## Sintaxis destacada

<!-- en: 9ef152a93b -->
### Campos con `val` / `var`

Declara los campos con `val` (inmutable) o `var` (mutable) y accede a ellos con `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### Anotaciones de tipo con `:`

Los tipos se escriben después de dos puntos. Las declaraciones locales pueden omitir el tipo cuando hay un valor inicial:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Acceso estático con `::`

Los métodos y campos estáticos usan `::`:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Las importaciones estáticas predeterminadas permiten usar algunos miembros de clase sin `::` (por ejemplo, `println("Hello")` de `onion.IO`). El conjunto predeterminado es reducido a propósito: funciones auxiliares puras y `onion.IO` como única excepción para la consola. Así, una línea con efectos se reconoce a simple vista: `Files::readText`, `Http::get`, `DateTime::now` y `System::exit` deben escribirse con su clase, o importarse de forma explícita con `import { onion.Files::* }` (una clase entera) o `import { java.lang.System::exit }` (un miembro). La lista está en `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Conversión de tipos con `as`

Las conversiones de tipo usan el operador `as`:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### Coincidencia de patrones con `match`

Coincidencia de patrones al estilo de switch:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## ¿En qué se diferencia de Java?

| Característica | Java | Onion |
|---------|------|-------|
| Declaración de campos | `Type field` | `val/var field: Type` |
| Declaración de variables | `Type variable` | `val/var variable[: Type] = value` |
| Acceso estático | `Class.method()` | `Class::method()` |
| Conversión de tipos | `(Type) value` | `value as Type` |
| Sintaxis de lambda | `(x) -> x + 1` | `x -> x + 1` |
| Coincidencia de patrones | `switch` (Java 14+) | `match` |
| Añadir a una lista | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Limitaciones actuales

1. **Robustez** - El compilador mantiene la exigencia de no fallar ni compilar mal mediante un fuzzer de mutaciones, un corpus de casos que reproducen fallos y pruebas de corrección del código generado; si aun así encuentras un fallo o una compilación incorrecta, envía un ejemplo mínimo que lo reproduzca
2. **Genéricos con borrado de tipos** - No hay información de tipos en tiempo de ejecución; los argumentos de tipo son invariantes (sin varianza ni comodines)
3. **Optimización de llamadas de cola** - Cubre la autorrecursión directa y la mutua, no el estilo general de paso de continuaciones
4. **Diagnósticos** - Algunos errores se notifican en una fase más tardía de lo ideal

Se ha verificado que los ejemplos del directorio `run/` compilan y se ejecutan correctamente.

<!-- en: 09b2a7b422 -->
## Próximos pasos

- [Sintaxis básica](basic-syntax.md) - Aprende los fundamentos
- [Clases y objetos](classes-and-objects.md) - Programación orientada a objetos
- [Interoperabilidad con Java](java-interop.md) - Trabajar con bibliotecas de Java
