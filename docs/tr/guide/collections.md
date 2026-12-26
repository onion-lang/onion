<!-- en: 1a8b405e5b -->
# Koleksiyonlar

Onion, Java'nın koleksiyon sınıflarını doğrudan kullanır ve üzerine sabitler, işlem hatları ve aralık dolaşımı ekler.

<!-- en: f7a0dbce65 -->
## Liste Sabitleri

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+`, alt tipten bir listeyi de alır: bir `List[Shape]` ile bir `List[Circle]`, `List[Shape]` oluşturur. Bir `List[Circle]` ile bir `List[Square]`, ikisinin ortak tipinden bir liste, yani yine `List[Shape]` oluşturur.

Bildirdiğiniz tipleri karıştıran bir sabit, ortak oldukları tipi tutar: `[new Circle(1), new Square(2)]` bir `List[Shape]`'tir. `["a", 1]` gibi yalnızca `Object`'i veya bir Java tipini paylaşıyorlarsa `List[Object]` olur.

Yan yana sabitler tek bir öğe tipini paylaşır: `[["a", 1], ["b", null]]` bir `List[List[Object?]]`'tir, yani `xs[1].size` çalışır. Değişkendeki bir liste kendi tipini korur.

Bildirilen tip, içindeki sayıları da genişletir: `val xs: List[Double] = [1, 2.5]`, `1.0` ile `2.5`'i tutar ve `xs.add(3)`, `3.0` ekler. Bildirim olmadan `[1, 2.5]` bir `List[Object]`'tir.

Son öğeden sonra virgül gelebilir. Birden çok satırda böylece her satır aynı biçimde olur ve bir öğe eklemek tek satırı değiştirir. Argümanlar, parametreler, record bileşenleri, map girdileri ve tip argümanları için de geçerlidir:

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
## Map Sabitleri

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
## Boş Sabitler

`[]` ve `[:]`'nin kendi öğe tipi yoktur; bu yüzden derleyici tipi çevresinden alır: `val` bildirimleri, dönüş değerleri, alanların başlangıç değerleri ve öğe tiplerini beklenen parametre tipinin verdiği **argüman konumu**:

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

Beklenen tip **dal ve işlenen konumlarına** da ulaşır; böylece bir `if`/`else` veya `match` dalındaki, bir `try`/`catch` dalındaki, `?:`'nin sağ işlenenindeki veya bir `do` bloğunun `yield`'indeki boş sabit, hata vermek yerine öğe tipini çıkarır:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold` da boş bir sabitten başlayabilir. Neyi tuttuğunu lambda söyler:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

`acc.add(x)` gibi yalnızca `acc` üzerinde metot çağıran bir lambda bunu söylemez: o zaman tipi bildirin.

<!-- en: 42714ca89b -->
## İşlem Hatları

`java.util.List` ve `java.lang.Iterable`, yardımcı metotlarla genişletilmiştir (yerleşik, içe aktarma yok); böylece dönüşümler sondaki lambda'larla zincirlenir:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Gruplara ve pencerelere bölen yardımcılar da aynı biçimde zincirlenir:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## İçinde var mı?

`x in xs`, `xs` içinde `x` varsa doğrudur; `x !in xs` ise yoksa doğrudur:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Anlamı `xs.contains(x)` çağrısıdır; bu yüzden `contains` metodu olan kendi sınıfınızda da çalışır.

<!-- en: f87f2d7117 -->
## Aralıklar

`a..b` (son dahil) ve `a..<b` (son hariç), dolaşılabilir tam sayı aralıkları oluşturur:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

İndeks olarak kullanılan bir aralık, bir `String`'in, `List`'in veya bir dizinin bir parçasını alır:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Dışarıdaki bir konum, `s[9]` gibi `IndexOutOfBoundsException` fırlatır. Bunun yerine sınıra çekmek için `xs.slice(from, to)` veya `Strings::substring(s, from, to)` kullanın.

<!-- en: 101ae5e1c7 -->
## Sıralama

`Comparator` beklenen yerde bir lambda geçirin:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Map Dolaşma

İç içe sınıf adları tip konumlarında çalışır:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
