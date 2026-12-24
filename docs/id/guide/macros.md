<!-- en: aa765fafcc -->
# Makro

Makro di Onion adalah **definisi sintaks**. Makro menyatakan seperti apa pemakaiannya, apa tipe setiap bagiannya, dan apa artinya. Anda dapat memakainya tanpa mengetahui hasil ekspansinya.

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

Jalankan dengan `onion main.on`: modul `timing` ditemukan di `timing.on` di sampingnya.

<!-- en: eb071df627 -->
## Membaca definisi

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Bagian | Arti |
|---|---|
| `NAME` | memberi nama sintaks, untuk `import syntax` dan untuk pola lain |
| `[T]` | parameter tipe, ditentukan pada setiap pemakaian |
| `PATTERN` | bentuk persis sebuah pemakaian |
| `RESULT` | tipe sebuah pemakaian |
| `TEMPLATE` | ekspresi yang diwakilinya |

Dalam pola, `name:Kind` adalah variabel dan `"word"` ditulis apa adanya.

| Jenis | Menerima |
|---|---|
| `Expr[T]` | ekspresi bertipe `T`, dievaluasi sekali |
| `Literal[T]` | literal bertipe `T` |
| `Type[T]` | tipe, sebagai `Class[T]`: `make!(User)` |
| `Name` | nama baru, yang diberikan kepada blok oleh `with` |
| `Block[T]` | `{ ... }` dengan nilai bertipe `T` |
| `Loop[T]` | `{ ... }` yang dijalankan templat dalam perulangan: `break` dan `continue` berlaku pada perulangan itu |
| nama sebuah sintaks | hanya bentuk itu: `limit:seconds` menerima `1s`, bukan variabel |

Ada dua bentuk pemakaian:

- **Sebuah ekspresi dan sebuah kata**, seperti `1s` atau `500ms`. Ini ekspresi biasa dan mengikat lebih erat daripada `+`. Keduanya berada pada satu baris.
- **`name!( ... )`**, diikuti sebuah blok jika polanya memilikinya.

<!-- en: 406e154b9b -->
## Blok

Tambahkan sintaks kedua ke `timing.on`. Sintaks ini menjalankan bloknya lagi jika blok itu melempar exception:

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

`return`, `break`, dan `continue` di dalam blok berlaku pada kode **Anda**, bukan pada templat:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` memberi blok sebuah variabel dengan nama yang dipilih pemakainya:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Nama di dalam templat dan nama di tempat pemakaian tidak pernah bentrok, bahkan jika sama.

<!-- en: c685e07f86 -->
## Kesalahan

Pemakaian yang salah adalah kesalahan di tempat Anda menulisnya, sebelum apa pun diekspansi:

| Tertulis | Kesalahan |
|---|---|
| `"3"s` | E0123: diharapkan Expr[Int], tetapi ini Literal[String] |
| `retry!(3 time) { }` | E0123: diharapkan "times", tetapi ini `time` |
| `println(1s)` tanpa impor | E0124, beserta baris yang perlu ditambahkan |

Definisi dapat menambahkan pesannya sendiri. Definisi dengan nama yang sama dicoba dari atas:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` kini menyatakan "Write a unit: 3s or 500ms." (E0127).

<!-- en: a3422decaa -->
## Melihat apa yang ditulis

Templat dapat memilih berdasarkan tipe sintaksis sebuah argumen. Pilihannya dibuat saat kompilasi:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Sebuah case menyebut `Literal[T]`, `Name`, atau sebuah sintaks: `case t: seconds =>`.
- Penjaga `if` membandingkan nilai literal. Ia tidak dapat memanggil fungsi Anda.
- `case _` wajib ada. Cabang berupa `error("...")` menolak pemakaian itu (E0127).

`x.text` adalah teks sumber sebuah argumen:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` gagal dengan "failed: xs.size == 3".

<!-- en: a477da1841 -->
## Mengimpor

- `import syntax { timing.seconds }` membawa satu sintaks, dan `timing.*` membawa semuanya.
- Baris ini ditulis setelah `import { ... }`.
- Modul `a.b` dicari di berkas yang Anda kompilasi, lalu di `a/b.on` atau `b.on` di samping berkas yang mengimpor, lalu di classpath.
- Modul yang sudah dikompilasi membawa sintaksnya, jadi jar atau dependensi proyek bekerja dengan cara yang sama.
- Sintaks tidak dapat dipakai di berkas yang mendefinisikannya.
- Jika dua modul memberikan bentuk yang sama, pemakaiannya adalah kesalahan (E0125). Impor berdasarkan nama didahulukan daripada `.*`.

<!-- en: f8edea6e06 -->
## Aturan untuk definisi

Kompilator memeriksa definisi meskipun tidak ada yang memakainya (E0126, atau kesalahan tipe biasa).

- Kata yang mengakhiri ekspresi adalah satu pengenal. Kata itu tidak boleh berupa akhiran bilangan: `3d` adalah Double.
- Di antara dua variabel ada kata atau koma.
- Templat tidak dapat memakai `return`, `this`, `super`, atau label perulangan.
- Templat menyebut bloknya satu kali. Letakkan dalam perulangan untuk menjalankannya lagi.
- Templat hanya memakai anggota publik, dan tidak memakai kelas `internal`: ia berjalan di dalam modul lain.
- Templat tidak dapat membaca `val` atau `var` tingkat atas di berkasnya. Fungsi tidak masalah.
- `Name` dan `Type` hanya boleh berada di dalam `name!( ... )`.

<!-- en: fd6bff8b87 -->
## Di editor

Language server menampilkan pola saat kursor diarahkan, membawa dari pemakaian ke definisinya, dan melengkapi bentuk yang diimpor beserta kata-katanya. Sintaks itu sendiri tidak dapat diganti namanya di sana.
