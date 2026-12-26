<!-- en: 0adba3b5cc -->
# Yapay Zekâ Ajanıyla Onion

Claude Code veya Codex gibi bir yapay zekâ ajanı Onion'ı Java, Scala ve Kotlin'den tahmin eder ve yanlış tahmin eder. `onion mcp` bunun yerine sormasını sağlar: kodu denetler, metotları arar ve kurduğunuz sürümün belgelerini okur.

<!-- en: 8b91556a0a -->
## Kurma

0.170.0'dan yeni bir Onion'ı, sonra ajanınızın eklentisini kurun:

| Ajan | Yapılacak |
|---|---|
| Claude Code | `claude plugin marketplace add onion-lang/onion`, sonra `claude plugin install onion@onion-lang` |
| Codex | `codex plugin marketplace add onion-lang/onion`, sonra `codex plugin add onion@onion-lang` |
| Antigravity | `git clone --depth 1 https://github.com/onion-lang/onion`, sonra `agy plugin install ./onion/plugins/onion` |
| Diğerleri | `onion`'ı `mcp` argümanıyla, standart girdi ve çıktı üzerinden başlatın |

Eklentinin getirdikleri:

| Parça | Yaptığı | Nerede |
|---|---|---|
| Beceri (skill) | Dili tek sayfada, yalnızca ajan Onion yazarken öğretir | Üçünde de |
| MCP sunucusu | Aşağıdaki araçlar | Üçünde de |
| Her düzenlemeden sonra denetim | Projede `onion check` çalıştırır ve hataları ajana verir; ajan sormadan düzeltir | Claude Code, Codex |
| Dil sunucusu | Tanıma gitme, başvuruları bulma | Claude Code |

- **Codex bir kez**, denetime güvenilip güvenilmeyeceğini sorar. Ona `/hooks` ile bakın.
- Hata yoksa **denetim hiçbir şey söylemez**; `.on` dışındaki dosyalar için de hiçbir şey başlatmaz.
- **Eklenti olmadan** `claude mcp add onion -- onion mcp` veya `codex mcp add onion -- onion mcp` yalnızca araçları ekler.

Araçları projede çalışan herkesle paylaşmak için projenin en üst dizinine bir `.mcp.json` commit edin:

```json
{
  "mcpServers": {
    "onion": { "command": "onion", "args": ["mcp"] }
  }
}
```

`onion`, `PATH`'te olmalıdır. Değilse tam yolunu yazın.

<!-- en: 5e963057cd -->
## Ajanın elde ettikleri

| Araç | Yaptığı |
|---|---|
| `check` | Bir kod parçasının, dosyaların veya tüm projenin hataları ve uyarıları. Hiçbir şey çalıştırmaz |
| `run` | Bir kod parçasını, betiği veya projeyi çalıştırır; çıkış kodunu ve çıktıyı döndürür |
| `test` | Projenin testlerini veya verilen addaki testleri çalıştırır |
| `debug` | Çalıştırır ve değişkenleri gösterir: bir istisnada, bir satırda veya bir fonksiyonun her satırında |
| `members` | Bir tipin, örneğin `List[Int]`'in metotları ve imzaları |
| `docs` | Bu belgelerde arar ve yanıt veren kısımları döndürür. Bir sayfa veya onun bir bölümü de olabilir |
| `explain` | Bir hata kodunun anlamı |

- **Göreli yollar**, sunucunun başlatıldığı dizinden başlar.
- **`run`, `test` ve `debug` kodu sizin yetkilerinizle çalıştırır.** Ajanlar normalde onları çağırmadan önce sorar. `onion mcp --read-only` onları dışarıda bırakır.
- **Kendiliğinden dururlar:** 60 saniye sonra veya ajanın verdiği sınırda, en fazla 10 dakikada. Çıktı her akış için 30.000 baytta kesilir.
- **`check`**, projenin veya bir `//> using dep` satırının belirttiği **kütüphaneleri indirebilir**.

<!-- en: 6e2185b66c -->
## Proje için yönergeler

Ajanlar önce `AGENTS.md` veya `CLAUDE.md` gibi bir dosyayı okur. Birkaç satır yeter:

```markdown
This project is written in Onion. Before writing it, load the onion skill, or read
the page tools/ai-agents, section "The language on one page", with the `docs` tool of the onion MCP server.
After each edit run `onion check`. Before you finish run `onion test`.
When a result is wrong, look at the variables with `onion debug` instead of adding println.
```

<!-- en: 4c4c33ec92 -->
## Programın içine bakma

Ajan bir hata ayıklayıcıda tıklayarak ilerleyemez. `debug` bunun yerine tek çağrıda yanıtlar: programı çalıştırır, söylenen yerde değişkenleri not eder ve devam eder.

| Soru | Argümanlar |
|---|---|
| Neden istisna fırlatıyor? | `{"path": "cart.on"}` |
| Buradaki değerler ne? | `{"path": "cart.on", "at": ["7 if sum > 100"]}` |
| Sonucu hangi satır bozuyor? | `{"path": "cart.on", "trace": ["total"]}` |
| Bu test neden başarısız? | `{"tests": ["empty cart"], "at": ["cart.on:7"]}` |
| Nerede takılıyor? | `{"path": "cart.on", "timeoutSeconds": 5}` |

