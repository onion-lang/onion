<!-- en: 1a8b405e5b -->
# Коллекции

Onion напрямую использует классы коллекций Java и добавляет к ним литералы, цепочки операций и перебор диапазонов.

<!-- en: f7a0dbce65 -->
## Литералы списков

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` принимает и список подтипа: `List[Shape]` и `List[Circle]` дают `List[Shape]`. `List[Circle]` и `List[Square]` дают список их общего типа, то есть снова `List[Shape]`.

Литерал, в котором смешаны объявленные вами типы, имеет их общий тип: `[new Circle(1), new Square(2)]` — это `List[Shape]`. Если общим для них будет только `Object` или тип Java, как в `["a", 1]`, получится `List[Object]`.

Литералы, стоящие рядом, имеют общий тип элементов: `[["a", 1], ["b", null]]` — это `List[List[Object?]]`, поэтому `xs[1].size` работает. Список, хранящийся в переменной, сохраняет собственный тип.

Указанный тип расширяет и числа внутри: `val xs: List[Double] = [1, 2.5]` содержит `1.0` и `2.5`, а `xs.add(3)` добавляет `3.0`. Без указания типа `[1, 2.5]` — это `List[Object]`.

После последнего элемента можно поставить запятую. Если писать в несколько строк, все строки выглядят одинаково, а добавление новой меняет только одну строку. То же допускают аргументы, параметры, компоненты записи, элементы map и аргументы типа:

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
## Литералы словарей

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
## Пустые литералы

У `[]` и `[:]` нет собственных типов элементов, поэтому компилятор берёт тип из контекста: из объявлений `val`, возвращаемых значений, инициализаторов полей и **позиции аргумента**, где типы элементов задаёт ожидаемый тип параметра:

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

Ожидаемый тип доходит и до **ветвей и операндов**: пустой литерал в ветви `if`/`else` или `match`, в ветви `try`/`catch`, справа от `?:` или в `yield` блока `do` получает тип элементов, а не вызывает ошибку:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold` тоже может начинаться с пустого литерала. О содержимом говорит лямбда:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Лямбда, которая только вызывает методы `acc`, например `acc.add(x)`, об этом не говорит: тогда укажите тип.

<!-- en: 42714ca89b -->
## Цепочки операций

К `java.util.List` и `java.lang.Iterable` добавлены вспомогательные методы (встроенные, без импорта), поэтому преобразования соединяются в цепочки с лямбдами в конце вызова:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Методы для разбиения на части и скользящих окон соединяются так же:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## Есть ли значение внутри?

`x in xs` истинно, когда `xs` содержит `x`, а `x !in xs` — когда не содержит:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Это означает `xs.contains(x)`, поэтому работает и с вашим собственным классом, если у него есть метод `contains`.

<!-- en: f87f2d7117 -->
## Диапазоны

`a..b` (с концом) и `a..<b` (без конца) создают целочисленные диапазоны, которые можно перебирать:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Диапазон в роли индекса берёт часть `String`, `List` или массива:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Позиция за границами вызывает `IndexOutOfBoundsException`, как и `s[9]`. Чтобы вместо этого обрезать по границам, используйте `xs.slice(from, to)` или `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Сортировка

Передайте лямбду там, где ожидается `Comparator`:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Перебор словаря

Имена вложенных классов можно использовать как типы:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
