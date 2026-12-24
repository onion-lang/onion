<!-- en: cc47cf2bc1 -->
# Dile Genel Bakış

**Programa dönüşen betikler.** Onion, JVM üzerinde çalışan ve Java'yı doğrudan çağıran, statik tipli bir dildir.

Java, Kotlin veya Scala yazdıysanız bu sayfanın çoğu tanıdık gelecektir: sınıflar, arayüzler, jenerikler ve lambda'lar beklediğiniz gibi çalışır. Bu sayfa bunları hızla geçer, böylece farklı olan kısma gelebilirsiniz.

<!-- en: a4292f086d -->
## Onion ne içindir

Onion, küçük başlayan ve küçük kalmayabilecek programlar içindir. Dil her boyutta aynıdır:

| Aşama | Ne yaparsınız | Elinizde ne olur |
|---|---|---|
| Betik | `onion report.on` | Tipleri denetlenmiş tek bir dosya; tipleri yazılmış bir `main` ona seçenekler ve `--help` kazandırır |
| Proje | `onion init`, `onion test`, `onion add` | Birden çok dosya, testler, Maven kütüphaneleri |
| Sürüm | `onion package` | Yalnızca Java ile çalışan tek bir jar |

İlk aşama için [Betik Yazma](scripting.md), diğer ikisi için [Proje Komutları](../tools/project-cli.md) sayfasına bakın.

<!-- en: 161115a6e2 -->
## Dış verileri okuma

Betikler de servisler de dışarıdan metin okur. Çoğu dil sınırda size bir `String` verir (bir günlük satırı, bir JSON gövdesi, bir komut satırı argümanı) ve gerisini size bırakır. Onion bu sınırı bir kez tanımlamanızı ister; okumayı, yazmayı, hataların bildirilmesini ve komut satırını bu tek tanımdan üretir.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Beş satırı bozuk olan bin satırlık bir günlük size 995 satır **ve** okunamayan beş satırı verir. Çoğu araç 995 satır verir ve diğer beşinin var olduğundan hiç söz etmez.

