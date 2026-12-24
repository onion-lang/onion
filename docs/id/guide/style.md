<!-- en: 58be0c6754 -->
# Panduan Gaya

Cara menulis Onion yang langsung terbaca oleh orang lain. `onion fmt` mengurus spasinya. Sisanya ada di sini.

<!-- en: da5e860cd5 -->
## Nama

| Apa | Bagaimana | Contoh |
|---|---|---|
| Kelas, record, antarmuka, enum, trait | `UpperCamelCase`, kata benda | `OrderStore` |
| Fungsi, metode, variabel, parameter | `lowerCamelCase` | `findOrder`, `lineCount` |
| Konstanta (`static val`), konstanta enum | `UPPER_CASE` | `MAX_RETRIES` |
| Parameter tipe | satu huruf kapital | `T`, `K`, `V` |
| Modul | huruf kecil, dengan titik | `shop.orders` |
| Berkas | huruf kecil; sesuai isinya, bukan satu berkas per kelas | `orders.on` |
| Berkas pengujian | nama yang sama dengan `_test` | `orders_test.on` |

- Fungsi yang menjawab ya atau tidak terbaca seperti pertanyaan: `isEmpty`, `hasNext`.
- Dalam pola, huruf kecil membuat nama baru dan huruf kapital membandingkan. Jadi patuhi aturan ini, atau `case limit =>` tidak akan melakukan apa yang tampak darinya.

<!-- en: 26de7d6002 -->
## Tata letak

- Indentasi 2 spasi. Batasi baris sampai 120 karakter.
- Hilangkan titik koma.
- Letakkan `public:` dan `private:` sejajar dengan kelasnya. Anggota sebelum bagian pertama bersifat privat.
- Tulis satu ekspresi pendek setelah `=`. Gunakan kurung kurawal untuk yang lebih panjang.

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
## Pilih bentuk yang sederhana

| Situasi | Tulis |
|---|---|
| Nilai yang tidak berubah | `val`. Gunakan `var` hanya jika Anda mengisinya lagi |
| Tipenya jelas dari sisi kanan | `val name = "ann"`, tanpa tipe |
| Fungsi publik | Tipe parameter dan tipe kembaliannya, selalu |
| Data | `record`, bukan kelas dengan field |
| Salah satu dari beberapa jenis | `sealed interface` atau `enum` dengan `case`, dan `match` |
| Mengubah list menjadi list lain | `map`, `filter`, `fold` |
| Melakukan sesuatu untuk setiap elemen | `foreach` |
| Pembantu yang tidak memerlukan keadaan | Fungsi tingkat atas, bukan kelas berisi metode `static` |
| Teks yang memuat nilai | `"#{name}: #{count}"`, bukan `+` |

<!-- en: 7fff87fb20 -->
## Nilai yang tidak ada dan kesalahan

| Situasi | Tulis |
|---|---|
| Nilai mungkin tidak ada, dan pemanggil tahu sebabnya | Kembalikan `T?` |
| Pemanggil harus tahu apa yang salah | Kembalikan `Result[T, E]` |
| Membaca sesuatu dari luar | Shape, yang mengembalikan `Outcome` dengan semua alasannya |
| Programnya sendiri salah, atau tidak dapat dilanjutkan | `throw` |

- Gunakan `!!` hanya jika Anda dapat menjelaskan mengapa nilainya ada. Biasanya `?:`, `?.`, atau `if x != null` lebih baik.
- Tangkap exception yang dapat Anda tangani. `catch e: Exception` tempatnya di tepi program, di mana exception itu dicatat ke log.
- Jangan pernah membiarkan `catch` kosong.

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
## Proyek

- **Awali setiap berkas dengan `module`** begitu proyek memiliki lebih dari beberapa berkas. Dengan begitu dua berkas dengan kelas bernama sama tidak bertabrakan.
- **Bagi menurut pokok bahasan:** `shop.orders`, `shop.billing`. Bukan menurut jenis, seperti `models` dan `utils`.
- **Berikan apa yang diperlukan kelas** ke konstruktornya: basis data, jam. Pengujian lalu dapat [menggantinya](testing.md#replace-what-a-test-cannot-use).
- **Jaga `src/main.on` tetap pendek.** Ia membaca pengaturan, merangkai bagian-bagiannya, dan menjalankannya.
- **`internal`** menyembunyikan anggota atau kelas dari modul lain.

<!-- en: 06d4d2e255 -->
## Komentar

- Katakan mengapa, bukan apa. Kodenya sudah mengatakan apa.
- `/** ... */` di depan kelas atau fungsi publik adalah dokumentasinya. `onion doc` dan editor menampilkannya. Kalimat pertamanya harus dapat berdiri sendiri.

<!-- en: 9a5adedeaa -->
## Biarkan alat yang memeriksa

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Perbaiki peringatan alih-alih menyembunyikannya. Jika peringatannya keliru, matikan hanya jenis itu dengan `--Wno` dan kodenya.

<!-- en: 7cbbafe8aa -->
## Langkah Berikutnya

- [Pengujian](testing.md)
- [Keamanan Null](null-safety.md)
- [Kelas dan Objek](classes-and-objects.md)