Aynısı komut satırında da vardır: [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: a5489367f7 -->
## Tek sayfada dil

Bu program olduğu gibi çalışır. Java, Scala ve Kotlin'den en çok ayrılan yerleri gösterir.

```onion
import {
  java.time.LocalDate
  java.util.concurrent.ConcurrentHashMap as Table
}

// Values. Types are inferred; `var` can change.
val name: String = "Onion"
var count = 0
val big = 42L
val maybe: String? = System::getenv("HOME")       // `?`: may be null
val home = maybe ?: "/tmp"                        // a default instead of null
val length = maybe?.length()                      // null when maybe is null
println("#{name} has #{count + 1} user in #{home}, #{length}")

// Control flow: no parentheses around the condition. `if` and `match` are also expressions.
val size = if big > 10L { "large" } else if big > 5L { "medium" } else { "small" }
foreach i in 1..3 { count += i }
for var i: Int = 0; i < 3; i++ { if i == 1 { continue } }
while count > 0 { count -= 1 }

// Collections. A List and a Map read and write with [].
val xs = [3, 1, 2]
val ages = ["ann": 31, "bob": 25]
val none: Map[String, Int] = [:]
println(xs[0] + xs.size)
println(xs.map { x -> x * 2 }.filter { x -> x > 2 }.sorted())
foreach (person, age) in ages { println(person + " " + age) }
val table = new Table[String, Int]()

// Functions. The last expression is returned only from an expression body and a lambda.
def add(a: Int, b: Int = 1): Int = a + b
def sign(n: Int): String {
  if n < 0 { return "-" }
  return "+"
}
val twice: Int -> Int = x -> x * 2
println(add(b = 5, a = twice(2)) + sign(-1))

// Types. A member section starts with `public:` or `private:`; before it, members are private.
interface Greeter { def greet(who: String): String }
class Polite(val prefix: String) conforms Greeter {
  var used: Int = 0
public:
  def greet(who: String): String {
    used += 1
    return prefix + ", " + who
  }
  static def standard(): Polite = new Polite("Hello")
}
println(Polite::standard().greet("Ann"))

// Records have accessor methods. An enum with `case`s is a closed set of records.
record Point(x: Int, y: Int)
println(new Point(1, 2).copy(y = 9).y())
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
}
def area(s: Shape): Double = s match {
  case Circle(r) => 3.14 * r * r
  case q: Square => q.side() * q.side()
}
def word(n: Int): String = n match {
  case 1 | 2 => "few"
  case _ => "many"
}
def kind(v: Object?): String = v match {
  case s: String if s.isEmpty() => "empty"
  case s: String => s
  case _ => "other"
}
println(area(new Circle(1.0)) + kind("text") + word(2))

// Errors.
try {
  println(Integer::parseInt("x"))
} catch e: NumberFormatException {
  println("not a number: " + e.getMessage())
} finally { println(LocalDate::of(2026, 1, 2)) }

// JSON, read into a typed value.
record User(name: String, tags: List[String]) { shape doc = json }
User::doc().parse("{\"name\": \"ann\", \"tags\": [\"a\"]}") match {
  case ok: Outcome.Ok => println(ok.value().name())
  case bad: Outcome.Bad => println(bad.defects())
}

// Files. The other modules are listed in reference/stdlib.
if Files::exists("data.csv") { println(file"data.csv".csvRows()) }
```

<!-- en: 24b4f64f7a -->
### Sık yapılan hatalar

| Yanlış | Onion |
|---|---|
| `if (x > 0) { }`, `switch`, `x ? a : b` | `if x > 0 { }`, `x match { case ... => ... }`, `if x { a } else { b }` |
| `List<String>`, `int`, `String \| null` | `List[String]`, `Int`, `String?` |
| `Files.readText(p)`, `System.out` | `Files::readText(p)`, `System::out` |
| `(String) x`, `x as String.length()` | `(x as String).length()` |
| lambda içinde `x => x * 2` | `x -> x * 2`; `=>` ise `case`'e aittir |
| `list.stream().map(f).collect(...)` | `list.map(f)` |
| `"$name"`, `"${name}"` | `"#{name}"` |
| `class A : B`, `implements I` | `class A extends B conforms I` |
| kurucu olarak `A(int x) { }` | `def this(x: Int) { }` |
| record üzerinde `point.x` | `point.x()` |
| `x ?? y` | `x ?: y` |
| `import java.util.*;` | `import { java.util.* }` |

<!-- en: e5c5a1cc5b -->
## Başka bir ajandan denetleme

`onion check --hook`, ajanın az önce ne yaptığını standart girdiden JSON olarak okur ve adı geçen `.on` dosyalarını denetler. Hata varsa onları standart hataya yazar ve `2` ile çıkar.

| Ajan | Okuduğu olay |
|---|---|
| Claude Code | `{"tool_input": {"file_path": "/work/cart.on"}}` |
| Codex | `{"cwd": "/work", "tool_input": {"command": "*** Update File: cart.on ..."}}` |

<!-- en: e0d1c58e29 -->
## MCP olmadan

Aynı yanıtlar komut satırından da gelir: `--format json` ile [`onion check`](project-cli.md#onion-check), [`onion explain`](project-cli.md#onion-explain) ve [`onion debug`](../guide/debugging.md#see-the-variables-without-stepping).
