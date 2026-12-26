<!-- en: 74473a0611 -->
# Onion untuk Pemrogram Python

Skrip tetap berupa satu berkas dan satu perintah. Bedanya, Onion memeriksa tipe sebelum baris pertama berjalan, dan ia berjalan di atas JVM.

<!-- en: a9be7a5e78 -->
## Program yang sama

```onion
def count(words: List[String]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach w in words {
    result[w] = result.getOrDefault(w, 0) + 1
  }
  return result
}

val text = "the cat and the dog and the bird"
val counts = count(text.split(" ").toList)
foreach (word, n) in counts {
  if n > 1 { println("#{word}: #{n}") }
}
```
```text
the: 3
and: 2
```

Simpan sebagai `count.on` dan jalankan dengan `onion count.on`.

<!-- en: c473e3f83e -->
## Penulisan

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, atau `var x = 1` jika nilainya berubah |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| indentasi | `{ ... }`; indentasinya terserah Anda |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` untuk nilai yang tidak ada | `x ?: default` |
| `a if c else b` | `if c { a } else { b }` |
| `and`, `or`, `not` | `&&`, `\|\|`, `!` |
| `f"{name}: {n}"` | `"#{name}: #{n}"` |
| `[1, 2]`, `{"a": 1}`, `{}` | `[1, 2]`, `["a": 1]`, `[:]` |
| `x in xs`, `x not in xs` | `x in xs`, `x !in xs` |
| `(f(x) for x in xs)`, `itertools.count(1)` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n + 1 }` |
| `[x * 2 for x in xs if x > 1]` | `xs.filter { x -> x > 1 }.map { x -> x * 2 }` |
| `lambda x: x * 2` | `x -> x * 2` |
| `s[1:4]`, `len(s)` | `s[1..<4]`, `s.length` |
| `len(xs)`, `xs.append(1)` | `xs.size`, `xs << 1` |
| `@dataclass class P: x: int` | `record P(x: Int)` |
| `self.x` | `this.x`, atau cukup `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Pekerjaan sehari-hari

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, atau record dengan `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | parameter `main`, lihat di bawah |
| `if __name__ == "__main__":` | tidak perlu |

```onion
def main(path: String, limit: Int = 10, quiet: Boolean = false): void {
  val lines = file(path).lines()
  if !quiet { println("#{lines.size} lines") }
  foreach line in lines.take(limit) { println(line) }
}
```

```console
$ onion head.on notes.txt --limit 1
2 lines
first line
```

Opsi, konversi ke `Int`, dan `--help` berasal dari parameter.

<!-- en: 2de4f2508c -->
## Yang akan mengejutkan Anda

**Bilangan bulat memiliki ukuran.** `Int` berukuran 32 bit dan `Long` 64 bit. Saat melampaui batas, nilainya berputar kembali. `BigInteger` terus membesar, seperti di Python. `7 / 2` adalah `3`.

```onion
import { java.math.BigInteger }

println(7 / 2)
println(7 / 2.0)
println(2147483647 + 1)
println(BigInteger::valueOf(2L).pow(100))
```
```text
3
3.5
-2147483648
1267650600228229401496703205376
```

**Kesalahan tipe menghentikan program sebelum dimulai**, bahkan pada baris yang jarang dijalankan:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` harus diizinkan.** Nilai yang mungkin tidak ada memiliki tipe dengan `?`. Anda menentukan apa yang terjadi saat itu, atau program tidak dapat dikompilasi:

```onion
def find(id: Int): String? = if id == 1 { "ann" } else { null }

println(find(2) ?: "nobody")
val name = find(1)
if name != null { println(name.toUpperCase()) }
```
```text
nobody
ANN
```

**Kondisi adalah `Boolean`.** Tulis `if xs.isEmpty()`, bukan `if xs`.

**Thread berjalan paralel.** Tidak ada kunci global, jadi data bersama perlu ditangani dengan hati-hati. Lihat modul `Concurrent` di [pustaka standar](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Alat Anda

| Yang Anda pakai | Di sini |
|---|---|
| `python` tanpa berkas | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml`, dan `onion.lock` |
| Komentar untuk `uv run` atau `pipx` | `//> using dep "group:name:version"` di awal skrip |
| `venv` | Tidak perlu. Setiap proyek menyebutkan pustakanya sendiri |
| PyPI | [Maven Central](https://central.sonatype.com), dan `onion search` untuk pustaka Onion |
| `pytest` | `onion test`. Lihat [Pengujian](testing.md) |
| `black` | `onion fmt`, yang hanya mengubah spasi |
| `pdb` | Debugger JVM. Lihat [Debugging](debugging.md) |

<!-- en: 9d2d182c91 -->
## Langkah Berikutnya

- [Mulai Cepat](../getting-started/quick-start.md)
- [Penulisan Skrip](scripting.md)
- [Shape](shapes.md) - Membaca JSON dan log menjadi record, beserta setiap kesalahannya