Bu fikir [Shape'ler](shapes.md) sayfasında anlatılır. Aşağıdakilerin hepsi dilin olağan kısmıdır.

<!-- en: acae06ca32 -->
## Tasarım hedefleri

1. **Her boyutta tek dil** - bir betik, yeniden yazılmadan projeye dönüşür
2. **Statik tip güvenliği** - kısa yazarken hataları derleme sırasında yakalayın
3. **Dürüst sınırlar** - dış veriyi okuyamamak, nerede ve neden olduğunu söyleyen bir değerdir
4. **Java ile birlikte çalışma** - her Java kütüphanesini sarmalayıcı olmadan kullanın
5. **Derleme sırasında denetim** - `ensures result` ile işaretlenen yüklemler derleme sırasında çalışır
6. **JVM performansı** - olgun bir çalışma ortamı, kurulacak ayrı bir sanal makine yok

<!-- en: 151398199e -->
## Dilin Özellikleri

<!-- en: aafcba754a -->
### Statik Tipli

Her değişkenin ve ifadenin tipi derleme sırasında bilinir:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

Tip sisteminde şunlar bulunur:
- İlkel tipler: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Referans tipleri: sınıflar ve arayüzler
- Dizi tipleri: `Type[]`
- Null tipi: `null` değerleri için özel işlem
- Alt tip: geri dönmeyen ifadeler için `Nothing`

<!-- en: 1c93b55d80 -->
### Nesne Yönelimli

Onion nesne yönelimli programlamayı tam olarak destekler:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Özellikler:
- **Sınıflar** - Veriyi ve davranışı bir araya toplar
- **Kalıtım** - Tek sınıftan kalıtım, birden çok arayüz gerçekleştirme
- **Çok biçimlilik** - Metotları geçersiz kılma ve aşırı yükleme
- **Erişim denetimi** - Herkese açık veya özel görünürlük
- **Arayüzler** - Soyut sözleşmeler

<!-- en: 9a23d6d805 -->
### Fonksiyonel Öğeler

Onion öncelikle nesne yönelimlidir, ama fonksiyonel programlama özellikleri de içerir:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Özellikler:
- **Lambda ifadeleri** - `(params) -> { body }` sözdizimiyle adsız fonksiyonlar
- **Kapanışlar** - Çevreleyen kapsamın değişkenlerini yakalayan fonksiyonlar
- **Birinci sınıf fonksiyonlar** - `Function0` ile `Function10` arasındaki arayüzler sayesinde değer olarak fonksiyonlar

<!-- en: cfb1f49d72 -->
### JVM Hedefi

Onion doğrudan JVM bayt koduna derlenir:

- Derlenen `.class` dosyaları standart JVM sınıflarıdır
- Java sınıflarıyla birlikte JAR dosyalarına konabilir
- JVM'in performans özelliklerini taşır
- Java ekosisteminin tamamına erişim

<!-- en: fe13ae686a -->
### Java ile Birlikte Çalışma

Java'ya doğrudan, engelsiz erişim:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Önemli noktalar:
- Java sınıflarını `import { }` ile içe aktarın
- Java nesnelerini `new` ile oluşturun
- Java metotlarını olağan biçimde çağırın
- Java arayüzlerini gerçekleştirin
- Java sınıflarını genişletin
- Statik metotlara `::` ile erişin

<!-- en: 497e26b67d -->
## Derleme Modeli

Onion derleyicisi çok aşamalı bir mimari izler:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Derleme Biçimleri

1. **Dosya derleme** (`onionc`) - `.class` dosyaları üretir
2. **Betik çalıştırma** (`onion`) - Belleğe derler ve hemen çalıştırır
3. **Etkileşimli REPL** (`onion repl`) - İfadeleri etkileşimli olarak değerlendirir

<!-- en: 05a2f2643c -->
## Sözdiziminden Öne Çıkanlar

<!-- en: 9ef152a93b -->
### `val` / `var` ile Alanlar

Alanları `val` (değişmez) veya `var` (değişebilir) ile bildirin ve `this.field` ile erişin:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### `:` ile Tip Bildirimleri

Tip, iki noktadan sonra yazılır. Yerel bildirimlerde başlangıç değeri varsa tip yazılmayabilir:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### `::` ile Statik Erişim

Statik metotlar ve alanlar `::` kullanır:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Varsayılan statik içe aktarmalar, bazı sınıfların üyelerini `::` olmadan kullanılabilir kılar (örneğin `onion.IO`'dan `println("Hello")`). Bu küme bilerek dar tutulmuştur: yalnızca saf yardımcılar ve tek konsol istisnası olarak `onion.IO`. Böylece etkisi olan bir satır kendini belli eder: `Files::readText`, `Http::get`, `DateTime::now` ve `System::exit` sınıf adıyla yazılmalı ya da `import { onion.Files::* }` (sınıfın tamamı) veya `import { java.lang.System::exit }` (tek üye) ile açıkça içe aktarılmalıdır. Liste `src/main/resources/onion/default-static-imports.txt` dosyasındadır.

<!-- en: 96a9e816ba -->
### `as` ile Tip Dönüşümü

Tip dönüşümü ifadeleri `as` işlecini kullanır:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### `match` ile Desen Eşleştirme

Switch benzeri desen eşleştirme:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## Java'dan Farkı Ne?

| Özellik | Java | Onion |
|---------|------|-------|
| Alan bildirimi | `Type field` | `val/var field: Type` |
| Değişken bildirimi | `Type variable` | `val/var variable[: Type] = value` |
| Statik erişim | `Class.method()` | `Class::method()` |
| Tip dönüşümü | `(Type) value` | `value as Type` |
| Lambda sözdizimi | `(x) -> x + 1` | `x -> x + 1` |
| Desen eşleştirme | `switch` (Java 14+) | `match` |
| Listeye ekleme | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Şu Anki Sınırlar

1. **Sağlamlık** - Derleyici; mutasyon tabanlı bir fuzzer, çökmeleri yeniden üreten bir derlem ve kod üretimi doğruluk testleriyle çökmeme ve yanlış derlememe ölçütünü korur; yine de bir çökme veya yanlış derleme görürseniz lütfen en küçük örneğiyle bildirin
2. **Tip silmeli jenerikler** - Çalışma sırasında tip bilgisi yoktur; tip argümanları değişmezdir (varyans veya joker tip yok)
3. **Kuyruk çağrısı eniyilemesi** - Doğrudan ve karşılıklı özyinelemeyi kapsar, genel devam aktarma stilini (continuation-passing) kapsamaz
4. **Tanı iletileri** - Bazı hatalar derleme sürecinde olması gerekenden geç bildirilir

`run/` dizinindeki örneklerin doğru derlenip çalıştığı doğrulanmıştır.

<!-- en: 09b2a7b422 -->
## Sonraki Adımlar

- [Temel Sözdizimi](basic-syntax.md) - Temelleri öğrenin
- [Sınıflar ve Nesneler](classes-and-objects.md) - Nesne yönelimli programlama
- [Java ile Birlikte Çalışma](java-interop.md) - Java kütüphaneleriyle çalışma
