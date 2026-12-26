<!-- en: 592c9d6056 -->
# Betik Yazma

Onion, bash'e sığmayacak kadar büyüyen kabuk betiklerinin yerini almak için yapılmıştır. Bu sayfa, betik araçlarını baştan sona tanıtır.

<!-- en: 275a0da261 -->
## Betikleri Çalıştırma

```bash
onion script.on arg1 arg2     # compile in memory and run
onion --watch script.on       # rerun on every save
onion repl                    # interactive REPL
```

Betikler shebang kullanabilir:

```onion
#!/usr/bin/env onion
println("hello")
```

Üst düzey deyimler sırayla çalışır; `args` komut satırını tutar. Derleme hataları sıfırdan farklı bir durumla çıkar.

<!-- en: fa4e5194d6 -->
## Komut Satırı Argümanları

```onion
val opts = Args::parse(args)

if opts.flag("verbose") { ... }          // --verbose (-v is flag("v"))
val out = opts.option("output", "a.txt") // --output=x or --output x
val n = opts.intOption("count", 1)       // numeric with default
val files = opts.positional()            // everything else
```

`flag(..)` ve `option(..)`'ı `positional()`'dan **önce** sorun. `--verbose a.txt`, bir bayrak ile bir dosya da, değeri olan bir seçenek de olabilir; ayrıştırıcı siz sorunca karar verir. Tek soru `flag("verbose")` ise `a.txt`, `positional()`'a geri döner. Önce `positional()`'ı okursanız `a.txt` henüz orada değildir.

<!-- en: c64dc96ceb -->
## Dış Komutları Çalıştırma

```onion
val branch = Proc::run("git", "branch", "--show-current")  // capture stdout, throw on failure

val r = Proc::capture("sh", "-c", "ls missing")            // never throws
if r.failed() { println(r.stderr()) }

val code = Proc::exec("make", "build")                     // inherit console, exit status
```

