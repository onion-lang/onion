<!-- en: 4e04d60125 -->
# CLI Proyek

Perintah `onion` membuat, membangun, menjalankan, menguji, dan membagikan proyek. Proyek adalah direktori yang berisi `onion.toml`, kode sumber di `src/`, dan pengujian di `tests/`. Tidak ada lagi yang perlu disiapkan.

Satu berkas tidak memerlukan proyek: `onion file.on` [menjalankannya](script-runner.md).

<!-- en: 3513672f8c -->
## Mulai Cepat

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` membuat:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Keluaran yang dihasilkan berada di `hello/target/`, yang dihapus oleh `onion clean`. Repositori Git tidak diinisialisasi, dan jalur yang sudah ada tidak pernah ditimpa.

Manifes yang dihasilkan:

```toml
[package]
name = "hello"
version = "0.1.0"
```

Program yang dihasilkan:

```onion
def main(): void {
  println("Hello, hello!")
}
```

Pengujian yang dihasilkan:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Perintah

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` mencantumkan semua perintah, masing-masing dengan satu baris penjelasan. `onion help <command>`, atau `onion <command> --help`, menunjukkan cara menulisnya dan arti opsi-opsinya:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Perintah yang salah ketik mendapat saran dan keluar dengan `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Yang mengikuti `--` adalah milik program: `onion run -- --help` menampilkan bantuan program itu sendiri.

<!-- en: 1f5f4633be -->
### `onion init`

Menjadikan direktori saat ini sebuah proyek:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Namanya** adalah nama direktori, dengan karakter lain diubah menjadi `-`. `onion init <name>` menetapkannya.
- **Tidak ada yang sudah ada yang diubah.** `src/main.on` hanya ditulis jika `src/` tidak memiliki berkas `.on`, dan `tests/main_test.on` hanya jika `tests/` tidak memiliki pengujian.
- **Berkas `.on` di luar `src/`** dicantumkan, tidak dipindahkan. Pindahkan sendiri yang termasuk dalam proyek.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Membuat aplikasi web: API JSON bertipe, halaman yang menggunakannya, dan sebuah pengujian. Lihat [Aplikasi Web](../guide/web-apps.md).

- `onion init --web` membuatnya di direktori saat ini.
- Perintah ini menolak, tanpa menulis apa pun, jika `src/`, `tests/`, atau `web/` sudah ada.

<!-- en: 9b0bc14b4d -->
### Ketika `onion run` gagal

Exception yang tidak ditangkap dilaporkan dengan berkas, baris, dan pemanggilan yang mengarah ke sana. Kode keluarnya `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` menambahkan stack trace Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Hanya menjalankan pengujian yang namanya memuat salah satu teks yang diberikan:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Yang dicari** adalah nama yang dicetak `onion test`: `<file> / <suite> / <test>`. Huruf besar dan kecil dibedakan.
- **Jalur sebuah berkas** menjalankan seluruh berkas: `onion test math_test`.
- **Berkas tanpa suite** hanya dijalankan jika jalurnya cocok.
- **Tidak ada yang cocok adalah kesalahan**, dengan kode keluar `1`, sehingga nama yang salah eja tidak tampak seperti berhasil.
- Setiap berkas pengujian tetap dikompilasi. Berkas yang gagal dikompilasi hanya dicatat, kecuali jika jalurnya cocok.
- Berkas yang mendeklarasikan suite dijalankan untuk menemukan pengujiannya, sehingga kode tingkat atasnya sendiri ikut berjalan.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Menulis hasil sebagai JUnit XML, agar CI dapat menunjukkan pengujian mana yang gagal:

```bash
onion test --report-xml target/test-reports/junit.xml
```

Ringkasan dan kode keluarnya tetap sama. Laporan yang tidak dapat ditulis adalah kesalahan tersendiri.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Menunjukkan baris `src/` mana yang dijalankan oleh pengujian:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Berkas | Untuk |
|---|---|
| `target/coverage/index.html` | Manusia: persentase setiap berkas, dan kode sumbernya dengan baris yang dijalankan dan yang tidak |
| `target/coverage/cobertura.xml` | CI: format Cobertura, yang dibaca GitLab, Jenkins, Azure DevOps, dan Codecov |

- **Hanya baris berisi kode yang dihitung.** Baris kosong, komentar, atau kurung kurawal penutup tidak dihitung.
- **Sebuah baris dihitung sudah dijalankan jika bagian mana pun dari kodenya dijalankan.** `if a { b() } else { c() }` dalam satu baris tidak menunjukkan cabang mana yang dijalankan.
- **Dengan nama pengujian**, laporan hanya mencakup pengujian itu. Setiap kali dijalankan, laporan diganti.
- **Tidak diukur:** pengujian itu sendiri, dependensi, penginisialisasi field, dan program yang dijalankan pengujian sebagai proses lain.
- Kode keluar tetap hanya menyatakan apakah pengujian lulus.

<!-- en: 44bb7890e0 -->
### `onion check`

Menemukan kesalahan dan peringatan tanpa menjalankan apa pun:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **Di dalam proyek**, perintah ini memeriksa setiap berkas di bawah `src/` dan `tests/`. `onion build` tidak mengompilasi pengujian.
- **Dengan jalur**, perintah ini memeriksa skrip dan direktori tersebut. Berkas sebuah proyek diperiksa bersama seluruh proyeknya, sedangkan skrip diperiksa sendiri.
- **Kode Anda tidak dijalankan,** dan tidak ada yang ditulis ke dalam proyek. Predikat kontrak yang dievaluasi saat build juga tidak dievaluasi: `onion build` masih dapat melaporkan `E0113`. Proyek Onion lain yang menjadi dependensinya melalui jalur atau git adalah pengecualian: proyek itu dibangun lebih dahulu, seperti dalam build.
- **Kode keluar** adalah `1` jika ada kesalahan. `--deny-warnings` membuatnya `1` juga untuk peringatan.
- **`--hook`** ditujukan bagi agen pengodean, setelah penyuntingan: [Onion dengan Agen AI](ai-agents.md#checking-from-another-agent).

| `--format` | Untuk |
|---|---|
| `text` | Manusia. Ini bawaannya |
| `json` | Program: `diagnostics` memuat berkas, posisi, tingkat keparahan, kode, dan pesan dari masing-masing |
| `github` | GitHub Actions, yang menampilkan setiap pesan pada barisnya di pull request |

<!-- en: bc6826affa -->
### `onion debug`

Menjalankan proyek (`onion debug run`), pengujiannya (`onion debug test <name>`), atau sebuah skrip, dan melaporkan variabel pada exception, baris, dan fungsi. Lihat [Debugging](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Menjelaskan arti kode kesalahan atau peringatan, dari dokumentasi versi yang terpasang:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Perintah ini tidak memerlukan jaringan. Pada locale Jepang, teksnya berbahasa Jepang.

<!-- en: 600cb420d4 -->
### `onion mcp`

Menjalankan server Model Context Protocol, agar agen AI dapat memeriksa dan menjalankan kode Onion serta mencari informasi. Lihat [Onion dengan Agen AI](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Mencari pustaka Onion dalam daftar publik, dan mencetak perintah untuk menambahkan masing-masing:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Setiap kata harus cocok** dengan nama, deskripsi, atau alamat. Huruf besar dan kecil dianggap sama. Tanpa kata, seluruh daftar dicetak.
- **Hanya pustaka Onion yang dicantumkan.** Untuk pustaka Java, cari di [central.sonatype.com](https://central.sonatype.com).
- **Untuk menambahkan pustaka Anda**, buka pull request yang menambahkan beberapa baris ke [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Pustaka itu harus ada di Maven Central, atau di repositori git yang memiliki tag versi. Tercantum dalam daftar bukan berarti kodenya telah ditinjau.

<!-- en: 43cd83827d -->
### `onion add`

Menambahkan dependensi ke `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Tanpa versi**, perintah ini mengambil versi terbaru yang bukan prarilis, dari repositori proyek lalu Maven Central. `group:artifact:version` menentukan versinya.
- **Perintah ini memeriksa lebih dahulu.** Pustaka yang tidak dapat diselesaikan tidak mengubah apa pun.
- **Pustaka yang sudah ada** mendapat versi baru, di tempatnya.
- **`--test`** menambahkannya [hanya untuk pengujian](#test-dependencies).
- **`--path <dir>`** menambahkan [proyek Onion lain](#another-project-by-path) dengan namanya sendiri.
- **`--git <url>`** menambahkan [proyek Onion di repositori git](#a-project-from-git) dengan namanya sendiri. Perintah ini mengambil tag versi terbaru, seperti `v1.2.0`; `--tag` dan `--rev` menentukannya.
- **Bagian lain berkas tetap apa adanya**, termasuk komentar.

`onion.lock` diperbarui oleh `build`, `run`, atau `test` berikutnya.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` mencantumkan dependensi yang memiliki versi lebih baru. `update` mengambil versi yang seharusnya tidak merusak kode Anda:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Kompatibel** berarti angka pertamanya sama: 2.10 ke 2.15. Sebelum 1.0, artinya dua angka pertamanya sama: 0.4.1 ke 0.4.9. Ini hanya konvensi; sebuah pustaka mungkin tidak mematuhinya, jadi jalankan pengujian Anda.
- **`--major`** mengambil versi terbaru, berapa pun angkanya.
- **Nama** membatasi pembaruan: `onion update gson`. Tulis `group:artifact` jika dua pustaka memiliki nama pendek yang sama.
- **Semua atau tidak sama sekali.** Jika versi-versi baru tidak dapat diselesaikan bersama, `onion.toml` tetap seperti semula.
- **Dependensi git** berpindah ke tag versi yang lebih baru. Dependensi dengan `rev`, dan dengan `path`, dibiarkan.
- **Prarilis dilewati**, kecuali jika Anda sedang memakainya. Varian tetap seperti adanya: `-jre` tidak pernah menjadi `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Mengeluarkan dependensi dari `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Mengubah tabel basis data selangkah demi selangkah. [Panduan basis data](../guide/database.md#change-the-schema) menunjukkan cara memakainya, dan [referensi](../reference/stdlib.md#schema-migrations) menjelaskan apa yang dapat ditulis dalam sebuah migrasi.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Namanya menentukan apa yang ditulis.** `Create<Table>`, `Add<What>To<Table>`, dan `Remove<What>From<Table>` menggunakan kolom-kolomnya. Nama lain menghasilkan `change` kosong.
- **Sebuah kolom** berbentuk `<name>:<type>`. `!` setelah tipe melarang NULL. `:index` atau `:uniq` di akhir menambahkan indeks. Tipenya adalah `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid`, dan `references`.
- **Nama berkas** terdiri dari waktu dalam UTC dan nama kelas. Build gagal jika kelasnya bernama lain.
- **Basis data** adalah `--database <url>`, atau jika tidak ada, `DATABASE_URL`. Keduanya menerima alamat JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...`, atau `sqlite:<file>`. Driver-nya harus ada di `[dependencies]`.
- `db:migrate --to <version>` maju atau mundur ke suatu versi. `--to 0` membatalkan semuanya.
- `db:rollback` dan `db:migrate:redo` menerima `--steps <n>`.
- **`db/schema.on`** ditulis setelah masing-masing dari ketiga perintah ini jika tabelnya berubah. `--no-dump` membiarkannya, untuk server yang tidak memiliki pohon kode sumber. `db:schema:dump` menulisnya kapan saja.
- `db:schema:load` membuat tabel-tabel `db/schema.on` di basis data kosong. `db:seed` menjalankan `db/seeds.on`, yang dibuat oleh `onion generate seeds`. `db:setup` melakukan keduanya.
- `--verbose` menambahkan stack trace Java pada kesalahan.

<!-- en: 6ad80e04ef -->
### `onion package`

Menulis proyek sebagai satu jar yang berjalan hanya dengan Java, versi 17 atau lebih baru. Onion tidak perlu dipasang di sana:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Berkasnya** adalah `target/<name>-<version>.jar`. `-o <file.jar>` menulisnya di tempat lain, relatif terhadap direktori saat ini.
- **Jar itu memuat** kelas-kelas proyek, dependensi yang sudah diselesaikan, dan pustaka runtime Onion. Kompilator tidak disertakan.
- **Jar itu menjalankan apa yang dijalankan `onion run`**, jadi proyek harus memiliki tepat satu [titik masuk](#entrypoint-convention). Argumen langsung diteruskan ke program: `java -jar app.jar --help`.
- **Kode keluar** adalah `1` jika `main` mengembalikan angka bukan nol atau melempar exception. Exception yang tidak ditangkap mencetak stack trace Java.
- **Masukan yang sama menghasilkan byte yang sama.** Entri-entrinya memiliki waktu dan urutan yang tetap.

Jar dependensi digabungkan ke dalam satu jar:

| Ada di lebih dari satu jar | Yang terjadi |
|---|---|
| `META-INF/services/*` | Daftar penyedia digabungkan |
| Berkas lain apa pun | Yang pertama menang, menurut urutan classpath |
| Tanda tangan, manifes, atau `module-info.class` sebuah jar | Tidak disertakan |

<!-- en: bfd8c085e9 -->
#### Program native

`onion package --native` menulis satu berkas yang dapat dieksekusi, yang tidak memerlukan Java dan mulai dalam hitungan milidetik:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Perintah ini memerlukan `native-image` dari [GraalVM](https://www.graalvm.org/downloads/) untuk JDK 21 atau lebih baru. Onion mencari di `GRAALVM_HOME`, lalu `JAVA_HOME`, lalu di `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Berjalan di | Sistem apa pun dengan Java 17 | Sistem dan prosesor tempat program itu dibangun |
| Waktu mulai | Sekitar 0,1 detik atau lebih | Beberapa milidetik |
| Perhitungan panjang | Lebih cepat: JVM mengoptimalkan selagi berjalan | Sering kali lebih lambat |
| Cocok untuk | Server, pekerjaan pengolahan data | Alat baris perintah, container kecil |

**Pustaka yang mencari kelas berdasarkan nama dapat gagal saat dijalankan.** Banyak pustaka menyertakan daftar yang diperlukan `native-image`. Untuk yang tidak, lihat [panduannya](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). Pustaka Onion sendiri, record, dan JSON tidak memerlukan apa pun.

<!-- en: f17562d822 -->
### `onion publish`

Menaruh pustaka di Maven Central, tempat siapa pun dapat menambahkannya dengan `onion add group:name`. Untuk membagikannya tanpa akun, [repositori git](#a-project-from-git) sudah cukup.

**Sekali saja:**

1. Masuk ke [central.sonatype.com](https://central.sonatype.com) dan verifikasi sebuah namespace. Masuk dengan GitHub memberi Anda `io.github.<user>`.
2. Buat token pengguna di [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Isi `CENTRAL_USERNAME` dan `CENTRAL_PASSWORD` dengan kedua bagiannya.
3. Buat kunci GPG dengan `gpg --gen-key`, lalu kirim bagian publiknya ke server kunci: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` menanyakan frasa sandi; atur `PGP_PASSPHRASE` di tempat yang tidak memungkinkannya bertanya, seperti di CI.
4. Jelaskan pustaka itu di `onion.toml`. Semua kunci wajib diisi:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Untuk setiap versi:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Rilis bersifat permanen.** Rilis tidak dapat diubah maupun dihapus. Karena itu `onion publish` berhenti sebelum langkah terakhir, dan Anda yang menekan Publish di halaman tersebut. `--release` melakukan langkah itu juga.
- **`--dry-run`** tidak memerlukan akun maupun kunci. Setelah itu `target/publish` menjadi repositori Maven: tulis URL `file:`-nya di [`[[repositories]]`](#repositories) proyek lain untuk mencoba pustaka itu.
- **Yang dipublikasikan:** kelas-kelas, POM dengan dependensinya, kode sumber, dan halaman yang dibuat `onion doc`. Pengguna dapat memanggil fungsi tingkat atas pustaka itu dengan namanya.
- **Setiap berkas memerlukan `module`.** Tanpanya, sebuah kelas dapat bentrok dengan kelas pustaka lain.
- **Program milik proyek itu sendiri tidak disertakan:** yaitu berkas yang dijalankan `onion run`. Pustaka tidak boleh menggunakannya.
- **Dependensinya juga harus sudah dipublikasikan.** Dependensi `path` dan `git` serta snapshot ditolak.

<!-- en: db99ae7e8c -->
### `onion fmt`

Merapikan spasi. Di dalam proyek, perintah ini memformat semua yang ada di bawah `src/` dan `tests/`:

```bash
onion fmt
```

Dengan jalur, perintah ini memformat berkas dan direktori tersebut, juga di luar proyek:

```bash
onion fmt scripts/
```

`--check` tidak menulis apa pun, mencantumkan berkas yang akan berubah, dan keluar dengan `1` jika ada. Gunakan di CI:

```bash
onion fmt --check
```

| Yang diubah | Sebelum | Sesudah |
|---|---|---|
| Spasi sebelum koma atau titik | `f(a , b)` | `f(a, b)` |
| Spasi setelah tanda minus | `f(- 1)` | `f(-1)` |
| Baris baru yang hilang di akhir berkas |  | ditambahkan |

Selebihnya tetap sama byte demi byte:

- **Indentasi.** Sebuah baris dapat melanjutkan baris di atasnya tanpa tanda kurung, jadi indentasi yang benar tidak dapat ditentukan dari kurung kurawal.
- **Pergantian baris.** Pergantian baris dapat mengakhiri sebuah pernyataan, jadi memindahkannya dapat mengubah program.
- **Spasi di sekitar tanda kurung.** Spasi itu sering dipakai untuk meratakan kolom.

Sebelum menulis berkas, perintah ini memeriksa bahwa teks baru memiliki token dan komentar yang sama dengan yang lama. Jika tidak, berkas tetap seperti semula dan perintah ini melaporkan sebuah bug.

<!-- en: c649cc5f66 -->
### `onion migrate`

Menulis ulang kode yang diterima Onion lama agar dapat dikompilasi saat ini. Perintah ini mengubah berkas di tempatnya dan mencetak setiap perubahan:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Apa | Sebelum | Sesudah |
|---|---|---|
| Pencocokan pola | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| Objek itu sendiri | `self` | `this` |
| Tipe fungsi | `Function1[Int, Int]` | `Int -> Int` |
| Nilai akhir blok `do` | `ret a + b` | `yield a + b` |
| Bilangan bulat acak | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| `law` sebuah record | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Sebuah `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Sebutkan berkas-berkas satu program bersama-sama:** `onion migrate src/ tests/`. Migrasikan skrip yang tidak berkaitan satu per satu. Di dalam direktori, berkas `.on` akan dicari.
- **`--check`** tidak menulis apa pun, mencetak apa yang akan berubah, dan keluar dengan `1` jika ada yang akan berubah.
- **Hanya kode yang berubah.** String, komentar, dan spasi tetap apa adanya. Kode di dalam `#{...}` pada string juga diubah.
- **Kompilator yang memutuskan.** Jika kata lama seperti `ret` atau `self` mungkin merupakan nama buatan Anda, berkas hanya diubah jika tidak dapat dikompilasi seperti tertulis dan dapat dikompilasi setelahnya.
- **Perintah ini tidak menebak.** Yang tidak dapat diputuskannya dicetak beserta barisnya dan kesalahan dari kompilator, dan berkas tetap seperti semula. Kode keluarnya kemudian `1`. Perbaiki kesalahan itu, atau ubah barisnya secara manual.
- **`-classpath <path>`** menyebutkan kelas yang berasal dari tempat lain, seperti jar sebuah pustaka.

[Migrasi ke 1.0](../migration/pre-1.0.md) menjelaskan setiap perubahan, termasuk yang tidak memiliki penulisan ulang otomatis.

<!-- en: 535f6fe38b -->
### `onion doc`

Menulis dokumentasi API sebagai HTML. Di dalam proyek, perintah ini mendokumentasikan `src/` ke `target/doc`:

```bash
onion doc
```

`-d <dir>` menulis di tempat lain. Dengan berkas sumber, perintah ini juga bekerja di luar proyek:

```bash
onion doc -d api src/main.on src/util.on
```

Halaman-halamannya menampilkan komentar `/** … */` pada kelas, antarmuka, record, enum, dan metode.

<!-- en: 41bb212611 -->
### Tempat perintah bekerja, dan kode keluar

Perintah proyek mencari `onion.toml` di direktori saat ini, lalu di setiap direktori di atasnya. Jadi perintah itu juga bekerja dari `src/` atau direktori lain mana pun dalam proyek.

| Kode keluar | Arti |
|---|---|
| `0` | Berhasil |
| `1` | Proyek, manifes, build, sebuah pengujian, atau program gagal |
| `2` | Baris perintahnya salah |

<!-- en: 7cea14741c -->
## Manifes

`onion.toml` memerlukan `[package]` dengan dua kunci:

- `name`: sebuah huruf, lalu huruf, angka, `_`, dan `-`.
- `version`: versi [SemVer 2.0](https://semver.org/spec/v2.0.0.html), seperti `0.1.0`.

Kunci atau tabel yang tidak dikenal Onion adalah kesalahan, sehingga yang salah eja tidak luput dari perhatian.

<!-- en: 08007a2308 -->
### `[dependencies]`

Pustaka dari Maven, satu per baris, sebagai `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Beri tanda kutip pada namanya,** karena memuat titik dua.
- **Versinya harus tepat.** Rentang (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE`, dan `latest.*` adalah kesalahan. Versi `-SNAPSHOT` diterima.
- **Pustaka yang diperlukan sebuah pustaka** ikut serta, baik saat kompilasi maupun saat dijalankan.
- **Pustaka yang tidak ditemukan** membuat build gagal, dengan pesan yang menyebutkan namanya.

Satu skrip menulis `//> using dep "group:artifact:version"` di bagian atasnya: lihat [Penjalan Skrip](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Pustaka yang hanya digunakan pengujian, ditulis seperti di `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` menuliskan entrinya untuk Anda.

- **`onion test` dan `onion check`** menggunakannya untuk berkas di `tests/`, begitu pula editor.
- **`build`, `run`, `package`, dan `publish`** mengabaikannya. Pustaka itu tidak diunduh, tidak ada dalam jar paket, dan tidak diminta dari pengguna pustaka Anda.
- **Versi program yang menang.** Jika keduanya memerlukan sebuah pustaka, pengujian berjalan dengan versi yang dipakai program saat berjalan. Pada kali pertama dijalankan, sebuah catatan dicetak jika itu bukan versi yang Anda tulis.
- **`onion.lock` menguncinya** dalam bagian tersendiri, `[test]`. Perubahan pada `[dependencies]` membuang bagian itu, jadi jalankan `onion test` sebelum Anda melakukan commit berkas itu.
- Pustaka yang ada di kedua tabel adalah kesalahan. Begitu pula proyek melalui jalur atau git: tulislah di `[dependencies]`.

<!-- en: bc5451d4ac -->
### Proyek lain melalui jalur

`[dependencies]` juga dapat menyebutkan proyek Onion lain dengan direktorinya:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

Kuncinya adalah `name` dalam `onion.toml` proyek itu. Jalurnya relatif terhadap `onion.toml` proyek ini.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Yang dapat Anda gunakan:** kelas-kelasnya, dan fungsi tingkat atasnya dengan nama. Fungsi dalam programnya sendiri (berkas yang akan dijalankan `onion run`) tidak disertakan.
- **Kapan dibangun:** `build`, `run`, `test`, dan `package` membangunnya lebih dahulu, seperti `onion build` di direktorinya. Perubahan di sana juga membangun ulang proyek ini.
- **Dependensinya sendiri ikut serta**, baik jalur maupun koordinat Maven. `onion.lock` proyek ini mencatat yang dari Maven. Jika dua proyek meminta versi pustaka yang berbeda, versi yang lebih baru digunakan.
- **Nama kelas harus berbeda.** Kelas yang ada di kedua proyek adalah kesalahan yang menyebutkan namanya. Kode tingkat atas sebuah berkas dihitung sebagai kelas: `util.on` di kedua proyek bentrok sebagai `utilMain`. Ganti nama salah satunya, atau awali dengan `module <name>`. Dua program `src/main.on` tidak masalah, selama tidak ada yang lain memakai milik pustaka.
- Proyek yang saling bergantung secara melingkar adalah kesalahan.

<!-- en: 78750e408d -->
### Proyek dari git

Proyek Onion di repositori git juga dapat menjadi dependensi. Tidak ada yang perlu memublikasikannya di mana pun:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Proyek itu digunakan seperti [proyek yang disebutkan dengan jalur](#another-project-by-path). Untuk membagikan pustaka dengan cara ini, lakukan push dengan `onion.toml` di tingkat teratas repositori, dan beri tag pada commit-nya.

- **`tag` atau `rev`:** berikan salah satu. `rev` adalah commit lengkap, 40 digit heksadesimal. Branch tidak diterima, karena dapat berpindah.
- **URL-nya** adalah `https://`, `ssh://`, `git@host:path`, atau `file://`. Repositori privat bekerja dengan kunci ssh dan credential helper git milik Anda sendiri. Kata sandi di dalam URL ditolak.
- **`onion.lock` mencatat commit** setiap tag. Tag yang kemudian dipindahkan tidak mengubah apa pun sampai Anda menghapus `onion.lock`.
- **Perintah `git` harus terpasang.** Perintah itu hanya dipakai untuk commit yang belum dimiliki mesin ini. Berkas-berkasnya disimpan di direktori cache Onion, jadi `onion clean` tidak menyebabkan pengambilan ulang.
- **Dua pustaka yang meminta versi berbeda** dari pustaka ketiga adalah kesalahan. Tambahkan yang akan dipakai ke `[dependencies]` Anda sendiri; entri Anda yang menang. Entri itu juga dapat berupa `path`, untuk mencoba perubahan Anda sendiri.
- Sebuah pustaka hanya dapat menyebutkan proyek lain dengan jalur di dalam repositorinya sendiri. Submodul git tidak diambil, dan tautan simbolis tidak diikuti.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Repositori Maven tambahan. Repositori ini dicari menurut urutan penulisannya, **sebelum** Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

URL-nya absolut dan diawali dengan `http`, `https`, atau `file`. Tulis satu `[[repositories]]` untuk masing-masing.

<!-- en: 8794df4ab6 -->
### Tempat pustaka disimpan

Pustaka yang diunduh disimpan di `ivy/` di bawah direktori cache Onion, dan semua proyek menggunakannya. `ONION_CACHE_DIR` memindahkan direktori itu. Pustaka dari repositori `file` digunakan di tempatnya berada.

<!-- en: 59a8163c6b -->
### `onion.lock`

Build menulis `onion.lock` di samping `onion.toml`. **Lakukan commit untuk berkas itu**, dan semua orang membangun dengan pustaka yang sama.

- **Berkas itu mencatat** versi dan SHA-256 setiap pustaka, termasuk yang diperlukan pustaka Anda.
- **Berkas itu ditulis ulang** jika Anda mengubah versi di `[dependencies]` atau sebuah repositori. Mengubah urutan baris tidak dihitung.
- **Untuk [dependensi git](#a-project-from-git)**, berkas itu menyimpan commit yang ditunjuk oleh tag tersebut.
- **`onion clean` membiarkannya.**
- **Jaringan tidak diperlukan** setelah sebuah build menemukan pustakanya, sampai berkas kunci berubah, berkas pustaka hilang, atau Anda menjalankan `onion clean`.

Build berhenti jika isi sebuah berkas tidak sesuai dengan berkas kunci:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Build juga berhenti jika versinya berbeda:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Tata Letak Kode Sumber

| Berkas | Adalah |
|---|---|
| `src/**/*.on` | Programnya. Setidaknya satu diperlukan |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Juga bagian dari program: [basis data](../guide/database.md) |
| `tests/**/*_test.on` | Pengujian. Tidak ada pun tidak masalah |

Tautan simbolis tidak diikuti.

<!-- en: d647ebb9d6 -->
## Cache Build

`onion build` mengompilasi proyek sekali dan menyimpan hasilnya di `target/`. `run` dan `test` juga menggunakannya:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Semuanya dikompilasi ulang** jika kode sumber, `onion.toml`, pustaka, versi Java, atau Onion sendiri berubah. Anda tidak pernah memerlukan `onion clean` untuk itu.
- **Build yang gagal** mempertahankan kelas-kelas dari build terakhir yang berhasil.

<!-- en: 11ca4b4626 -->
## Konvensi Titik Masuk

`onion run` menjalankan satu-satunya berkas di `src/` yang merupakan program:

1. `src/main.on`, jika memiliki pernyataan di tingkat atas, seperti `println("hi")` atau `val n = 1`.
2. Berkas yang mendeklarasikan fungsi tingkat atas `main`.
3. Berkas yang mendeklarasikan `tool` tingkat atas, dan tidak memiliki `main` maupun pernyataan di tingkat atas.

Jika tidak ada berkas seperti itu, atau ada lebih dari satu, perintah ini berhenti dan menyatakan apa yang ditemukannya.

Argumen setelah `--` diteruskan ke program. Sebuah [tool](../guide/tools.md) kemudian menjawab seperti di dalam skrip:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

Baris cara pakai menampilkan nama proyek.

<!-- en: 58c0e45301 -->
## Pengujian

<!-- en: 4448331518 -->
### Pengujian bernama dalam Onion

Simpan ini sebagai `tests/math_test.on` dan jalankan `onion test`. Pustaka standar menyertakan `onion.test.FunSuite`. Kerangka pengujian eksternal tidak diperlukan.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

Konstruktor mendaftarkan kasus-kasusnya. `run()` menjalankannya menurut urutan deklarasi. Asersi yang gagal tidak menghalangi kasus berikutnya berjalan. Setiap kasus mendapat hasilnya sendiri di terminal dan di `--report-xml`. Seluruh berkas berbagi satu tangkapan keluaran, yang ditampilkan sekali saat gagal atau dengan `--verbose`.

- `assert(condition)` menerima pesan opsional. `fail(message)` langsung gagal.
- `assertEquals(actual, expected)` dan `assertNotEquals(actual, expected)` membandingkan nilai, termasuk array.
- `intercept(ExceptionType::class) { ... }` mengembalikan exception yang cocok. Exception yang berbeda, atau tidak ada exception, membuat pengujian gagal.
- Timpa `beforeAll()`, `beforeEach()`, `afterEach()`, atau `afterAll()` untuk persiapan dan pembersihan. Pembersihan tetap berjalan meski terjadi kegagalan.
- `evaluate()` mengembalikan setiap hasil tanpa mencetak. Gunakan `run()` untuk CLI.
- Jalankan berkas mandiri dengan `onion tests/math_test.on`. Kegagalan pertama dilempar setelah semua kasus dijalankan.
- Kegagalan menampilkan pesannya dan baris dalam kode sumber Anda. Berikan `--stacktrace` kepada `onion` untuk jejak JVM lengkap.

<!-- en: 893f229005 -->
### Pengujian berbasis berkas

Berkas pengujian tidak memerlukan suite. Berkas itu lulus jika berjalan sampai akhir:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Pengujian memanggil kelas dan fungsi tingkat atas proyek dengan namanya:

- Fungsi yang dideklarasikan berkas pengujian menang atas milik proyek.
- Jika dua berkas proyek mendeklarasikan fungsi yang cocok, pemanggilannya menjadi E0005.
- Pernyataan tingkat atas proyek tidak dijalankan dalam pengujian. Karena itu, fungsi yang dipanggil dan membaca `var` tingkat atas mendapati `0`, `false`, atau `null`. Begitu pula fungsi yang membaca `val`, kecuali jika nilainya konstanta seperti `val limit = 10`.
- Pengujian tidak melihat fungsi berkas pengujian lain.

Berkas-berkas dijalankan satu demi satu, menurut urutan namanya. Berkas yang gagal tidak menghentikan yang lain. Apa yang dicetak pengujian ditampilkan ketika gagal, atau dengan `--verbose`. Kegagalan menyebutkan barisnya:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Membersihkan

`onion clean` menghapus direktori `target/` proyek dan tidak menghapus yang lain:

```text
$ onion clean
Cleaned target
```

Perintah ini menolak jika `target` adalah tautan simbolis.

<!-- en: de49c232a8 -->
## Kompatibilitas Skrip dan REPL

Nama perintah hanya berlaku sebagai argumen pertama dan ditulis persis. `onion build.on` menjalankan skrip `build.on`, dan `onion repl` memulai [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Ditangguhkan

Proyek belum dapat melakukan hal-hal ini:

- beberapa modul atau workspace dalam satu proyek; gunakan [jalur](#another-project-by-path) sebagai gantinya
- direktori selain `src/` dan `tests/`
- mengompilasi hanya berkas yang berubah
- menjalankan ulang setiap kali berkas berubah; skrip dapat melakukannya dengan `onion --watch`
- skrip atau hook di `onion.toml`

<!-- en: 1c65830e39 -->
## Langkah Berikutnya

- [Penjalan Skrip (onion)](script-runner.md) - Menjalankan satu berkas Onion secara langsung
- [Kompilator (onionc)](compiler.md) - Mengompilasi menjadi berkas kelas
- [Shell REPL](repl.md) - Pemrograman interaktif
