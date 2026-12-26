<!-- en: 2c45f0b593 -->
# Kompilator (onionc)

Perintah `onionc` mengompilasi berkas sumber Onion menjadi berkas kelas JVM.

<!-- en: 27f0dd6101 -->
## Cara pakai

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Opsi

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Menetapkan classpath untuk kompilasi. Digunakan jika kode Anda merujuk ke pustaka Java eksternal atau kelas Onion lain yang sudah dikompilasi.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Menentukan pengodean karakter berkas sumber. Bawaannya UTF-8 di setiap platform dan JDK (juga pada JDK 17, yang bawaan platformnya MS932 pada locale Windows Jepang).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Menetapkan direktori keluaran untuk berkas kelas yang dihasilkan. Jika tidak ditentukan, kelas ditulis ke direktori saat ini.

```bash
onionc -d build/classes MyProgram.on
```

Berkas kelas disusun menurut nama modul:
- Mirip Unix: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Membatasi jumlah kesalahan kompilasi yang dilaporkan. Berguna untuk proyek besar dengan banyak kesalahan.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Menentukan kelas yang diperluas oleh kelas hasil sintesis dari skrip tingkat atas. Hanya bermakna jika kode sumber tidak memiliki deklarasi kelas eksplisit.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Menampilkan waktu setiap fase kompilasi (parsing, penulisan ulang, pemeriksaan tipe, pembuatan kode) saat berjalan.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Mencetak AST hasil parsing ke stderr. Berguna saat men-debug sintaks dan parsing.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Mencetak ringkasan AST bertipe (kelas, field, metode) ke stderr.

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Mengeluarkan profil kompilasi berisi waktu per fase, jumlah kode sumber, ukuran classpath, dan jumlah kelas yang dihasilkan.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Memilih cara profil kompilasi disajikan.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Menulis profil kompilasi ke `stderr`, `stdout`, atau jalur berkas.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Mengatur pelaporan peringatan. `error` memperlakukan peringatan sebagai kesalahan kompilasi.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Meredam kategori peringatan tertentu berdasarkan kode atau nama.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Setiap kode menerima bentuk `W####` maupun nama `--Wno` yang ditunjukkan di bawah. Deskripsi bertanda **(dicadangkan)** menyebutkan kode yang diterima kompilator di sini tetapi sebenarnya tidak pernah dilaporkan: belum ada tahap yang mendeteksinya, jadi meredamnya tidak berpengaruh apa pun.

