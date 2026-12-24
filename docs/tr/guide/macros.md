<!-- en: aa765fafcc -->
# Makrolar

Onion'da makro bir **sözdizimi tanımıdır**. Kullanımın nasıl göründüğünü, her parçanın hangi tipte olduğunu ve ne anlama geldiğini söyler. Neye açıldığını bilmeden kullanabilirsiniz.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

`onion main.on` ile çalıştırın: `timing` modülü, yanındaki `timing.on`'da bulunur.

<!-- en: eb071df627 -->
## Bir tanımı okuma

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Parça | Anlamı |
|---|---|
| `NAME` | sözdizimine ad verir; `import syntax` ve başka desenler için |
| `[T]` | her kullanımda belirlenen tip parametreleri |
| `PATTERN` | kullanımın tam görünüşü |
| `RESULT` | kullanımın tipi |
| `TEMPLATE` | yerine geçtiği ifade |

Desende `name:Kind` bir değişkendir, `"word"` ise olduğu gibi yazılır.

| Tür | Aldığı |
|---|---|
| `Expr[T]` | `T` tipinde, bir kez hesaplanan bir ifade |
| `Literal[T]` | `T` tipinde bir sabit |
| `Type[T]` | `Class[T]` olarak bir tip: `make!(User)` |
| `Name` | `with`'in bloğa verdiği yeni bir ad |
| `Block[T]` | değeri `T` tipinde olan bir `{ ... }` |
| `Loop[T]` | şablonun döngüde çalıştırdığı bir `{ ... }`: `break` ve `continue` o döngüyü etkiler |
| bir sözdiziminin adı | yalnızca o biçim: `limit:seconds`, `1s`'yi alır, değişken almaz |

İki kullanım biçimi vardır:

- **Bir ifade ve bir sözcük**, örneğin `1s` veya `500ms`. Sıradan bir ifadedir ve `+`'dan daha sıkı bağlanır. İkisi aynı satırda durur.
- **`name!( ... )`**; desende blok varsa ardından bir blok gelir.

<!-- en: 406e154b9b -->
## Bloklar

`timing.on`'a ikinci bir sözdizimi ekleyin. Bloğu istisna fırlattığında onu yeniden çalıştırır:

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

Bloktaki `return`, `break` ve `continue` şablonu değil, **sizin** kodunuzu etkiler:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with`, kullanıcının seçtiği adla bloğa bir değişken verir:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Şablondaki adlar ile kullanım yerindeki adlar aynı olsalar bile asla çakışmaz.

<!-- en: c685e07f86 -->
## Hatalar

Yanlış kullanım, hiçbir şey açılmadan önce, yazdığınız yerde hatadır:

| Yazılan | Hata |
|---|---|
| `"3"s` | E0123: Expr[Int] bekleniyordu, ama bu Literal[String] |
| `retry!(3 time) { }` | E0123: "times" bekleniyordu, ama bu `time` |
| içe aktarma olmadan `println(1s)` | E0124, eklenecek satırla birlikte |

Bir tanım kendi iletisini ekleyebilir. Aynı adlı tanımlar yukarıdan başlayarak denenir:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` artık «Write a unit: 3s or 500ms.» der (E0127).

<!-- en: a3422decaa -->
## Yazılana bakma

Şablon, bir argümanın sözdizimsel tipine göre seçim yapabilir. Seçim derleme sırasında yapılır:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Bir case; `Literal[T]`, `Name` veya bir sözdizimi adlandırır: `case t: seconds =>`.
- `if` koruması sabitin değerini karşılaştırır. Fonksiyonlarınızı çağıramaz.
- `case _` zorunludur. `error("...")` olan bir dal kullanımı reddeder (E0127).

`x.text`, bir argümanın kaynak metnidir:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)`, «failed: xs.size == 3» ile başarısız olur.

<!-- en: a477da1841 -->
## İçe Aktarma

- `import syntax { timing.seconds }` bir sözdizimini, `timing.*` hepsini getirir.
- Bu satır `import { ... }`'tan sonra gelir.
- `a.b` modülü önce derlediğiniz dosyalarda, sonra içe aktaran dosyanın yanındaki `a/b.on` veya `b.on`'da, sonra classpath'te aranır.
- Derlenmiş bir modül sözdizimini taşır; bu yüzden bir jar veya proje bağımlılığı da aynı şekilde çalışır.
- Bir sözdizimi, tanımlandığı dosyada kullanılamaz.
- İki modül aynı biçimi veriyorsa kullanım hatadır (E0125). Adla içe aktarma `.*`'dan önceliklidir.

<!-- en: f8edea6e06 -->
## Tanım kuralları

Derleyici, kimse kullanmasa bile tanımı denetler (E0126 veya olağan tip hataları).

- Bir ifadeyi bitiren sözcük tek bir tanımlayıcıdır. Sayı son eki olamaz: `3d` bir Double'dır.
- İki değişken arasında bir sözcük veya virgül bulunur.
- Şablon `return`, `this`, `super` veya döngü etiketi kullanamaz.
- Şablon bloğunu bir kez anar. Yeniden çalıştırmak için onu döngüye koyun.
- Şablon yalnızca herkese açık üyeleri kullanır, `internal` sınıf kullanmaz: başka modüllerin içinde çalışır.
- Şablon, dosyasının üst düzey `val` veya `var`'ını okuyamaz. Fonksiyonlarda sorun yoktur.
- `Name` ve `Type` yalnızca `name!( ... )` içinde bulunur.

<!-- en: fd6bff8b87 -->
## Düzenleyicide

Dil sunucusu, üzerine gelindiğinde deseni gösterir, kullanımdan tanımına götürür, içe aktarılan biçimleri ve sözcüklerini tamamlar. Sözdiziminin kendisi orada yeniden adlandırılamaz.
