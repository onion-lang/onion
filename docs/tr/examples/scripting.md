<!-- en: 30948890a4 -->
# Betik Yazma ve CLI Örnekleri

Onion, komut satırı betikleri ve küçük otomasyon işleri için uygundur. Bu sayfa argüman ayrıştırma, süreç çalıştırma ve dosya G/Ç için pratik kalıpları gösterir.

<!-- en: cc857aecb2 -->
## Komut Satırı Argümanlarını Ayrıştırma

Bayrakları, seçenekleri ve konumsal argümanları ayrıştırmak için `Args` modülünü kullanın.

```onion
val parsed = Args::parse(args)

val name: String = parsed.option("name", "World")
val count: Int = parsed.intOption("count", 1)
val verbose: Boolean = parsed.flag("verbose")
val rest: List[String] = parsed.positional()

if verbose {
  println("name=" + name + " count=" + count)
}

for var i: Int = 0; i < count; i = i + 1 {
  println("Hello, " + name + "!")
}
```

Şöyle çalıştırın:

```bash
onion greet.on --name Alice --count 3 --verbose
```

<!-- en: 251f0aaa47 -->
## Dosya Okuma ve Yazma

`file"..."` kaynak sabitlerini, dinamik yollar için `file(...)` fonksiyonunu kullanın.

```onion
val content: String = file("input.txt").text()
println("Read " + content.length() + " characters")

file("output.txt").write("Hello from Onion\n")
```

CSV dosyaları da desteklenir:

```onion
val rows: List[Map[String, String]] = file("data.csv").csvRows()
foreach row: Object in rows {
  val m = row as Map
  println("name=" + m.get("name") + " age=" + m.get("age"))
}
```

<!-- en: d7aed3cb24 -->
## Kabuk Komutlarını Çalıştırma

`Proc` modülü, dış programları çalıştırıp çıktılarını almayı kolaylaştırır.

```onion
val result = Proc::capture("git", "status")
if result.succeeded() {
  println(result.stdout())
} else {
  println("failed: " + result.stderr())
}
```

İşlem hatlarını kabuk üzerinden de çalıştırabilirsiniz:

```onion
val sorted = Proc::capture("sh", "-c", "cat words.txt | sort | uniq -c")
println(sorted.stdout())
```

<!-- en: 223a3c8ce8 -->
## Daha Temiz Betikler için Statik İçe Aktarma

Sınıf adını yinelememek için statik metotları tek tek içe aktarın:

```onion
import { java.lang.Math::max; java.lang.Math::min; }

println(max(10, 20))
println(min(10, 20))
```

Bir sınıfın tüm statik üyelerini de içe aktarabilirsiniz:

```onion
import { java.lang.Math }

println(max(10, 20))
println(Math::PI)
```

<!-- en: 6c7c37b0c4 -->
## Eksiksiz Örnek: CLI ve Yapılandırma Dosyası

**`ConfigApp.on`**, argüman ayrıştırmayı bir YAML yapılandırma dosyasıyla birleştirir.

```onion
record ServerConfig(host: String, port: Int, debug: Boolean) derive!(Yaml)

def defaultConfig(): ServerConfig {
  return new ServerConfig("localhost", 8080, false)
}

val parsed = Args::parse(args)
val configPath: String = parsed.option("config", "")
val portOverride: Int = parsed.intOption("port", -1)
val debugFlag: Boolean = parsed.flag("debug")

val base: ServerConfig =
  if configPath.length() > 0 {
    val loaded = ServerConfig::fromYaml(file(configPath).text())
    if loaded != null { loaded } else { defaultConfig() }
  } else {
    defaultConfig()
  }

val port = if portOverride >= 0 { portOverride } else { base.port() }
val debug = if debugFlag { true } else { base.debug() }

println("host=" + base.host())
println("port=" + port)
println("debug=" + debug)
```

Şöyle çalıştırın:

```bash
onion ConfigApp.on --config server.yaml --port 9000 --debug
```

<!-- en: 6b3779d669 -->
## Süreç Hattı Örneği

**`ShellPipeline.on`**; `wc`, `sort` ve `head`'i bir işlem hattı olarak çalıştırır.

```onion
val inputPath = "words.txt"

val countResult = Proc::capture("wc", "-l", inputPath)
println("wc exit=" + countResult.status() + " out=" + countResult.stdout().trim())

val pipelineResult = Proc::capture("sh", "-c", "sort " + inputPath + " | head -n 3")
println(pipelineResult.stdout())
```

<!-- en: b5a512c21c -->
## Uzantı Metotlarıyla Birim Dönüştürücü

**`UnitConverter.on`**, `Double`'a birim dönüşümleri eklemek için uzantı metotlarını kullanır.

```onion
extension Double {
  def celsiusToFahrenheit(): Double {
    return this * 9.0 / 5.0 + 32.0
  }
  def kilometersToMiles(): Double {
    return this * 0.621371
  }
  def rounded(decimals: Int): Double {
    val factor = Math::pow(10.0, decimals as Double)
    return (Math::round(this * factor) as Double) / factor
  }
}

val celsius = 25.0
println(celsius + "C = " + celsius.celsiusToFahrenheit().rounded(2) + "F")
```

<!-- en: 841fe08d68 -->
## Günlük okuma ve okunamayan satırları bildirme

`parseAll`, bozuk bir satırı iz bırakmadan atar. Shape ise satır başına bir `Outcome` döndürür; böylece hem satırlar hem de kalanların neden başarısız olduğu, satır numaralarıyla elinizdedir.

**`LogLines.on`**

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

def main(): void {
  val log = "10.0.0.1 GET /a 200\nbroken line\n10.0.0.2 GET /b 404"
  val each = Access::common().eachLine(log, Origin::atLine("access.log", 1))

  val rows = Outcome::values(each)
  val bad = Outcome::defects(each)

  println(rows.size + " read, " + bad.size + " not read")
  foreach d: Defect in bad {
    println("  line " + d.origin().line() + ": " + d.expected())
  }

  val first = rows[0] as Access
  println(Access::common().print(first))
}
```

<!-- en: 722b67310f -->
## Yapılandırmayı bozmadan düzenleme

**ConfigEdit.on**

```onion
record Server(host: String, port: Int, debug: Boolean) {
  shape cfg = config
}

tool setport(path: String, port: Int): Int
  requires { read(path), write(path), console }
{
  val read = file(path).readLossless(Server::cfg())
  if read.isBad() { return 1 }
  val out = read.get().edit { v -> v.copy(port = port) }.render()
  Files::writeText(path, out)
  IO::println("port -> " + port)
  return 0
}
```

Yorumlar, boş satırlar, anahtar sırası, boşluklar ve bilinmeyen anahtarların hepsi korunur; `diff` tek satır gösterir. `--plan`, bir şey olmadan önce okumayı ve yazmayı gösterir.

<!-- en: 33ccf282a7 -->
## Sonraki Adımlar

- [JSON ve HTTP Örnekleri](json-http.md) - Ağ ve veri biçimleriyle betik yazma
- [Hata Yönetimi Örnekleri](error-handling.md) - Girdileri doğrulama ve başarısızlıkları ele alma
- [Araçlar: Betik Çalıştırıcı](../tools/script-runner.md) - Betikleri doğrudan çalıştırma
