<!-- en: cb639ffce9 -->
# Penjalan Skrip (onion)

Perintah `onion` mengompilasi dan menjalankan berkas sumber Onion langsung di memori, tanpa membuat berkas `.class`.

<!-- en: 8129b272ec -->
## Penggunaan

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Opsi

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Menetapkan classpath untuk kompilasi dan eksekusi.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Menentukan pengodean karakter berkas sumber. Bawaannya UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Membatasi jumlah kesalahan kompilasi yang dilaporkan.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Menentukan kelas yang diperluas oleh kelas hasil sintesis untuk skrip tingkat atas. Hanya bermakna jika kode sumber tidak memiliki deklarasi kelas eksplisit.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Menampilkan waktu setiap fase kompilasi (penguraian, penulisan ulang, pemeriksaan tipe, pembuatan kode) sebelum skrip berjalan.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Mencetak AST hasil penguraian ke stderr sebelum menjalankan skrip.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Mencetak ringkasan AST bertipe (kelas, field, metode) ke stderr sebelum menjalankan skrip.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Mengeluarkan profil kompilasi sebelum skrip dijalankan.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Memilih keluaran profil berupa teks atau JSON.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Menulis profil kompilasi ke `stderr`, `stdout`, atau sebuah path berkas.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Mengendalikan pelaporan peringatan. `error` memperlakukan peringatan sebagai kesalahan kompilasi.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Menonaktifkan kategori peringatan tertentu berdasarkan kode atau nama.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Mengendalikan cara predikat berparameter (`static def` yang menyatakan `ensures result`) diambil sampelnya. Sampel yang gagal melaporkan pengaturan yang menghasilkannya, sehingga eksekusinya dapat diulang persis; menaikkan jumlah sampel memperluas pencarian.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Menerima klausa kontrak (`requires` dan `ensures` pada metode, `invariant` dan `history` di dalam kelas) dan memeriksanya secara statis. Ini fitur pratinjau (RFC #2557). Bawaannya `check`. Dengan `--contracts off`, sebuah klausa adalah kesalahan yang menyebutkan flag ini, sehingga kontrak tidak pernah diabaikan diam-diam.

`check` memeriksa tipe klausa dan menjalankan pemeriksaan statis. **Tidak ada yang dipaksakan saat program berjalan.** `runtime` melakukan hal yang sama dan juga mempertahankan penjaga untuk setiap klausa `requires`: jika ada yang salah, metode melempar `onion.ContractViolation` (sebuah `AssertionError`) sebelum isinya berjalan, dengan klausa dan metodenya di dalam pesan. Penjaga untuk `ensures`, `invariant`, dan `history` belum dibuat. `verify` (pembuktian) adalah nama yang dicadangkan: baris perintah menolaknya sampai ia benar-benar memeriksa sesuatu.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Mencetak himpunan efek hasil inferensi setiap metode yang dikompilasi (`read write net exec env clock rand console unknown`; kosong berarti murni) ke stderr.

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Mencetak jejak JVM mentah untuk kesalahan runtime yang tidak ditangkap, alih-alih laporan diagnostik yang sudah ditata.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Menjalankan skrip, lalu menjalankannya kembali secara otomatis setiap kali berkasnya berubah. Kesalahan kompilasi dan exception runtime dicetak tanpa menghentikan pemantauan; tekan Ctrl-C untuk berhenti.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Dependensi (`//> using dep`)

Skrip mendeklarasikan pustaka Maven yang diperlukannya di bagian kepalanya sendiri, dengan sintaks scala-cli, alih-alih mengambilnya dari `-classpath`:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Pustaka yang tidak ada di Maven Central memerlukan repositorinya juga:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` menerima satu atau lebih koordinat `"group:artifact:version"`, dan `using repository` satu atau lebih URL absolut `http`, `https`, atau `file`. Nilai boleh diapit tanda kutip atau tidak, dan `// comment` di akhir diperbolehkan. Bentuk jamak `deps` dan `repositories` juga diterima.
- Repositori dicari **sebelum** Maven Central, sesuai urutan penulisan, persis seperti `[[repositories]]` pada proyek. Resolusinya menggunakan resolver Apache Ivy yang sama dengan proyek.
- Jar hasil resolusi, termasuk yang transitif, ada di classpath untuk kompilasi maupun eksekusi, termasuk dengan `--effects`, `--plan`/`--help` milik tool, `--watch`, dan `ONION_DAEMON=1` (daemon mengompilasi dengan jar yang sama).
- Direktif hanya dibaca dari **blok komentar pembuka**: baris `#!` opsional, lalu baris kosong dan komentar, sebelum kode apa pun. Baris `//>` di sana harus berupa direktif yang benar bentuknya, dan baris `//> using` setelah kode adalah kesalahan, bukan komentar yang diabaikan. Direktif yang salah bentuk menyebutkan skrip, baris, dan kolomnya, serta menghentikan eksekusi sebelum kompilasi.
- Versi harus pasti: rentang (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE`, atau `1.+` ditolak, begitu pula modul yang sama dengan dua versi. Ini aturan yang diterapkan `[dependencies]` di `onion.toml`, dari kode yang sama, sehingga koordinat yang diterima proyek juga diterima skrip. Bentuk `group::artifact` dari Scala tidak didukung; tulis nama artifact lengkapnya.
- Kemajuan unduhan dicetak ke stderr.
- `onionc` membaca direktif yang sama dari berkas yang dikompilasinya, melalui parser dan cache yang sama (lihat [kompilator](compiler.md)), dan `onionc --print-classpath` mencetak classpath hasil resolusinya.
- Server bahasa juga membacanya: skrip mandiri divalidasi terhadap jar hasil resolusi direktifnya (lihat [server bahasa](language-server.md)).

**Skrip tidak memiliki berkas kunci.** Direktif menetapkan setiap dependensi langsung, tetapi versi transitif bergantung pada pilihan resolusi saat itu, sehingga dua mesin dapat menjalankan skrip yang sama dengan jar transitif yang berbeda. Jika hal itu penting, jadikan [proyek](project-cli.md): `[dependencies]` di `onion.toml` ditambah `onion.lock` yang di-commit.

Agar resolusi dependensi tidak diulang, Onion menyimpan classpath di cache untuk setiap himpunan direktif (hash dari dependensi yang diurutkan dan repositori sesuai urutannya) di `script-deps/` di bawah direktori cache Onion, dan menggunakannya kembali selama semua jar yang tercantum masih ada. Direktori cache adalah `$ONION_CACHE_DIR` (atau `-Donion.cache.dir`) jika diatur, jika tidak `%LOCALAPPDATA%\onion\cache` di Windows, `~/Library/Caches/onion` di macOS, dan `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) di tempat lain. Menghapusnya selalu aman; eksekusi berikutnya melakukan resolusi dari awal.

<!-- en: 634634929b -->
## Argumen Program

Argumen setelah berkas sumber diteruskan ke program Anda:

```bash
onion MyScript.on arg1 arg2 arg3
```

Akses argumen itu di dalam kode:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Titik Masuk

Penjalan skrip menentukan titik masuk secara otomatis:

<!-- en: 0fee08590f -->
### 1. Metode main Eksplisit

Jika sebuah kelas memiliki metode `main`, metode itulah titik masuknya:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Kelas Pertama dengan main

Jika beberapa kelas memiliki metode `main`, yang pertama digunakan:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Deklarasi dan Ekspresi Tingkat Atas

Jika tidak ada metode `main` eksplisit, deklarasi atau ekspresi tingkat atas yang pertama menjadi titik masuk:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Contoh

<!-- en: 7625fa73c2 -->
### Skrip Sederhana

**hello.on:**
```onion
println("Hello, World!")
```

Jalankan:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Dengan Argumen

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Jalankan:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Perhitungan Cepat

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Jalankan:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Pemrosesan Berkas

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Jalankan:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Kompilasi di Memori

Perintah `onion`:

1. Mengompilasi berkas sumber menjadi bytecode
2. Memuat kelas ke memori
3. Menjalankan titik masuk
4. Tidak membuat berkas `.class`

Ini ideal untuk:
- Skrip singkat
- Menguji cuplikan kode
- Tugas otomatisasi
- Program sekali pakai

<!-- en: 18d4e59b02 -->
### Eksekusi kedua tidak mengompilasi

`onion` menyimpan kelas hasil kompilasi skrip di `scripts/` di bawah [direktori cache Onion](#dependencies-using-dep). Skrip yang tidak berubah dimulai dari sana, dalam sekitar separuh waktu.

- Skrip dikompilasi lagi jika teksnya, opsinya, Onion, JDK, atau jar maupun berkas kelas yang digunakannya berubah.
- Peringatan dicetak pada setiap eksekusi, dikompilasi atau tidak.
- Kontrak, seperti `static def` yang menyatakan `ensures result`, diperiksa saat skrip dikompilasi, jadi tidak pada eksekusi yang menggunakan kembali kelasnya.
- `--verbose` dan opsi yang mencetak sesuatu tentang kompilasi selalu mengompilasi.
- `ONION_SCRIPT_CACHE=off` menonaktifkannya. Menghapus direktorinya selalu aman.

<!-- en: 607dcb0e59 -->
## Beberapa Berkas Sumber

`onion` menjalankan satu berkas; yang mengikutinya diteruskan ke program. Kompilasi berkas lainnya lebih dulu, dan taruh kelasnya di classpath:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Jika lebih dari beberapa berkas, buatlah [proyek](project-cli.md): `onion run` mengompilasi semuanya bersama-sama.

<!-- en: 660ef21289 -->
## Penanganan Kesalahan

<!-- en: 1e391359c0 -->
### Kesalahan Kompilasi

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Kesalahan Runtime

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) menjalankan skrip dan menampilkan variabel di tempat kegagalannya.

<!-- en: 7ef9265f9f -->
## Debugging dengan Breakpoint

Editor dapat melakukannya untuk Anda: lihat [Debugging](language-server.md#debugging). Bagian ini menggunakan `jdb`.

Debugger JVM apa pun dapat menghentikan skrip, menjalankannya selangkah demi selangkah, dan menampilkan variabelnya. Mulai skrip agar menunggu debugger di port 5005:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Lalu hubungkan dari terminal lain. `jdb` disertakan bersama JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- Kelasnya adalah nama berkas ditambah `Main`: `script.on` menjadi `scriptMain`.
- Kode lambda ada di kelasnya sendiri, seperti `scriptMain$Closure1`.
- Jangan atur `ONION_DAEMON` saat melakukan debugging.

<!-- en: 8887b6ee99 -->
## Perbandingan dengan onionc

| Fitur | onion | onionc |
|---------|-------|--------|
| Membuat berkas .class | Tidak | Ya |
| Eksekusi | Langsung | Memerlukan perintah `java` |
| Kegunaan | Skrip, pengujian | Produksi, pustaka |
| Kecepatan | Cepat untuk program kecil | Sama setelah eksekusi pertama |
| Distribusi | Memerlukan kode sumber | Dapat mendistribusikan .class/.jar |

<!-- en: f36216fd38 -->
## Praktik Terbaik Penulisan Skrip

<!-- en: 10122aff01 -->
### Baris Shebang (sistem mirip Unix)

Membuat skrip dapat dijalankan langsung:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Jadikan dapat dieksekusi:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Pesan Kesalahan

Berikan pesan kesalahan yang membantu:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Kode Keluar

Kembalikan kode keluar yang sesuai:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Langkah Berikutnya

- [Kompilator (onionc)](compiler.md) - Mengompilasi menjadi berkas kelas
- [REPL](repl.md) - Pemrograman interaktif
- [Contoh](../examples/basic.md) - Contoh skrip
