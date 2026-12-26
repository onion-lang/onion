<!-- en: cd444f31cc -->
# Temel Sözdizimi

Bu kılavuz, Onion programlama dilinin temel sözdizimi öğelerini anlatır.

<!-- en: 5adaacd267 -->
## Yorumlar

Yorumlar C ve Java'daki gibi yazılır:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Değişkenler

<!-- en: cec8d298e8 -->
### Değişken Bildirimi

Değişkenler `val` (değişmez) veya `var` (değişebilir) ile bildirilir. Yerel bildirimlerde başlangıç değeri varsa tip yazılmayabilir; yoksa tipi açıkça yazın:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Atama, var olan bir değişkeni günceller; yeni bir değişken bildirmez.

<!-- en: 539baab165 -->
### Adlandırma Kuralları

- Değişken adları camelCase kullanır: `firstName`, `totalCount`
- Sınıf adları PascalCase kullanır: `Person`, `Calculator`
- Alanlara `this.field` ile erişilir

<!-- en: 0ecddfbb00 -->
## İlkel Tipler

Onion standart JVM ilkel tiplerini destekler:

| Tip | Açıklama | Örnek |
|------|-------------|---------|
| `Int` | 32 bitlik tam sayı | `42` |
| `Long` | 64 bitlik tam sayı | `42L` |
| `Double` | 64 bitlik kayan noktalı sayı | `3.14` |
| `Float` | 32 bitlik kayan noktalı sayı | `3.14f` |
| `Boolean` | true veya false | `true`, `false` |
| `Char` | Tek bir karakter | `'A'` |
| `Byte` | 8 bitlik tam sayı | `127` |
| `Short` | 16 bitlik tam sayı | `1000` |

<!-- en: 21c8d3ed4c -->
## Sabitler

<!-- en: 8f0a5f2ffa -->
### String Sabitleri

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Sayı Sabitleri

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Alt çizgi, her sayı sabitinde basamakları gruplar:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Karakter Sabitleri

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Boolean Sabitleri

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Null Sabiti

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## İşleçler

<!-- en: d827676d34 -->
### Aritmetik İşleçler

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Karşılaştırma İşleçleri

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Mantıksal İşleçler

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Atama İşleçleri

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Artırma ve Azaltma

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Tip Dönüşümü İşleci

`as` anahtar sözcüğü tipi dönüştürür. Ardından bir metot çağıracaksanız parantez kullanın:

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Listeye Ekleme İşleci

`<<` işleci listelere öğe ekler:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Bir `StringBuilder` üzerinde `sb << "text"`, `sb.append("text")` demektir.

<!-- en: 370d505098 -->
## Listeler ve Map'ler

Bir listeyi köşeli parantezler arasında yazın. Çoğu zaman bunu kullanırsınız: standart kütüphane liste alır ve liste döndürür, hiçbir zaman dizi değil.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Öğeleri `[]` ile okuyup yazın, boyutu `.size` ile sorun:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Bir map sabiti anahtarları değerlerle eşler:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

Listelerin işlem hatları yerleşiktir, bu yüzden nadiren indekse ihtiyaç duyarsınız:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Tamamı için [Koleksiyonlar](collections.md) sayfasına bakın.

<!-- en: 38e2caa951 -->
### Diziler

Diziler vardır, ama onlara tek bir yerde ihtiyaç duyarsınız: Java ile konuşurken. Olağan durumlar `main(args: String[])`, ikili giriş/çıkış için `byte[]` ve değişken sayıda argümandır.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

İşlem hatlarını yeniden kullanmak istediğinizde `args.toList` diziyi listeye çevirir.

<!-- en: 0c077656c3 -->
## İfadeler

<!-- en: de218e72f2 -->
### Aritmetik İfadeler

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### String Birleştirme

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Metot Çağrıları

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Nesne Oluşturma

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Blok Öğeleri

<!-- en: 3696e3efff -->
### Bloklardaki İfadeler

Her ifade doğrudan bir bloğun içinde yer alabilir:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Blok İfadeleri

Bloklar süslü parantezler arasına yazılır:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Kapsam ve Görünürlük

<!-- en: 8b461c4c61 -->
### Yerel Değişkenler

Bir metotta veya blokta bildirilen değişkenler o kapsama özeldir:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Alanlar

Alanlar `val` / `var` ile bildirilir ve onlara `this.field` ile erişilir:

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Erişim Belirleyicileri

Üyeler varsayılan olarak özeldir. Herkese açık üyeler için `public:` kullanın:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Arayüzler

Bir arayüz, gövdesi olmayan metot imzalarını bildirir. Arayüzün tamamı tek satıra sığabilir; gövdesiz bir metottan sonra kapanış `}` işareti aynı satırda gelebilir:

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Modül Sistemi

<!-- en: ad86c77e93 -->
### İçe Aktarma

Onion kodunuzda kullanacağınız Java sınıflarını içe aktarın:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Tam Adlar

İçe aktarmadan tam adı da kullanabilirsiniz:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Sonraki Adımlar

- [Değişkenler ve Tipler](variables-and-types.md) - Tip sistemine yakından bakış
- [Denetim Akışı](control-flow.md) - Koşullar ve döngüler
- [Fonksiyonlar](functions.md) - Fonksiyon tanımları ve lambda'lar
