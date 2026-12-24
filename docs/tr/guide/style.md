<!-- en: 58be0c6754 -->
# Stil Kılavuzu

Başkalarının bir bakışta okuyabileceği Onion nasıl yazılır. Boşluklarla `onion fmt` ilgilenir. Gerisi burada.

<!-- en: da5e860cd5 -->
## Adlar

| Ne | Nasıl | Örnek |
|---|---|---|
| Sınıf, record, arayüz, enum, trait | `UpperCamelCase`, bir isim | `OrderStore` |
| Fonksiyon, metot, değişken, parametre | `lowerCamelCase` | `findOrder`, `lineCount` |
| Sabit (`static val`), enum sabiti | `UPPER_CASE` | `MAX_RETRIES` |
| Tip parametresi | tek büyük harf | `T`, `K`, `V` |
| Modül | küçük harf, noktalarla | `shop.orders` |
| Dosya | küçük harf; içeriğinin adı, her sınıfa bir dosya değil | `orders.on` |
| Test dosyası | `_test` eklenmiş aynı ad | `orders_test.on` |

- Evet veya hayır diye yanıt veren fonksiyon bir soru gibi okunur: `isEmpty`, `hasNext`.
- Desende küçük harf yeni bir ad oluşturur, büyük harf karşılaştırır. Bu yüzden kurallara uyun; yoksa `case limit =>` göründüğü şeyi yapmaz.

<!-- en: 26de7d6002 -->
## Düzen

- 2 boşlukla girintileyin. Satırları 120 karakterde tutun.
- Noktalı virgülleri yazmayın.
- `public:` ve `private:`'ı sınıfın hizasına koyun. İlkinden önceki üyeler özeldir.
- `=`'den sonra tek bir kısa ifade yazın. Daha uzun her şey için süslü parantez kullanın.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## Yalın biçimi seçin

| Durum | Yazın |
|---|---|
| Değişmeyen bir değer | `val`. `var`'ı yalnızca yeniden atama yapıyorsanız kullanın |
| Tip sağ taraftan belli | `val name = "ann"`, tip olmadan |
| Herkese açık bir fonksiyon | Parametre ve dönüş tipleri, her zaman |
| Veri | Alanları olan bir sınıf değil, bir `record` |
| Birkaç türden biri | Bir `sealed interface` veya `case`'li `enum` ve `match` |
| Bir listeyi başka bir listeye çevirme | `map`, `filter`, `fold` |
| Her öğe için bir şey yapma | `foreach` |
| Durum gerektirmeyen bir yardımcı | `static` metotlardan oluşan bir sınıf değil, üst düzey bir fonksiyon |
| İçinde değerler olan metin | `+` değil, `"#{name}: #{count}"` |

<!-- en: 7fff87fb20 -->
## Eksik değerler ve hatalar

| Durum | Yazın |
|---|---|
| Değer bulunmayabilir ve çağıran nedenini bilir | `T?` döndürün |
| Çağıran neyin ters gittiğini bilmelidir | `Result[T, E]` döndürün |
| Dışarıdan bir şey okuma | Tüm nedenleri içeren bir `Outcome` döndüren bir shape |
| Programın kendisi yanlış veya devam edemiyor | `throw` |

- `!!`'ı yalnızca değerin neden orada olduğunu söyleyebildiğiniz yerde kullanın. Çoğunlukla `?:`, `?.` veya `if x != null` daha iyidir.
- Ele alabileceğiniz istisnayı yakalayın. `catch e: Exception`, günlüğe yazıldığı yere, programın kenarına aittir.
- Bir `catch`'i asla boş bırakmayın.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## Projeler

- Projede birkaçtan fazla dosya olunca **her dosyaya bir `module` ile başlayın**. Böylece aynı adlı sınıfı olan iki dosya çakışmaz.
- **Konuya göre bölün:** `shop.orders`, `shop.billing`. `models` ve `utils` gibi türe göre değil.
- **Sınıfın gereksindiğini** kurucusuna **geçirin**: veritabanı, saat. Testler o zaman [onu değiştirebilir](testing.md#replace-what-a-test-cannot-use).
- **`src/main.on`'u kısa tutun.** Ayarları okur, parçaları bir araya getirir ve başlatır.
- **`internal`**, bir üyeyi veya sınıfı diğer modüllerden gizler.

<!-- en: 06d4d2e255 -->
## Yorumlar

- Neyi değil, nedenini söyleyin. Neyi, kod söyler.
- Herkese açık bir sınıfın veya fonksiyonun önündeki `/** ... */` onun belgesidir. `onion doc` ve düzenleyici onu gösterir. İlk cümle tek başına anlaşılmalıdır.

<!-- en: 9a5adedeaa -->
## Denetimi araçlara bırakın

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Bir uyarıyı gizlemek yerine düzeltin. Uyarı yanlışsa `--Wno` ve koduyla yalnızca o türü kapatın.

<!-- en: 7cbbafe8aa -->
## Sonraki Adımlar

- [Test Etme](testing.md)
- [Null Güvenliği](null-safety.md)
- [Sınıflar ve Nesneler](classes-and-objects.md)
