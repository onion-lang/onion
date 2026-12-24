<!-- en: ab924c8e2d -->
# Java Programcıları İçin Onion

Onion, Java ile aynı sınıf dosyalarına derlenir ve Java kütüphanelerini doğrudan çağırır. Bu sayfa, farklı yazılanları ve sizi şaşırtacak olanları listeler.

<!-- en: 8fb0c7f463 -->
## Aynı program

```onion
record Order(customer: String, amount: Int)

def totals(orders: List[Order]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach o in orders {
    result[o.customer()] = result.getOrDefault(o.customer(), 0) + o.amount()
  }
  return result
}

val orders = [new Order("ann", 30), new Order("bob", 5), new Order("ann", 12)]
foreach (name, total) in totals(orders) { println("#{name}: #{total}") }
```
```text
ann: 42
bob: 5
```

`public static void main` yoktur, noktalı virgül yoktur, çevresinde bir sınıf da yoktur. Programı `totals.on` olarak kaydedin ve `onion totals.on` ile başlatın.

<!-- en: 642f8f234e -->
## Yazım

| Java | Onion |
|---|---|
| `final int n = 1;` / `int n = 1;` | `val n = 1` / `var n = 1` |
| `int`, `long`, `boolean` | `Int`, `Long`, `Boolean` |
| `List<String>` | `List[String]` |
| `String[] a = new String[3]` | `val a: String[] = new String[3]` |
| `int add(int a, int b) { return a + b; }` | `def add(a: Int, b: Int): Int = a + b` |
| `if (x > 0) { ... }` | `if x > 0 { ... }` |
| `for (var x : xs) { ... }` | `foreach x in xs { ... }` |
| `switch (v) { case 1 -> ...; default -> ... }` | `v match { case 1 => ... case _ => ... }` |
| `cond ? a : b` | `if cond { a } else { b }` |
| `(Dog) animal` | `animal as Dog` |
| `animal instanceof Dog` | `animal is Dog` |
| `Math.max(1, 2)`, `System.out` | `Math::max(1, 2)`, `System::out` |
| `String.class` | `String::class` |
| Fonksiyon olarak `String::trim` | `String::trim` |
| `"a" + x + "b"` | aynısı veya `"a#{x}b"` |
| `import java.util.*;` | `import { java.util.* }` |
| `catch (IOException e)` | `catch e: IOException` |
| `try (var in = open()) { ... }` | `try (val in = open()) { ... }` |
| `class A extends B implements C` | `class A extends B conforms C` |

<!-- en: 8b3cfff351 -->
## Sınıflar

```onion
interface Greeter {
  def greet(name: String): String
}

class Polite(title: String) conforms Greeter {
  val prefix: String = "Dear " + title
  var count: Int = 0
public:
  def greet(name: String): String {
    count += 1
    return "#{prefix} #{name} (#{count})"
  }
  static def formal(): Polite = new Polite("Dr.")
}

val g = Polite::formal()
println(g.greet("Ito"))
println(g.greet("Sato"))
```
```text
Dear Dr. Ito (1)
Dear Dr. Sato (2)
```

- **Erişim, her üyeye yazılan bir sözcük değil, bir bölümdür.** `public:` sonrasındaki her şey herkese açıktır. İlk bölümden önceki üyeler özeldir.
- **Sınıf adından sonraki parametreler** kurucudur. Başka bir kurucu için `def this(...) { ... }` yazın.
- **Yazılacak getter yoktur.** `class Point(val x: Int)`, `x`'i herkese açık bir alan yapar. Yalın veriler için `record` kullanın.

<!-- en: 4ed66fb801 -->
## Sizi şaşırtacak olanlar

| Java'da | Onion'da |
|---|---|
| `==` referansları karşılaştırır | `==` değerleri karşılaştırır ve `null` sorun çıkarmaz. Referansları `===` karşılaştırır |
| Her referans `null` olabilir | Yalnızca `String?` olabilir. Derleyici önce onu denetlemenizi ister |
| Denetlenen istisnalar bildirilmelidir | Hiçbir istisnayı bildirmek veya yakalamak zorunlu değildir |
| `[1, 2]` bir ifade değildir | Değiştirebileceğiniz bir `List[Int]`'tir. `["a": 1]` ise bir `Map`'tir |
| `list.get(0)`, `map.get("a")` | `list[0]`, `map["a"]` |
| `list.stream().map(f).toList()` | `list.map(f)` |
| `if` ve `switch` ne yapılacağını seçer | `if`, `match` ve `try` aynı zamanda değerdir |
| Bir lambda, `BiFunction` gibi bir arayüz ister | `(Int, Int) -> Int` de bir tiptir |
| `? extends T` | Joker tip yoktur. `List[Dog]`, `List[Animal]` değildir |

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }

val name = lookup(2)
println(name ?: "nobody")            // a default
println(name?.length() ?: 0)         // a call only when it is there

val found = lookup(1)
if found != null { println(found.toUpperCase()) }   // found is a String in here

val words = ["pear", "fig", "apple"]
println(words.filter { w -> w.length > 3 }.map(String::toUpperCase).sorted())
```
```text
nobody
0
ANN
[APPLE, PEAR]
```

`name`'i null olamazmış gibi kullanmak bir derleme hatasıdır:

```onion
def lookup(id: Int): String? = if id == 1 { "ann" } else { null }
val name: String = lookup(2)
```

<!-- en: e08cb1f124 -->
## Java kütüphanelerini kullanma

Kütüphanenin adını yazın, sınıfı içe aktarın ve çağırın. Yazılacak bir sarmalayıcı yoktur:

```onion
import {
  java.time.LocalDate
  java.util.concurrent.Executors
}

println(LocalDate::of(2026, 1, 31).plusMonths(1L))

val pool = Executors::newFixedThreadPool(2)
val answer = pool.submit(() -> 6 * 7)     // a lambda is a Callable where Java wants one
println(answer.get())
pool.shutdown()
```
```text
2026-02-28
42
```

Bir Java metodunun döndürdüğü değerin null olup olamayacağını Onion bilmez. Onu Java'daki gibi hemen kullanabilirsiniz. Null olabileceğini biliyorsanız tipi `?` ile yazın.

<!-- en: cf5ff95241 -->
## Araçlarınız

| Kullandığınız | Burada |
|---|---|
| `javac`, `java` | `onionc`, `onion` |
| Maven veya Gradle | `onion.toml` ile `onion build`, `onion test`, `onion package` |
| `mvn dependency:tree`, bir kilit eklentisi | `onion.lock`, derleme tarafından yazılır |
| JUnit | `onion.test.FunSuite`. Bkz. [Test](testing.md) |
| Bir IDE | [Dil sunucusu](../tools/language-server.md) |
| Bir hata ayıklayıcı | Herhangi bir JVM hata ayıklayıcısı. Bkz. [Hata Ayıklama](debugging.md) |

<!-- en: 7b1485e12e -->
## Sonraki Adımlar

- [Null Güvenliği](null-safety.md) ve [Sınıflar ve Nesneler](classes-and-objects.md)
- [Shape'ler](shapes.md) - JSON'u, günlükleri ve ayarları record'lara okuma
- [Java ile Birlikte Çalışma](java-interop.md)