| Kode | Nama | Deskripsi |
|------|------|--------------|
| `W0001` | `unused-variable` | Variabel tidak digunakan |
| `W0002` | `unused-import` | Impor tidak digunakan (dicadangkan) |
| `W0003` | `unreachable-code` | Kode yang tidak dapat dicapai |
| `W0004` | `deprecated`, `deprecated-feature` | Fitur usang (dicadangkan) |
| `W0005` | `shadowed-variable` | Variabel yang tertutupi variabel lain |
| `W0006` | `unused-parameter` | Parameter tidak digunakan |
| `W0007` | `empty-block` | Blok kosong (dicadangkan) |
| `W0008` | `redundant-cast` | Cast berlebihan (dicadangkan) |
| `W0009` | `possible-null-deref`, `null-deref` | Kemungkinan dereferensi null (dicadangkan) |
| `W0010` | `unnecessary-conversion` | Konversi tipe yang tidak perlu (dicadangkan) |
| `W0011` | `unchecked-cast` | Cast tanpa pemeriksaan: cast yang argumen tipenya tidak dapat diuji oleh pemeriksaan saat program berjalan |
| `W0012` | `null-to-non-nullable` | Null diberikan ke tipe yang tidak boleh null |
| `W0013` | `suspicious-interpolation` | Sintaks interpolasi string yang mencurigakan |
| `W0014` | `discarded-toplevel` | Pernyataan tingkat atas diabaikan karena main didefinisikan |
| `W0015` | `platform-unboxing` | Nilai boxed dari platform di-unbox secara implisit menjadi tipe primitif yang tidak boleh null |
| `W0016` | `ineffective-tail-recursive` | Ada anotasi `@TailRecursive`, tetapi metode atau grup rekursi timbal baliknya tidak dapat dioptimalkan |
| `W0017` | `malformed-effect-table` | Tabel efek jar pustaka rusak dan diabaikan |
| `W0018` | `foreign-effect-entry` | Tabel efek jar pustaka menyebutkan kelas di luar jar; entri tersebut diabaikan |
| `W0019` | `discarded-builder-result` | Hasil metode builder yang tidak dapat diubah, atau salinan yang diubah seperti `xs.sort()` atau `s.trim()`, dibuang, sehingga pemanggilan tidak berpengaruh |
| `W0020` | `extension-method-shadowed` | Nama dan jumlah parameter metode ekstensi sama persis dengan anggota yang sudah ada, sehingga ekstensi itu tidak pernah dipanggil |
| `W0021` | `history-not-proved` | Sebuah metode dapat melanggar history; penyelesai menemukan contoh penyangkal |
| `W0022` | `shape-not-sampled` | Kontrak sebuah Shape tidak diperiksa: tipe nilainya tidak dapat diambil sampelnya |
| `W0023` | `predicate-not-run` | Build tidak menjalankan predikat kontrak atau pemeriksaan bolak-balik sebuah Shape: ia menjangkau dunia luar, atau tidak selesai tepat waktu |
| `W0024` | `history-not-checked` | Sebuah metode menulis field yang disebut oleh history, dan tidak ada pemeriksaan yang memastikan apakah history itu masih berlaku |
| `W0025` | `override-breaks-contract` | Sebuah override dapat melanggar kontrak yang diwarisinya; penyelesai menemukan contoh penyangkal |
| `W0026` | `contract-not-enforced` | Sebuah klausa kontrak tidak diberlakukan saat program berjalan oleh `--contracts runtime` |
| `W0028` | `ensures-not-proved` | Sebuah metode dapat melanggar `ensures`-nya sendiri; penyelesai menemukan contoh penyangkal |
| `W0030` | `unmarked-nullable-overload` | Metode tanpa `override` berbeda dari metode warisan hanya pada `?` atau boxing, jadi ia overload, bukan override |
| `W0031` | `unknown-import-package` | Impor wildcard menyebutkan paket yang tidak berisi kelas |
| `W0032` | `top-level-val-other-entry` | Tidak lagi dilaporkan: kelas yang membaca `val` tingkat atas mendapatinya sudah terisi |
| `W0033` | `function-type-spelling` | Tipe fungsi ditulis `Function1[A, B]`; tulis `A -> B` (`onion migrate` menulis ulangnya) |
| `W0034` | `split-by-pattern` | `split(".")` membaca `.` sebagai ekspresi reguler; tulis `split(re"\.")` |
| `W0027` | `contract-trusted` | Sebuah kontrak diandalkan tanpa diverifikasi (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Mengatur cara predikat berparameter (`static def` yang menyatakan `ensures result`) diambil sampelnya. Sampel yang gagal melaporkan pengaturan yang menghasilkannya, sehingga proses itu dapat diulang secara persis; menambah jumlah sampel memperluas pencarian.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Menerima klausa kontrak (`requires` dan `ensures` pada metode, `invariant` dan `history` dalam kelas) dan memeriksanya secara statis. Ini fitur pratinjau (RFC #2557). Bawaannya `check`. Dengan `--contracts off`, sebuah klausa adalah kesalahan yang menyebutkan flag ini, sehingga kontrak tidak pernah diabaikan diam-diam.

`check` memeriksa tipe klausa dan menjalankan pemeriksaan statis. **Tidak ada yang diberlakukan saat program berjalan.** `runtime` melakukan hal yang sama dan juga menyimpan penjaga untuk setiap klausa `requires`: jika salah satunya tidak terpenuhi, metode melempar `onion.ContractViolation` (sebuah `AssertionError`) sebelum isinya dijalankan, dengan klausa dan metode dalam pesannya. Penjaga untuk `ensures`, `invariant`, dan `history` belum dibuat. `verify` (pembuktian) adalah nama yang dicadangkan: baris perintah menolaknya sampai ia benar-benar memeriksa sesuatu.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Mencetak himpunan efek hasil inferensi setiap metode yang dikompilasi (`read write net exec env clock rand console unknown`; kosong berarti murni) ke stderr.

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Tidak menyertakan nama variabel lokal dalam berkas kelas, agar lebih kecil. Debugger tetap dapat menelusuri kode sumber selangkah demi selangkah, tetapi tidak menampilkan variabel.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Mencetak classpath untuk menjalankan kelas hasil kompilasi, lalu keluar tanpa mengompilasi apa pun. Barisnya ditulis ke stdout, dipisahkan dengan pemisah jalur platform (`:`, atau `;` di Windows), dan memuat, dalam urutan ini dan masing-masing satu kali:

1. direktori keluaran: nilai `-d`, atau `.` jika tidak ada, karena di situlah `onionc` menulis kelas;
2. entri `-classpath`, jika `-classpath` diberikan;
3. jar hasil penyelesaian direktif `//> using dep` dari berkas yang diberikan, termasuk yang transitif (lihat Dependensi di bawah).

Direktif diselesaikan persis seperti saat kompilasi, melalui cache yang sama, jadi menanyakannya tidak menambah biaya sesudahnya. Kemajuan unduhan dan kesalahan ditulis ke stderr; direktif yang rusak atau berkas yang tidak dapat dibaca membuat perintah keluar dengan kode bukan nol tanpa mencetak classpath.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Dependensi (`//> using dep`)

`onionc` membaca direktif `//> using dep` dan `//> using repository` dari berkas yang dikompilasinya, persis seperti [penjalan skrip](script-runner.md): parser yang sama, aturan versi tepat yang sama, penyelesai yang sama, dan cache classpath yang sama. Jar hasil penyelesaian, termasuk yang transitif, ditambahkan ke classpath kompilasi setelah entri `-classpath` jika ada.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Jika beberapa berkas dikompilasi bersama, direktifnya **digabungkan**: pustaka yang dideklarasikan salah satunya ada di classpath untuk semuanya, dan repositori dicari menurut urutan berkas dan baris yang menyebutkannya. Modul yang sama dengan dua versi adalah kesalahan, baik kedua deklarasinya berada dalam satu berkas maupun dua, dan kesalahan itu menyebutkan kedua berkas. Kesalahan direktif menghentikan `onionc` sebelum apa pun dikompilasi.

`onionc` hanya mengompilasi: untuk menjalankan kelas-kelasnya, jar yang sama harus ada di classpath `java`. [`--print-classpath`](#--print-classpath) mencetak classpath itu; sebuah [proyek](project-cli.md) (`onion run`) atau penjalan skrip menambahkannya untuk Anda.

<!-- en: 0d19ab4631 -->
## Contoh

<!-- en: 05cbdf832f -->
### Kompilasi Dasar

Mengompilasi satu berkas:

```bash
onionc Hello.on
```

Ini menulis berkas kelas ke direktori saat ini. Berkas yang mendeklarasikan `class Hello` menghasilkan `Hello.class`. Berkas dengan pernyataannya sendiri menghasilkan `HelloMain.class`.

<!-- en: e97095ba33 -->
### Beberapa Berkas

Mengompilasi beberapa berkas sumber:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Dengan Direktori Keluaran

Menata keluaran:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Berkas kelas muncul di `out/classes/`.

<!-- en: d481e44220 -->
### Dengan Classpath

Merujuk ke pustaka eksternal:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Contoh Lengkap

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Menjalankan Program Hasil Kompilasi

Setelah kompilasi, jalankan dengan Java. Program memerlukan `onion.jar`, yang ada di direktori tempat Onion dipasang. Di Windows, tulis `;` sebagai ganti `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Untuk membagikan satu JAR yang berjalan dengan `java -jar`, buat sebuah [proyek](project-cli.md) dan gunakan `onion package`. Perintah itu memasukkan pustaka dan runtime Onion ke dalam JAR.

<!-- en: b44dc46271 -->
## Penataan Modul

Onion menggunakan nama modul (paket) yang mirip dengan Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Kompilasi:
```bash
onionc -d build MyClass.on
```

Keluaran:
```
build/com/example/myapp/MyClass.class
```

Jalankan:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Kesalahan Kompilasi

Setiap kesalahan menyebutkan berkas, baris dan kolom, kodenya, serta baris kode sumbernya. Sering kali ada petunjuk:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` menjelaskan sebuah kode dengan contoh. Lihat juga [kode kesalahan](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Kompilasi Inkremental

`onionc` mengompilasi semua berkas yang disebutkan setiap kali. Untuk proyek besar, pertimbangkan:

1. Menjadikannya [proyek](project-cli.md): `onion build` menemukan sendiri kode sumber dan pustakanya
2. Mengompilasi bagian-bagiannya secara terpisah, seperti [dijelaskan di bawah](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Integrasi dengan Alat Build

<!-- en: 3d5bf82102 -->
### Contoh Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Contoh Skrip Shell

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Keluaran Kompilator

<!-- en: 90080937b7 -->
### Kompilasi Berhasil

Tidak ada keluaran biasanya berarti berhasil:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Kesalahan Kompilasi

Kesalahan dan peringatan ditulis ke standard error, dan kode keluarnya bukan 0. Jika ada kesalahan, tidak ada berkas kelas yang ditulis.

<!-- en: c7a3b6f9d1 -->
## Kompilasi Terpisah dan Penautan

Unit-unit Onion dapat dikompilasi secara mandiri dan ditautkan saat dimuat melalui classpath, jadi Anda tidak memerlukan semua kode sumber dalam satu pemanggilan `onionc`. Kompilasi sebuah pustaka, lalu kompilasi kliennya terhadap berkas `.class` yang dihasilkan.

Kompilasi pustakanya lebih dahulu:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Lalu kompilasi klien yang memakainya dengan menaruh keluaran pustaka di classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

Penautan adalah tugas JVM: jalankan dengan setiap direktori keluaran (dan `onion.jar` untuk runtime) di classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Kelas, antarmuka, record, enum, pewarisan, anggota statis, **dan tipe generik** semuanya dapat melintasi batas unit. Tipe generik mempertahankan parameter tipenya, karena `onionc` menulis tanda tangan generik JVM ke dalam berkas `.class`:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Kompilasi unit-unit menurut urutan dependensinya (sebuah unit harus dikompilasi setelah unit yang dirujuknya). Tidak ada cache build inkremental: kompilasi ulang unit yang bergantung padanya jika API publik sebuah unit berubah.

<!-- en: 5ad690b57d -->
## Langkah Berikutnya

- [Penjalan Skrip](script-runner.md) - Menjalankan skrip Onion secara langsung
- [Shell REPL](repl.md) - Pemrograman interaktif
- [Membangun dari Kode Sumber](../contributing/building.md) - Membangun kompilatornya
