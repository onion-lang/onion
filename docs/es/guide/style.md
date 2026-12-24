<!-- en: 58be0c6754 -->
# Guía de estilo

Cómo escribir Onion que otras personas puedan leer a la primera. `onion fmt` se ocupa de los espacios. El resto está aquí.

<!-- en: da5e860cd5 -->
## Nombres

| Qué | Cómo | Ejemplo |
|---|---|---|
| Clase, registro, interfaz, enum, trait | `UpperCamelCase`, un sustantivo | `OrderStore` |
| Función, método, variable, parámetro | `lowerCamelCase` | `findOrder`, `lineCount` |
| Constante (`static val`), constante de enum | `UPPER_CASE` | `MAX_RETRIES` |
| Parámetro de tipo | una letra mayúscula | `T`, `K`, `V` |
| Módulo | minúsculas, con puntos | `shop.orders` |
| Archivo | minúsculas; según lo que contiene, no un archivo por clase | `orders.on` |
| Archivo de pruebas | el mismo nombre con `_test` | `orders_test.on` |

- Una función que responde sí o no se lee como una pregunta: `isEmpty`, `hasNext`.
- En un patrón, una minúscula inicial crea un nombre nuevo y una mayúscula compara. Respeta estas reglas, o `case limit =>` no hará lo que parece.

<!-- en: 26de7d6002 -->
## Formato

- Sangra con 2 espacios. Mantén las líneas en 120 caracteres como máximo.
- Omite los puntos y coma.
- Pon `public:` y `private:` al nivel de la clase. Los miembros anteriores al primero son privados.
- Escribe una sola expresión corta después de `=`. Usa llaves para algo más largo.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## Elegir la forma sencilla

| Situación | Escribe |
|---|---|
| Un valor que no cambia | `val`. Usa `var` solo cuando vuelvas a asignar |
| El tipo queda claro por el lado derecho | `val name = "ann"`, sin el tipo |
| Una función pública | Los tipos de sus parámetros y de retorno, siempre |
| Datos | Un `record`, no una clase con campos |
| Una de varias clases de cosas | Una `sealed interface` o un `enum` con `case`, y `match` |
| Convertir una lista en otra | `map`, `filter`, `fold` |
| Hacer algo con cada elemento | `foreach` |
| Una función auxiliar que no necesita estado | Una función de nivel superior, no una clase de métodos `static` |
| Texto con valores dentro | `"#{name}: #{count}"`, no `+` |

<!-- en: 7fff87fb20 -->
## Valores ausentes y errores

| Situación | Escribe |
|---|---|
| Puede faltar un valor, y quien llama sabe por qué | Devuelve `T?` |
| Quien llama debe saber qué salió mal | Devuelve `Result[T, E]` |
| Leer algo de fuera | Un shape, que devuelve un `Outcome` con todos los motivos |
| El propio programa está mal, o no puede continuar | `throw` |

- Usa `!!` solo donde puedas explicar por qué el valor está ahí. Casi siempre es mejor `?:`, `?.` o `if x != null`.
- Captura la excepción que puedas tratar. Un `catch e: Exception` pertenece al borde del programa, donde se registra.
- Nunca dejes un `catch` vacío.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## Proyectos

- **Empieza cada archivo con un `module`** en cuanto el proyecto tenga más de unos pocos. Así, dos archivos con una clase del mismo nombre no chocan.
- **Divide por tema:** `shop.orders`, `shop.billing`. No por tipo de cosa, como `models` y `utils`.
- **Pasa lo que necesita una clase** a su constructor: la base de datos, el reloj. Así las pruebas pueden [sustituirlo](testing.md#replace-what-a-test-cannot-use).
- **Mantén corto `src/main.on`.** Lee la configuración, une las piezas y las arranca.
- **`internal`** oculta un miembro o una clase a los demás módulos.

<!-- en: 06d4d2e255 -->
## Comentarios

- Di por qué, no qué. El qué lo dice el código.
- `/** ... */` delante de una clase o función pública es su documentación. La muestran `onion doc` y el editor. La primera frase debe entenderse por sí sola.

<!-- en: 9a5adedeaa -->
## Deja que comprueben las herramientas

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Corrige una advertencia en lugar de ocultarla. Donde esté equivocada, desactiva solo ese tipo con `--Wno` y su código.

<!-- en: 7cbbafe8aa -->
## Próximos pasos

- [Pruebas](testing.md)
- [Seguridad ante null](null-safety.md)
- [Clases y objetos](classes-and-objects.md)
