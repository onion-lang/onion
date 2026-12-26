<!-- en: 1a8b405e5b -->
# Coleções

Onion usa diretamente as classes de coleções do Java e acrescenta literais, operações encadeáveis e iteração por intervalos.

<!-- en: f7a0dbce65 -->
## Literais de lista

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` também aceita uma lista de um subtipo: uma `List[Shape]` e uma `List[Circle]` formam uma `List[Shape]`. Uma `List[Circle]` e uma `List[Square]` formam uma lista do que as duas são, de novo uma `List[Shape]`.

Um literal que mistura tipos declarados por você contém o que eles compartilham: `[new Circle(1), new Square(2)]` é uma `List[Shape]`. Quando compartilham só `Object` ou um tipo do Java, como em `["a", 1]`, é uma `List[Object]`.

Literais escritos lado a lado compartilham um mesmo tipo de elemento: `[["a", 1], ["b", null]]` é uma `List[List[Object?]]`, então `xs[1].size` funciona. Uma lista guardada em uma variável mantém o próprio tipo.

Um tipo declarado também alarga os números ali dentro: `val xs: List[Double] = [1, 2.5]` guarda `1.0` e `2.5`, e `xs.add(3)` acrescenta `3.0`. Sem a declaração, `[1, 2.5]` é uma `List[Object]`.

Pode haver uma vírgula depois do último elemento. Assim, em várias linhas, todas têm a mesma forma, e acrescentar uma muda só uma linha. Argumentos, parâmetros, componentes de registro, entradas de um map e argumentos de tipo também a aceitam:

```onion
record Server(
  host: String,
  port: Int = 80,
)

val servers = [
  new Server("a"),
  new Server("b", port = 8080),
]
println(servers.size)   // 2
```

<!-- en: 757361882a -->
## Literais de mapa

```onion
val ages = ["alice": 12, "bob": 34]   // insertion-ordered LinkedHashMap
val none = [:]                        // empty map
ages.get("alice")                     // 12
ages["alice"]                         // 12  — index read (same as get)
ages["carol"] = 9                     // index assignment (compiles to put)
ages["alice"] += 1                    // compound assignment through the index
foreach k: String in ages.keySet() { println(k) }
```

<!-- en: 6749903d0c -->
## Literais vazios

`[]` e `[:]` não têm tipos de elemento próprios, então o compilador obtém o tipo do contexto: declarações `val`, retornos, inicializadores de campos e a **posição de argumento**, onde o tipo esperado do parâmetro fornece os tipos dos elementos:

```onion
import {
  java.util.List
  java.util.Map
}

def size(xs: List[String]): Int = xs.size()
def count(m: Map[String, Integer]): Int = m.size()

size([])      // 0  - [] takes the List[String] parameter type
count([:])    // 0  - [:] takes the Map[String, Integer] parameter type
```

O tipo esperado também chega aos **ramos e operandos**, de modo que um literal vazio em um ramo de `if`/`else` ou `match`, em um ramo de `try`/`catch`, no operando direito de `?:` ou no `yield` de um bloco `do` infere o tipo dos elementos em vez de falhar:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

Um `fold` também pode começar de um literal vazio. A lambda diz o que ele contém:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Uma lambda que só chama métodos de `acc`, como `acc.add(x)`, não diz isso: declare o tipo nesse caso.

<!-- en: 42714ca89b -->
## Operações encadeáveis

`java.util.List` e `java.lang.Iterable` são estendidos com métodos auxiliares (embutidos, sem importação), então as transformações se encadeiam com lambdas finais:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Os métodos para dividir em lotes e janelas se encadeiam do mesmo jeito:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## Está lá dentro?

`x in xs` é verdadeiro quando `xs` contém `x`, e `x !in xs` quando não contém:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Significa `xs.contains(x)`, então também funciona na sua própria classe se ela tiver um método `contains`.

<!-- en: f87f2d7117 -->
## Intervalos

`a..b` (com o final incluído) e `a..<b` (sem ele) criam intervalos de inteiros que podem ser percorridos:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Um intervalo como índice pega uma parte de uma `String`, de uma `List` ou de um array:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Uma posição fora dos limites lança `IndexOutOfBoundsException`, como `s[9]`. Para se ajustar aos limites, use `xs.slice(from, to)` ou `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Ordenação

Passe uma lambda onde se espera um `Comparator`:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Percorrendo mapas

Nomes de classes aninhadas funcionam como tipos:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