`Proc::runIn(dir, ...)` biçimleri bir çalışma dizini alır. `Proc::command("make").eachLine { l -> ... }` çıktıyı geldikçe verir, `Proc::command("node", "api.js").start()` ise bir komutu [betiğin yanında](../reference/stdlib.md#proc-module) çalıştırır.

<!-- en: 5c0426ca91 -->
## Sorular, Renkler ve İlerleme

```onion
val port = Terminal::ask("Port?") { s -> s.toIntOrNull() }
if Terminal::confirm("Start on #{port}?", true) { println(Terminal::green("started")) }
Terminal::progress("Copying", Files::glob(".", "*.txt")) { f -> Files::copy(f, f + ".bak") }
```

Bunlar bir boru hattında ve CI'da da düzgün davranır: renk ve çubuk olmaz, hazır yanıtı olan bir soru o yanıtı alır. Bkz. [Terminal modülü](../reference/stdlib.md#terminal-module).

<!-- en: fcc4af613c -->
## Dosyalar ve Glob'lar

```onion
val text = Files::readText("config.txt")
Files::writeText("out.txt", text.toUpperCase())

foreach f: String in Files::glob(".", "*.on") {
  println(f)
}
Files::glob("src", "**/*.java")    // recursive
```

<!-- en: 74f8e50199 -->
## JSON ve HTTP

```onion
val body = Http::get("https://api.github.com/repos/onion-lang/onion")
val v = Json::value(body)
println(v["name"].asString() + " stars=" + v["stargazers_count"].asInt())
```

`Json::value` içinde gezinilebilen bir değer döndürür: nesnelere ve dizilere indeksle girin, sonra `asString` / `asInt` / `asDouble` / `asBoolean` ile dönüştürün; `isNull()`, istisna fırlatmak yerine eksik yolları bildirir.

<!-- en: ebf03e4cff -->
## Ön Ekli Sabitler

`re"..."` / `file"..."` / `http"..."`, HAM metin sabitleridir (ters bölüler olduğu gibi kalır, `\\d` yazmak gerekmez) ve `re(...)`, `file(...)`, `http(...)` çağrılarına çevrilir:

```onion
val p    = re"\d+-\d+"                        // compiled Pattern
val rows = file"data.csv".csvRows()           // read + RFC 4180 parse, header-mapped
val text = file"notes.txt".text()             // also: lines() / json() / write() / append()
val body = http"https://api.example.com".get() // also: getJson() / post() / postJson()
```

Sabit ile fonksiyon biçimi eşdeğerdir; bu yüzden değişken değerler için `file(path)` yeterlidir.

Ön ek `re`/`file`/`http` ile sınırlı değildir: hemen ardından ham metin gelen **her tanımlayıcı**, `prefix("...")`'e çevrilen bir ön ekli sabittir. O adda bir fonksiyon tanımlayarak kendinizinkini oluşturabilirsiniz; başka bir düzenek gerekmez:

```onion
def sql(query: String): String = "[SQL] " + query.trim()
def money(raw: String): Double = Double::parseDouble(raw.substring(1))

sql"SELECT * FROM users WHERE id = 5"   // -> sql("SELECT ...")
money"$19.99"                            // -> money("$19.99") -> 19.99
```

Tanımlayıcı tırnağa bitişik olmalıdır (`prefix"..."`); boşluk varsa (`prefix "..."`) sıradan bir tanımlayıcı ve ardından gelen bir metindir. Hemen ardından metin gelen ayrılmış anahtar sözcük etkilenmez: `return"x"`, ön ekli çağrı değil, `return "x"` olarak kalır. Tanımlanmamış ön ek, sözcük çözümleme hatası değil, olağan bir «metot bulunamadı» hatasıdır.

<!-- en: d2171cc26b -->
## Desen Eklenmiş Record'lar

Bir record'a düzenli ifade ekleyin; biçiminden tipli bir ayrıştırıcı türetilir ve yakalama grupları bileşen tiplerine dönüştürülür:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

val hits = Access::parseAll(file"access.log".text())   // List[Access], bad lines skipped
val one  = Access::parse(line)                          // Access? (null on no match)
```

`null` almak yerine bir satırın neden başarısız olduğunu öğrenmek için `shape` bölümü kullanın. Shape kılavuzunda [hangisinin kullanılacağını](shapes.md#from-re-or-shape) gösteren bir tablo vardır.

<!-- en: 6014fea5de -->
## `derive!` ile Serileştirme Türetme

`derive!(Json)` / `derive!(Yaml)`, bir biçimin iki yönünü de record'un biçiminden üretir; elle serileştirici yazılmaz. `derive!` bir tip sınıfı değil, makrodur (`!`, kullanıldığı yerde açıldığını belirtir). `u.toJson()` ile yazın, `User::fromJson(s)` ile okuyun.

```onion
record User(name: String, age: Int) derive!(Json, Yaml)

u.toJson()                   // {"name":"ko","age":3}
val a = User::fromJson(s)    // User?  (null on bad input)
u.toYaml()                   // name: ko\nage: 3
val b = User::fromYaml(s)    // User?
```

Tüm biçimler tek bir `toMap` / `fromMap` çekirdeğini paylaşır; bu yüzden biçim eklemek için ortak `Map` üzerinde `parse` / `stringify` sunan bir standart kütüphane tipi yeter, makro değişmez. `derive!(...)` ile `from re"..."` bölümü aynı record'da bulunabilir. Desteklenen bileşen tipleri String / Int / Long / Double / Float / Boolean / Short / Byte skalerleri, enum, `java.time` değeri, `BigDecimal`, `BigInteger`, `UUID`, `URI` ve bunların `T?` biçimidir; liste veya iç içe record derleme hatasıdır (E0062). Bilinmeyen bir işaretleyici E0063'tür.

<!-- en: 57c99ab3eb -->
## Derlemenin Çalıştırdığı Denetimler

Derleyici, `Boolean` döndüren ve `ensures result` bildiren bir `static def`'i betiği her derlediğinde çalıştırır. Belirtim ayrı bir test takımında değil, kodun yanında durur:

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

- **Parametresiz:** metot `true` döndürmelidir.
- **Parametreli:** derleyici örnek değerler üretir ve metot hepsi için `true` döndürmelidir. `roundtrip`, `parse`'ın `format`'ın yazdığını geri okuduğunu denetler.
- **Başarısız bir denetim** derleme hatasıdır (E0113). İleti, başarısız olan değerleri gösterir.
- **Örneği üretilemeyen bir parametre tipi** de E0113'tür, sessizce atlanmaz.

<!-- en: 3ba22ea000 -->
## İşlem Hattı İşleci

`e |> f`, `f(e)`'yi çağırır; `e |> f(a)`, `e`'yi ilk argüman olarak yerleştirir. `|>`'den önceki satır sonu işlem hattını sürdürür:

```onion
file"access.log".lines()
  .map { l -> classify(l) }
  .groupBy { c -> c }
  .mapValues { xs -> xs.size }
  |> println
```

<!-- en: 12f5a57859 -->
## Otomatik CLI

Tipli parametreleri olan üst düzey bir `main`, komut satırı arayüzünün tamamını türetir: zorunlu parametreler konumsaldır, varsayılanı olanlar `--name` bayrağı olur (`Boolean` varsayılanları anahtara dönüşür) ve hata durumunda bir kullanım satırı üretilir:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void {
  var msg = "hello " + name + " x" + count
  if loud { msg = msg.toUpperCase() }
  println(msg)
}
```

```console
$ onion greet.on world --count 5 --loud
HELLO WORLD X5
$ onion greet.on world --count=5 --loud     # --name=value form works too
HELLO WORLD X5
$ onion greet.on --help                      # prints usage and exits 0
usage: greet.on <name> [--count VALUE] [--loud] [--help]
$ onion greet.on
error: missing argument: name
usage: greet.on <name> [--count VALUE] [--loud] [--help]
```

Bayraklar hem `--name value` hem `--name=value` biçimini kabul eder; `--help` (veya `-h`) üretilen kullanımı yazdırıp çıkar. camelCase bir parametre aynı zamanda kebab-case bir bayraktır: `def main(makeSample: Boolean = false)`, `--make-sample` (kullanımda gösterilir) ve `--makeSample`'ı kabul eder.

`List` birden çok değer alır. Varsayılanı yoksa kalan argümanları toplar; varsa yinelenebilen bir seçenek olur:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void {
  println("#{files.size} files, tags #{tags}, depth #{depth}")
}
```

```console
$ onion index.on a.md b.md --tags x --tags y
2 files, tags [x, y], depth 3
```

`main`'in döndürdüğü `Int` çıkış kodudur; böylece kabuk veya CI işi başarısızlığı anlayabilir:

```onion
def main(path: String): Int {
  if !Files::exists(path) {
    System::err.println("no such file: " + path)
    return 1
  }
  println(Files::readLines(path).size)
  return 0
}
```

<!-- en: eccfe8ed0f -->
## Hepsini Bir Araya Getirme

```onion
#!/usr/bin/env onion
record Hit(ip: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"

def main(log: String, minStatus: Int = 500): void {
  Hit::parseAll(file(log).text())
    .filter { h -> h.status() >= minStatus }
    .groupBy { h -> h.path() }
    .mapValues { xs -> xs.size }
    |> println
}
```
