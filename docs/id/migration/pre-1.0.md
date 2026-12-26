<!-- en: 1f23c807b4 -->
# Migrasi ke 1.0

Onion merapikan sintaks dan pustakanya sebelum 1.0, selagi merusak beberapa program masih murah. Halaman ini mencantumkan setiap perubahan seperti itu dan apa yang harus ditulis sebagai gantinya.

Setelah 1.0, Onion memegang sebuah janji: program yang dapat dikompilasi di 1.x tetap dapat dikompilasi, dengan arti yang sama, di rilis 1.x berikutnya.

<!-- en: bb325f2331 -->
## Cara memperbarui

1. Jalankan `onion migrate src/ tests/`. Perintah ini melakukan suntingan di [tabel pertama](#what-onion-migrate-rewrites).
2. Kompilasikan. Sebagian besar perubahan lain adalah kesalahan yang memberi tahu apa yang harus ditulis. Tabel di bawah mencantumkannya menurut topik.
3. Baca [Perubahan tanpa kesalahan](#changes-without-an-error). Kompilator tidak menunjukkan yang ini.
4. Kompilasikan ulang berkas kelas lama. Berkas yang memanggil metode pustaka yang sudah dihapus atau diubah akan gagal saat dijalankan.

<!-- en: d3f715da7d -->
## Yang ditulis ulang oleh `onion migrate`

| Sebelumnya | Sekarang |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, untuk membandingkan dengan variabel | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, yang ujungnya tidak termasuk |

- Perintah ini juga menulis ulang kode di dalam `#{...}`, dan membiarkan komentar serta teks biasa.
- Tempat yang tidak dapat diputuskan dibiarkan apa adanya, dan perintah menyebutkan barisnya.
- `yield` sekarang kata yang dicadangkan. Panggil metode Java dengan ``Thread::`yield`()``.
- Dengan tangan: `--law-seed` dan `--law-samples` sekarang `--contract-seed` dan `--contract-samples`, dan `--no-check-laws` menjadi `--contracts off`.

<!-- en: ab70ec31e2 -->
## Angka

| Sebelumnya | Sekarang | Tulislah |
|---|---|---|
| `1 - 2147483648` | di luar rentang; dulu nilainya berputar | `1 - 2147483648L` |
| `-2147483648 as Long` | di luar rentang, karena `as` mengikat lebih kuat daripada `-` | `-2147483648L` |
| `val m: Byte = 255B` | di luar rentang | `0b11111111B` |
| `val p: Short = 40000S` | di luar rentang | `val p: Int = 40000` |
| `val n: Byte = -b`, dengan `b` bertipe `Byte` | E0000: `-b` adalah `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Sebelumnya | Sekarang | Tulislah |
|---|---|---|
| `xs.add(null)`, dengan `xs: List[Int]` | E0000 | `List[Int?]` sebagai tipe |
| `["a", null][0].length()` | E0070: daftarnya adalah `List[String?]` | `?.length()` |
| `total([1, null])`, dengan `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` yang tidak diisi konstruktor mana pun | E0130 | `var name: String = ""`, atau `String?` |

- `first`, `last`, `head`, `maxBy`, dan `minBy` milik daftar juga dapat memberikan null. Jika nilainya pasti ada, tulis `xs[0]` atau tambahkan `!!`.
- `db.queryValue` adalah `Object?`. Panggilan lain seperti itu ada di [panduan keamanan null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Tipe yang ditentukan lebih tepat

| Sebelumnya | Sekarang | Tulislah |
|---|---|---|
| `val adj = [[1, 2], []]`, lalu `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, dipakai sebagai `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, dipakai sebagai `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, lalu sebuah `TreeSet` di `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, dengan `other` berupa `Option[String]` | E0000 pada cabang itu | satu tipe di kedua cabang |
| `val r: P[Object, Int] = p.copy(y = 3)`, dengan `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` di kelas generik, dengan `t: T` dan `u: U` | E0000 | `t = (u as T)`, jika memang benar `T` |
| `get().toString()` di dalam `class Mid[U] extends Box[U]` | E0057: `U` mungkin null | `get()?.toString()` |
| `val l = [t.due()]` setelah `if t.due() != null`, dipakai sebagai `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` di dalam `case k =>` setelah `case null =>`, dipakai sebagai `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, dengan nilai lain di dalam `W` | E0129, atau E0042 pada tipe sealed | sebuah kasus untuk sisanya, atau `case _ =>` |

<!-- en: e365a04b9a -->
## Kelas, record, dan enum

| Sebelumnya | Sekarang | Tulislah |
|---|---|---|
| `override def dec(k: Int?)` atas `dec(k: Int)` | E0068 | tipe parameter yang sama dengan kelas dasarnya |
| `def n(x: Int)` untuk `n(x: JInteger)` yang abstrak | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: nilai bawaan diperiksa | nilai bawaan dengan tipe yang benar |
| `new A(9)` atau `a.f(b = 3, a = 7)` pada anggota `protected` | E0013, sama seperti ketika semua argumen diberikan | anggota itu di bawah `public:` |
| `record R(hashCode: Long)`, juga `toString` dan `getClass` | E0010 | nama lain |
| `def toString(): String?` di dalam record | E0000, atau E0104 untuk `Int` | `def toString(): String` |
| `val unit: Int = 1` di enum yang punya kasus `case` | E0121; dulu diabaikan | `static def unit(): Int = 1` |
| dua `instance Show[Int]` dalam satu program, di modul mana pun | E0097 | salah satu saja |
| `internal def helper()` di tingkat teratas, dipanggil dari modul lain | E0005 atau E0013 | tanpa `internal` |

<!-- en: 797ea3ae40 -->
## Panggilan yang cocok dengan beberapa metode

Sebuah panggilan sekarang bisa menjadi E0006, karena lebih banyak overload dipertimbangkan, seperti di Java. Nyatakan mana yang Anda maksud.

| Sebelumnya | Sekarang | Tulislah |
|---|---|---|
| `g("a")`, dengan adanya `g(c: CharSequence)` dan `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, dengan adanya `f(n: Long)` dan dua `f(n: Int, ...)` yang punya nilai bawaan | E0006 | `f(1L)` |
| `f(x = 1)`, dengan adanya `f(x: Int)` dan `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, dengan overload untuk `Supplier` dan untuk `Callable` | E0006 | nilai bertipe: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | nama parameter yang sebenarnya |
| `val n: List[String[]] = JList::of(sa)`, dengan `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Kontrak dan tool

| Sebelumnya | Sekarang | Tulislah |
|---|---|---|
| `c.t = 5`, ketika `invariant` atau `history` dari kelasnya menyebut `t` | E0110 | metode atau konstruktor kelas itu |
| `old(n)` di dalam lambda milik `ensures` atau `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| `tool` yang kode panggilannya punya efek yang tidak tercantum di `requires` | E0077 | kapabilitas yang disebut kesalahan itu |
| `tool` yang mencantumkan kapabilitas yang tidak dipakai | E0078 | `requires` tanpa kapabilitas itu |

Sebuah `tool` sekarang juga menghitung metode yang menimpa, inisialisasi statis, dan `close()` dari `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Pustaka

| Sebelumnya | Sekarang |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `pair[0]`, `pair[1]` dari sebuah `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` yang dipakai sebagai `Double` | `(xs.sum() as Double)` |
| `sum` dari `List[Short]` atau `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps`, dan `Sets` sudah tidak ada: menyebutnya adalah E0003. Memanggil metode pada `null` melempar exception, sedangkan kelas-kelas ini dulu membacanya sebagai koleksi kosong.
- **Dari Java:** baca `Http.Response` dengan `status()`, `body()`, dan `headers()`; field-nya privat. `Result.Ok` dan record lain dari pustaka adalah kelas biasa, jadi gunakan `value()` sebagai ganti pola record.

<!-- en: 85d398deea -->
## Perubahan tanpa kesalahan

Program-program ini masih dapat dikompilasi dan sekarang mungkin melakukan hal lain. Carilah dalam kode Anda.

| Program | Sebelumnya | Sekarang | Untuk hasil lama |
|---|---|---|---|
| `0x1B`: `B` adalah digit heksadesimal | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, karena bilangan bulat dibagi | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: ujung yang kosong dipertahankan | `Regex::split(s, ",", 0)`, atau `Strings::lines(s)` untuk baris |
| `xs.take(2)`, `xs.map(f)`, dan sejenisnya | sebagian tidak dapat diubah, atau `xs` itu sendiri | selalu daftar baru yang dapat Anda ubah | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, lalu `p as List` | sebuah daftar | `ClassCastException` | `p as Pair` |
| `f("a")`, dengan adanya `f(o: Object)` dan `f[T](c: Comparable[T])` | yang pertama | yang kedua | `f("a" as Object)` |
| `pick()` di atas `pick()` dan `pick(n: Int = 1)` | yang pertama | yang kedua, sama seperti di bawahnya | nama lain untuk salah satunya |
| `JList::of(sa).size()`, dengan tiga string di `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` di samping `dec(k: Int)` yang diwarisi | penimpaan | overload (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` di dalam `class C(n: Int) extends P(n + 1)`, dengan `P` punya field `n` | field itu | parameter itu | `this.n` |
| fungsi lokal yang memanggil fungsi lokal sesudahnya yang bernama sama dengan fungsi luar | fungsi luar | fungsi lokal | nama lain untuk fungsi lokal itu |
| `Server` setelah `import { geo.* }`, dengan modul `geo` punya `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | kode keluar 0 | kode keluar 1 | `void` sebagai tipe kembalian |
| `name = "Alice"` di berkas `config` | tanda kutipnya dipertahankan | `Alice` | `name = "\"Alice\""` |
| dokumen `json`, `yaml`, atau `config` tanpa kunci yang komponennya punya nilai bawaan | sebuah cacat, atau `null` | nilai bawaan | komponen tanpa nilai bawaan |
| `opts.intOption("count", 3)` untuk `--count abc` | 3 | `IllegalArgumentException` | `catch` yang memberikan 3 |
| blok `db.transaction` yang mengembalikan `Result.Err` | pembaruannya dipertahankan | semuanya dibatalkan | pembaruan di luar transaksi |
| isi permintaan di atas 10 MiB yang dikirim ke `Server` | dibaca | ditolak dengan 413 | `server.maxBodySize(...)` |
| `:id` di path yang diberikan ke `server.handle` | hanya dirinya sendiri | segmen apa pun | path tanpa `:` |
