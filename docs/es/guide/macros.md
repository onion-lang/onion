<!-- en: aa765fafcc -->
# Macros

Una macro en Onion es una **definición de sintaxis**. Dice qué aspecto tiene el uso, qué tipo tiene cada parte y qué significa. Puedes usarla sin saber en qué se expande.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

Ejecútalo con `onion main.on`: el módulo `timing` se encuentra en `timing.on`, a su lado.

<!-- en: eb071df627 -->
## Leer una definición

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Parte | Significado |
|---|---|
| `NAME` | da nombre a la sintaxis, para `import syntax` y para otros patrones |
| `[T]` | parámetros de tipo, deducidos en cada uso |
| `PATTERN` | exactamente el aspecto que tiene un uso |
| `RESULT` | el tipo de un uso |
| `TEMPLATE` | la expresión a la que equivale |

En un patrón, `name:Kind` es una variable y `"word"` se escribe tal cual.

| Clase | Acepta |
|---|---|
| `Expr[T]` | una expresión de tipo `T`, evaluada una sola vez |
| `Literal[T]` | un literal de tipo `T` |
| `Type[T]` | un tipo, como `Class[T]`: `make!(User)` |
| `Name` | un nombre nuevo, que `with` entrega al bloque |
| `Block[T]` | un `{ ... }` con un valor de tipo `T` |
| `Loop[T]` | un `{ ... }` que la plantilla ejecuta en un bucle: `break` y `continue` actúan sobre ese bucle |
| el nombre de una sintaxis | solo esa forma: `limit:seconds` acepta `1s`, no una variable |

Hay dos formas de uso:

- **Una expresión y una palabra**, como `1s` o `500ms`. Es una expresión corriente y tiene más precedencia que `+`. Ambas van en la misma línea.
- **`name!( ... )`**, seguido de un bloque cuando el patrón lo tiene.

<!-- en: 406e154b9b -->
## Bloques

Añade una segunda sintaxis a `timing.on`. Vuelve a ejecutar su bloque cuando este lanza una excepción:

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

`return`, `break` y `continue` dentro de un bloque actúan sobre **tu** código, no sobre la plantilla:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` da al bloque una variable con el nombre que eligió quien usa la macro:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Los nombres de una plantilla y los del lugar de uso nunca chocan, aunque sean iguales.

<!-- en: c685e07f86 -->
## Errores

Un uso incorrecto es un error en el lugar donde lo escribiste, antes de expandir nada:

| Escrito | Error |
|---|---|
| `"3"s` | E0123: se esperaba Expr[Int], pero esto es Literal[String] |
| `retry!(3 time) { }` | E0123: se esperaba "times", pero esto es `time` |
| `println(1s)` sin la importación | E0124, con la línea que hay que añadir |

Una definición puede añadir su propio mensaje. Las definiciones con el mismo nombre se prueban de arriba abajo:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` dice ahora «Write a unit: 3s or 500ms.» (E0127).

<!-- en: a3422decaa -->
## Examinar lo que se escribió

Una plantilla puede elegir según el tipo sintáctico de un argumento. La elección se hace al compilar:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Un caso nombra `Literal[T]`, `Name` o una sintaxis: `case t: seconds =>`.
- Una guarda `if` compara el valor del literal. No puede llamar a tus funciones.
- `case _` es obligatorio. Una rama que es `error("...")` rechaza el uso (E0127).

`x.text` es el texto fuente de un argumento:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` falla con «failed: xs.size == 3».

<!-- en: a477da1841 -->
## Importar

- `import syntax { timing.seconds }` trae una sintaxis, y `timing.*`, todas.
- La línea va después de `import { ... }`.
- El módulo `a.b` se busca en los archivos que compilas, después en `a/b.on` o `b.on` junto al archivo que importa y, por último, en el classpath.
- Un módulo compilado lleva consigo su sintaxis, así que un jar o una dependencia del proyecto funcionan igual.
- Una sintaxis no se puede usar en el archivo que la define.
- Si dos módulos ofrecen la misma forma, usarla es un error (E0125). Una importación por nombre tiene prioridad sobre `.*`.

<!-- en: f8edea6e06 -->
## Reglas para una definición

El compilador comprueba una definición aunque nadie la use (E0126, o los errores de tipos habituales).

- La palabra que termina una expresión es un solo identificador. No puede ser un sufijo numérico: `3d` es un Double.
- Entre dos variables va una palabra o una coma.
- Una plantilla no puede usar `return`, `this`, `super` ni una etiqueta de bucle.
- Una plantilla nombra su bloque una sola vez. Para ejecutarlo de nuevo, ponlo en un bucle.
- Una plantilla solo usa miembros públicos, y ninguna clase `internal`: se ejecuta dentro de otros módulos.
- Una plantilla no puede leer un `val` o `var` de nivel superior de su archivo. Las funciones sí valen.
- `Name` y `Type` solo pueden estar dentro de `name!( ... )`.

<!-- en: fd6bff8b87 -->
## En el editor

El servidor de lenguaje muestra el patrón al pasar el cursor, lleva de un uso a su definición y completa las formas importadas y sus palabras. Allí no se puede renombrar una sintaxis.
