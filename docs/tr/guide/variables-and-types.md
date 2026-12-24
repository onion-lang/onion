<!-- en: 81688c829f -->
# Değişkenler ve Tipler

Onion statik tipli bir dildir; yani her değişkenin tipi derleme sırasında belirlenir.

<!-- en: a8bc8d5ab9 -->
## Tip Bildirimleri

Yerel ve üst düzey `val` / `var` bildirimlerinde başlangıç değeri varsa tip yazılmayabilir. Bir sınıfın alanında tip, ancak değer tipi kendisi belirtiyorsa yazılmayabilir; `new T(...)` veya bir sabit gibi. Başlangıç değeri olmayan bir bildirim her zaman tip ister:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Tip Sistemi

<!-- en: 6833dbbb5d -->
### İlkel Tipler

Onion tüm JVM ilkel tiplerini destekler:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Referans Tipleri

<!-- en: b952a1cbbd -->
#### String Tipi

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Sınıf Tipleri

Her Java veya Onion sınıfı tip olarak kullanılabilir:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Arayüz Tipleri

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### List ve Map Tipleri

Genellikle `List[T]` ve `Map[K, V]` kullanırsınız; ikisinin de sabit biçimi vardır, bu yüzden tipi nadiren yazarsınız:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

Standart kütüphane liste alır ve liste döndürür, bu yüzden programınızda dolaşan tipler bunlardır.

<!-- en: f0536133f2 -->
### Dizi Tipleri

Diziler `Type[]` ile bildirilir ve esas olarak Java ile konuşmak içindir: `main(args: String[])`, ikili giriş/çıkış için `byte[]`, değişken sayıda argüman:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

İşlem hatlarını yeniden kullanmak istediğinizde `args.toList` diziyi listeye çevirir.

<!-- en: ca815a5208 -->
### Null Tipi ve Null Olabilen Tipler

`null` sabiti referans tiplerine atanabilir. Daha iyi null güvenliği için null olabilen tipleri (`T?`) kullanın:

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Null olabilen tipler ve güvenli çağrı işleci (`?.`) hakkında ayrıntılı bilgi için [Null Güvenliği](null-safety.md) sayfasına bakın.

<!-- en: 7dba8e4c01 -->
### Alt Tip (Nothing)

`Nothing` tüm tiplerin alt tipidir ve `return`, `throw`, `break`, `continue` gibi hiç geri dönmeyen ifadeler için kullanılır.

<!-- en: 9fe479f218 -->
## Tip Dönüşümü

<!-- en: 7a55f9b963 -->
### `as` İşlecini Kullanma

`as` işleciyle tipler arasında dönüşüm yapın:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Otomatik Genişletme

Küçük sayı tipleri kendiliğinden daha büyük olanlara genişler:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Açık Daraltma

Daraltan dönüşümler açıkça yazılmalıdır:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Tip Uyumluluğu

<!-- en: d5897ab911 -->
### Atama Uyumluluğu

Bir değer, şu durumlarda bir değişkene atanabilir:

1. Tipler tamamen aynıysa
2. Değerin tipi, değişkenin tipinin alt tipiyse
3. Otomatik genişletme uygulanabiliyorsa (ilkel tiplerde)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Değişken Kapsamı

<!-- en: 73b57e1291 -->
### Yerel Değişkenler

Metotlarda veya bloklarda bildirilen değişkenler:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Alanlar

Alanları `val` / `var` ile bildirin ve `this.field` ile erişin:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Statik Değişkenler

Statik üyeler örneklere değil, sınıfa aittir:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Birden Çok Dosyada Üst Düzey Değerler

Bir projenin dosyaları, fonksiyonlarda olduğu gibi birbirlerinin üst düzey `val` ve `var`'larını adlarıyla görür:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **Çalıştırılan dosya**, değerlerini diğer deyimleri arasında sırayla hesaplar.
- **Diğer her dosya**, değerlerinden birini okuyan bir fonksiyon, metot veya sınıf kullanılmadan hemen önce tüm değerlerini bir seferde hesaplar. Diğer deyimleri çalışmaz ve `args` orada boştur.
- Dosyanın kendi adları önce gelir. Başka iki dosyanın birden bildirdiği bir ad E0002 hatasıdır.
- Bir `var`, `src/` içindeki başka bir dosyadan değiştirilebilir. `tests/` içindeki bir test onu yalnızca okuyabilir.
- Farklı dosyalardaki iki değer birbirinin tipine ihtiyaç duyuyorsa birinin tipini yazın: `val limit: Int = ...`.

