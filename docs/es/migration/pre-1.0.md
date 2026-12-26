<!-- en: 1f23c807b4 -->
# Migrar a 1.0

Onion ordena su sintaxis y su biblioteca antes de la 1.0, mientras romper unos pocos programas aún cuesta poco. Esta página recoge cada uno de esos cambios y qué escribir en su lugar.

Después de la 1.0, Onion mantiene una promesa: un programa que compila en 1.x sigue compilando, y significa lo mismo, en las versiones 1.x posteriores.

<!-- en: bb325f2331 -->
## Cómo actualizar

1. Ejecuta `onion migrate src/ tests/`. Hace los cambios de [la primera tabla](#what-onion-migrate-rewrites).
2. Compila. La mayoría de los demás cambios son errores que dicen qué escribir. Las tablas de abajo los agrupan por tema.
3. Lee [Cambios sin error](#changes-without-an-error). El compilador no los señala.
4. Vuelve a compilar los archivos de clase antiguos. Uno que llama a un método de la biblioteca eliminado o cambiado falla al ejecutarse.

<!-- en: d3f715da7d -->
## Qué reescribe `onion migrate`

| Antes | Ahora |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, para comparar con una variable | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, cuyo final es exclusivo |

- También reescribe el código dentro de `#{...}`, y no toca los comentarios ni el texto normal.
- Lo que no puede decidir queda como estaba, y el comando indica la línea.
- `yield` es ahora una palabra reservada. Llama al método de Java como ``Thread::`yield`()``.
- A mano: `--law-seed` y `--law-samples` son ahora `--contract-seed` y `--contract-samples`, y `--no-check-laws` es `--contracts off`.

<!-- en: ab70ec31e2 -->
## Números

| Antes | Ahora | Escribe |
|---|---|---|
| `1 - 2147483648` | fuera de rango; antes daba la vuelta | `1 - 2147483648L` |
| `-2147483648 as Long` | fuera de rango, pues `as` tiene más precedencia que `-` | `-2147483648L` |
| `val m: Byte = 255B` | fuera de rango | `0b11111111B` |
| `val p: Short = 40000S` | fuera de rango | `val p: Int = 40000` |
| `val n: Byte = -b`, con un `Byte` `b` | E0000: `-b` es un `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Antes | Ahora | Escribe |
|---|---|---|
| `xs.add(null)`, con `xs: List[Int]` | E0000 | `List[Int?]` como tipo |
| `["a", null][0].length()` | E0070: la lista es una `List[String?]` | `?.length()` |
| `total([1, null])`, con `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` que ningún constructor asigna | E0130 | `var name: String = ""`, o `String?` |

- `first`, `last`, `head`, `maxBy` y `minBy` de una lista también pueden dar null. Si el valor existe seguro, escribe `xs[0]` o añade `!!`.
- `db.queryValue` es un `Object?`. Hay más llamadas así en [la guía de seguridad frente a null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Tipos que se deducen con más exactitud

| Antes | Ahora | Escribe |
|---|---|---|
| `val adj = [[1, 2], []]` y después `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, usado como `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, usado como `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }` y después un `TreeSet` en `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, donde `other` es un `Option[String]` | E0000 en esa rama | un mismo tipo en ambas ramas |
| `val r: P[Object, Int] = p.copy(y = 3)`, con `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` en una clase genérica, con `t: T` y `u: U` | E0000 | `t = (u as T)`, si de verdad es un `T` |
| `get().toString()` en `class Mid[U] extends Box[U]` | E0057: `U` puede ser null | `get()?.toString()` |
| `val l = [t.due()]` después de `if t.due() != null`, usado como `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` en `case k =>` después de `case null =>`, usado como `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, con otros valores en `W` | E0129, o E0042 en un tipo sellado | un caso para el resto, o `case _ =>` |

<!-- en: e365a04b9a -->
## Clases, records y enumeraciones

| Antes | Ahora | Escribe |
|---|---|---|
| `override def dec(k: Int?)` sobre `dec(k: Int)` | E0068 | los mismos tipos de parámetros que la base |
| `def n(x: Int)` para un `n(x: JInteger)` abstracto | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: el valor predeterminado se comprueba | un valor predeterminado del tipo correcto |
| `new A(9)` o `a.f(b = 3, a = 7)` sobre un miembro `protected` | E0013, como al pasar todos los argumentos | el miembro bajo `public:` |
| `record R(hashCode: Long)`, y también `toString` y `getClass` | E0010 | otro nombre |
| `def toString(): String?` en un record | E0000, o E0104 si es un `Int` | `def toString(): String` |
| `val unit: Int = 1` en una enumeración con casos `case` | E0121; antes se ignoraba | `static def unit(): Int = 1` |
| dos `instance Show[Int]` en un mismo programa, en cualquier módulo | E0097 | solo una de ellas |
| `internal def helper()` en el nivel superior, llamada desde otro módulo | E0005 o E0013 | sin `internal` |

<!-- en: 797ea3ae40 -->
## Llamadas que encajan con varios métodos

Una llamada puede dar ahora E0006, porque se consideran más sobrecargas, como en Java. Indica a cuál te refieres.

| Antes | Ahora | Escribe |
|---|---|---|
| `g("a")`, con `g(c: CharSequence)` y `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, con `f(n: Long)` y dos `f(n: Int, ...)` con valores predeterminados | E0006 | `f(1L)` |
| `f(x = 1)`, con `f(x: Int)` y `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, con una sobrecarga para `Supplier` y otra para `Callable` | E0006 | un valor con tipo: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | los nombres reales de los parámetros |
| `val n: List[String[]] = JList::of(sa)`, con `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Contratos y tools

| Antes | Ahora | Escribe |
|---|---|---|
| `c.t = 5`, cuando un `invariant` o un `history` de su clase nombra `t` | E0110 | un método o un constructor de esa clase |
| `old(n)` dentro de una lambda de un `ensures` o un `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| una `tool` cuyo código llamado tiene un efecto que `requires` no declara | E0077 | la capacidad que indica el error |
| una `tool` que declara una capacidad que nada usa | E0078 | `requires` sin ella |

Una `tool` cuenta ahora también los métodos que sobrescriben, los inicializadores estáticos y el `close()` de un `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Biblioteca

| Antes | Ahora |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `pair[0]`, `pair[1]` de un `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` usado como `Double` | `(xs.sum() as Double)` |
| `sum` de una `List[Short]` o una `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` y `Sets` ya no existen: nombrarlos da E0003. Llamar a un método sobre `null` lanza una excepción, mientras que estas clases leían una colección vacía.
- **Desde Java:** lee `Http.Response` con `status()`, `body()` y `headers()`; sus campos son privados. `Result.Ok` y los demás records de la biblioteca son clases normales, así que usa `value()` en lugar de un patrón de record.

<!-- en: 85d398deea -->
## Cambios sin error

Estos programas siguen compilando y ahora pueden hacer otra cosa. Búscalos en tu código.

| Programa | Antes | Ahora | Para el resultado anterior |
|---|---|---|---|
| `0x1B`: `B` es un dígito hexadecimal | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, porque se dividen enteros | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: se conserva el final vacío | `Regex::split(s, ",", 0)`, o `Strings::lines(s)` para líneas |
| `xs.take(2)`, `xs.map(f)` y similares | algunas no modificables, o la propia `xs` | siempre una lista nueva que puedes cambiar | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)` y después `p as List` | una lista | `ClassCastException` | `p as Pair` |
| `f("a")`, con `f(o: Object)` y `f[T](c: Comparable[T])` | el primero | el segundo | `f("a" as Object)` |
| `pick()` escrito antes de `pick()` y `pick(n: Int = 1)` | el primero | el segundo, como si se escribe después | otro nombre para uno de ellos |
| `JList::of(sa).size()`, con tres cadenas en `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` junto a un `dec(k: Int)` heredado | una sobrescritura | una sobrecarga (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` en `class C(n: Int) extends P(n + 1)`, donde `P` tiene un campo `n` | el campo | el parámetro | `this.n` |
| una función local que llama a otra local posterior con el nombre de una función externa | la externa | la local | otro nombre para la local |
| `Server` después de `import { geo.* }`, donde el módulo `geo` tiene un `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | código de salida 0 | código de salida 1 | `void` como tipo de retorno |
| `name = "Alice"` en un archivo `config` | se conservan las comillas | `Alice` | `name = "\"Alice\""` |
| un documento `json`, `yaml` o `config` sin una clave cuyo componente tiene un valor predeterminado | un defecto, o `null` | el valor predeterminado | un componente sin valor predeterminado |
| `opts.intOption("count", 3)` para `--count abc` | 3 | `IllegalArgumentException` | un `catch` que dé 3 |
| un bloque `db.transaction` que devuelve `Result.Err` | sus actualizaciones se conservan | se deshacen | actualizaciones fuera de la transacción |
| un cuerpo de petición de más de 10 MiB enviado a `Server` | se lee | se rechaza con 413 | `server.maxBodySize(...)` |
| `:id` en una ruta dada a `server.handle` | solo él mismo | cualquier segmento | una ruta sin `:` |
