<!-- en: 1a8b405e5b -->
# Koleksi

Onion memakai kelas koleksi Java secara langsung dan menambahkan literal, pipeline, serta penelusuran rentang di atasnya.

<!-- en: f7a0dbce65 -->
## Literal List

```onion
val xs = [1, 2, 3]          // java.util.List (mutable ArrayList)
val empty = []
xs[0]                        // indexed read
xs[1] = 42                   // indexed write
xs[2] += 1                   // compound assignment
xs + [4, 5]                  // a new list; xs itself stays as it is
```

`+` juga menerima list dari subtipe: `List[Shape]` dan `List[Circle]` menghasilkan `List[Shape]`. `List[Circle]` dan `List[Square]` menghasilkan list dari tipe yang sama-sama mereka miliki, yaitu `List[Shape]` juga.

Literal yang mencampur tipe yang Anda deklarasikan berisi tipe yang sama-sama mereka miliki: `[new Circle(1), new Square(2)]` adalah `List[Shape]`. Jika kesamaannya hanya `Object` atau sebuah tipe Java, seperti pada `["a", 1]`, hasilnya `List[Object]`.

Literal yang berdampingan berbagi satu tipe elemen: `[["a", 1], ["b", null]]` adalah `List[List[Object?]]`, jadi `xs[1].size` dapat dipakai. List dalam sebuah variabel mempertahankan tipenya sendiri.

Tipe yang dideklarasikan juga melebarkan bilangan di dalamnya: `val xs: List[Double] = [1, 2.5]` berisi `1.0` dan `2.5`, dan `xs.add(3)` menambahkan `3.0`. Tanpa deklarasi, `[1, 2.5]` adalah `List[Object]`.

Koma boleh ditulis setelah elemen terakhir. Jika ditulis dalam beberapa baris, setiap baris jadi berbentuk sama, dan menambah satu elemen hanya mengubah satu baris. Ini juga berlaku untuk argumen, parameter, komponen record, entri map, dan argumen tipe:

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
## Literal Map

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
## Literal Kosong

`[]` dan `[:]` tidak memiliki tipe elemen sendiri, jadi kompilator mengambil tipenya dari konteks di sekitarnya: deklarasi `val`, nilai kembalian, nilai awal field, dan **posisi argumen**, di mana tipe parameter yang diharapkan memberikan tipe elemennya:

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

Tipe yang diharapkan juga mencapai **posisi cabang dan operan**, jadi literal kosong di cabang `if`/`else` atau `match`, cabang `try`/`catch`, operan kanan `?:`, atau `yield` sebuah blok `do` dapat menyimpulkan tipe elemennya alih-alih gagal:

```onion
def pick(b: Boolean): List[Int] = if b { [] } else { [1] }   // [] is List[Int]
def orEmpty(o: List[Int]?): List[Int] = o ?: []              // [] is List[Int]
```

`fold` juga boleh dimulai dari literal kosong. Lambda-nya yang menyatakan isinya:

```onion
val doubled = [1, 2].fold([]) { acc, x -> acc + [x * 2] }                 // List[Int]
val sizes = ["a", "bc"].fold([:]) { acc, w -> acc + [w: w.length()] }    // Map[String, Int]
```

Lambda yang hanya memanggil metode pada `acc`, seperti `acc.add(x)`, tidak menyatakannya: dalam hal itu, deklarasikan tipenya.

<!-- en: 42714ca89b -->
## Pipeline

`java.util.List` dan `java.lang.Iterable` diperluas dengan metode pembantu (bawaan, tanpa impor), sehingga transformasi dapat dirangkai dengan trailing lambda:

```onion
val lines = ["alpha beta", "gamma", "alpha delta"]

val lengths = lines
  .filter { s -> s.contains("alpha") }
  .map { s -> s.length() }       // [10, 11]
```

Pembantu untuk membagi per kelompok dan per jendela dirangkai dengan cara yang sama:

```onion
val nums = [1, 2, 3, 4, 5, 6, 7]
nums.chunked(3)      // [[1,2,3], [4,5,6], [7]]  — fixed-size batches
nums.windowed(3)     // [[1,2,3], [2,3,4], ...]  — sliding windows
nums.slice(1, 4)     // [2, 3, 4]                — bounds-clamping sublist
```

<!-- en: 966d928610 -->
## Apakah ada di dalamnya?

`x in xs` benar bila `xs` memuat `x`, dan `x !in xs` benar bila tidak:

```onion
val fruits = ["apple", "fig"]
val prices = ["apple": 120]

println("fig" in fruits)       // true
println("pear" !in fruits)     // true
println("apple" in prices)     // true: a map is asked for its keys
println(5 in 1..10)            // true
println('e' in "hello")        // true
```

Artinya `xs.contains(x)`, jadi bisa juga dipakai pada kelas Anda sendiri bila punya metode `contains`.

<!-- en: f87f2d7117 -->
## Rentang

`a..b` (termasuk akhirnya) dan `a..<b` (tidak termasuk akhirnya) membuat rentang bilangan bulat yang dapat ditelusuri:

```onion
foreach i: Int in 1..5 { println(i) }          // 1 2 3 4 5
foreach i: Int in 0..<xs.size() { use(xs[i]) }     // index iteration

val r = 2..4
r.size()        // 3
r.contains(3)   // true
```

Rentang sebagai indeks mengambil sebagian dari `String`, `List`, atau array:

```onion
val s = "hello"
s[1..3]              // "ell"
s[0..<2]             // "he"
s[2..]               // "llo": to the end
s[..1]               // "he": from the start
[10, 20, 30][1..2]   // [20, 30], a new List
s.getBytes()[0..3]   // a new Byte[] of four
```

Posisi di luar batas melempar `IndexOutOfBoundsException`, seperti `s[9]`. Untuk membatasinya ke tepi, gunakan `xs.slice(from, to)` atau `Strings::substring(s, from, to)`.

<!-- en: 101ae5e1c7 -->
## Pengurutan

Berikan lambda di tempat `Comparator` diharapkan:

```onion
val xs = [3, 1, 2]
Collections::sort(xs, (a, b) -> (a as Int) - (b as Int))
```

<!-- en: 62785f6284 -->
## Menelusuri Map

Nama kelas bersarang dapat dipakai pada posisi tipe:

```onion
foreach (name, age) in ages {            // entry destructuring
  println(name + " is " + age)
}

foreach e: Map.Entry[String, Integer] in ages.entrySet() { // explicit entry form
  println(e.getKey() + " is " + e.getValue())
}
```