Derlenmiş bir kütüphanenin fonksiyonları ve değerleri modülüyle birlikte gelir. `var`'ları salt okunurdur:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- Kendi projenizin adları önce gelir, statik içe aktarmalar da öyle. `max(1, 2)`, her dosyanın içe aktardığı `Math::max` olarak kalır; kütüphaneninki için `geoMain::max(1, 2)` yazın.
- İçe aktarılan iki kütüphanede birden bulunan bir ad bulunamaz. Sınıfını yazın: `geo.on` içindeki `area` için `geoMain::area(3, 2)`.
- `internal def`, bir fonksiyonu kendi modülünün içinde tutar.

<!-- en: 16601c5aae -->
## Tip Çıkarımı

Onion, yerel veya üst düzey bir `val` / `var`'ın tipini başlangıç değerinden çıkarır. Bir sınıfın alanında tip yazılmalıdır; `new T(...)` veya bir sabit gibi değerin tipi kendisinin belirttiği durumlar dışında:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Parçalayan Bildirimler

`val (a, b) = expr`, adları bir record'un bileşenlerine sırayla bağlar (veya getKey/getValue yoluyla bir `Map.Entry`'ye). `var`, bu adları değiştirilebilir yapar. Başlangıç değeri bir kez hesaplanır; sayıların tutmaması derleme hatasıdır.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

Bir `List` ve bir dizi indekse göre parçalanır. Ad sayısından kısaysa istisna fırlatılır:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` bir değeri yok sayar, gerektiği kadar kullanılabilir: `val (_, _, year) = date.split("/")`. Bir `foreach` ([Denetim Akışı](control-flow.md)) ve [sondaki lambda](lambda-expressions.md#trailing-lambdas) da bir değeri aynı biçimde parçalar.

<!-- en: 770dc7d410 -->
## Jenerik Tipler (Java Jenerikleri)

Java'nın jenerik tiplerini kullanırken tip parametrelerini `[]` ile belirtin:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### İlkel Tip Argümanları

Tip argümanları ilkel tipler olabilir (örneğin `Int`). Onion, JVM'in tip silmesini kullanır; bu yüzden ilkel tip argümanları çağrı sınırlarında kutulanır ve kutudan çıkarılır:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Tip Argümanlarının Değişmezliği

Tip argümanları **değişmezdir** (invariant): `Dog`, `Animal`'ın alt tipi olsa da `Box[Dog]`, `Box[Animal]`'a *atanamaz*. Bu, yığın kirlenmesini önler (aksi halde bir `Box[Animal]` görünümü `Dog` olmayan bir şeyi saklayabilirdi). Yalnızca birebir aynı parametreleme uyumludur:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

Değişmezlik tip *argümanları* için geçerlidir; jenerik sınıfın kendisi olağan alt tip ilişkisine uyar (örneğin `ArrayList[String]` bir `List[String]`'dir).

<!-- en: 7cf480db6d -->
## Fonksiyon Tipleri

Fonksiyonlar `Function0` ile `Function10` arasındaki arayüzlerle temsil edilir:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Hedef fonksiyon tipi biliniyorsa lambda parametrelerinde tip yazılmayabilir. Açık bir fonksiyon tipi verilmezse dönüş tipi gövdeden çıkarılır.

- `Function0` - Parametresiz
- `Function1` - Bir parametre
- `Function2` - İki parametre
- ... `Function10`'a kadar

<!-- en: 13405cb5bd -->
## Sonraki Adımlar

- [Null Güvenliği](null-safety.md) - Null olabilen tipler ve güvenli çağrı işleci
- [Denetim Akışı](control-flow.md) - if, while, for, match
- [Fonksiyonlar](functions.md) - Fonksiyon tanımları ve lambda'lar
- [Sınıflar ve Nesneler](classes-and-objects.md) - Nesne yönelimli programlama
