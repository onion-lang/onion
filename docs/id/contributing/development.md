<!-- en: 3e830ef17f -->
# Panduan Pengembangan

Cara mengubah kompilator, pustaka, atau dokumentasi, dan cara memeriksa perubahannya.

<!-- en: c6144136c5 -->
## Memulai

<!-- en: 7d19e7915b -->
### Prasyarat

- JDK 17 atau yang lebih baru
- Git
- Editor teks. Ekstensi VS Code di `vscode-onion/` mewarnai berkas `.on`

<!-- en: f915ecbf92 -->
### Mengklon Repositori

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Mem-build Proyek

```bash
./build.on build
```

Perintah ini mengunduh dependensi dan mem-build kompilator ke `target/standalone/dist`. Di Windows, jalankan `java -jar bootstrap/seed/onion-seed.jar build.on build`. [Build dari Kode Sumber](building.md) mencantumkan semua tugas.

<!-- en: 0beceb94d8 -->
## Struktur Proyek

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Alur Pengembangan

<!-- en: 36218d9ec0 -->
### 1. Buat Branch Fitur

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Lakukan Perubahan

Tulis perubahan kompilator dan tes dalam Onion. Tambahkan tes yang gagal tanpa perubahan Anda.

<!-- en: febd6eea24 -->
### 3. Build

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Jalankan Tes

Selama bekerja, [jalankan rangkaian tes yang terkait](building.md#one-suite). Sebelum membuka PR, jalankan semuanya:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Uji Secara Manual

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Ikuti Gaya Penulisan

Ikuti kode di sekitarnya: indentasi 2 spasi, baris paling panjang 120 karakter.

<!-- en: 4a5fb4daa1 -->
### 7. Commit Perubahan

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Push dan Buat PR

```bash
git push origin feature/my-new-feature
```

Lalu buat Pull Request di GitHub.

<!-- en: 93e0241dcd -->
## Tugas Pengembangan yang Umum

<!-- en: 567ef6380b -->
### Mengubah Parser

Ubah berkas yang memuat aturannya di `src/main/onion-late/onion/compiler/parser/`. Lalu build dan jalankan `FastPathParserParity_test.on` serta `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Menambahkan Fitur Bahasa

1. Ubah berkas di `parser/` yang memuat aturannya.
2. Ubah `AST.on` dan, jika perlu, `TypedAST.on`.
3. Ubah pemeriksaan tipe di `Typing.on` dan `typing/`.
4. Ubah pembuatan bytecode di `backend/BytecodeGenerationPhase.on` dan `backend/asm/`.
5. Tambahkan tes dan jalankan `./build.on test-bootstrap`.

Sebelum memakai sintaks baru di dalam kompilator sendiri, build kompilator yang mendukungnya dan perbarui benih dengan `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Menambahkan Tes

Buat `src/test/onion/tests/MyFeature_test.on`. Build menjalankan setiap berkas `*_test.on` di sana.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Build kompilator, lalu jalankan tesnya:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Men-debug Kompilator

Lihat apa yang dihasilkan sebuah fase:

| Perintah | Yang ditampilkan |
|---|---|
| `onionc --dump-ast file.on` | Pohon setelah penguraian |
| `onionc --dump-typed-ast file.on` | Ringkasan pohon setelah pemeriksaan tipe |
| `onionc --profile-compile file.on` | Waktu yang dipakai setiap fase |
| `javap -c -p Name.class` | Bytecode |

Kesalahan dengan kode `I0000` adalah bug di kompilator. Pesannya menyebutkan fase yang gagal.

Anda juga dapat menyambungkan debugger JVM. Perintah ini menunggu debugger di porta 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Penataan Kode

[Arsitektur Kompilator](../reference/compiler-architecture.md) membahas fase satu per satu dan menyebutkan berkas masing-masing.

<!-- en: 966372983f -->
## Strategi Pengujian

Tes adalah kelas Onion yang dibangun di atas `onion.test.FunSuite`. Pembantu di `src/test/onion/src` memperluasnya:

| Perluas | Untuk menguji |
|---|---|
| `ShellSuite` | Yang dikembalikan (`runScript`) atau dicetak (`captureScript`) sebuah program |
| `CompilerSuite` | Diagnostik: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Petunjuk dalam pesan bahasa Inggris dan Jepang |
| `CliSuite` | Alat baris perintah |
| `CorpusSuite` | Berkas di repositori ini, seperti `run/` dan `docs/` |

Pesan kesalahan mengikuti lokal, dan CI menjalankan rangkaian tes dalam bahasa Inggris dan Jepang. Periksa kode kesalahan seperti `E0000`, bukan teks pesannya.

Menjalankan semuanya juga mengompilasi program contoh dan contoh dalam dokumentasi.

<!-- en: 060d66a4f3 -->
## Dokumentasi

<!-- en: db6d50f783 -->
### Dokumentasi Kode

Gunakan komentar dokumentasi untuk API publik Onion.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Dokumentasi Pengguna

Ubah halaman di `docs/` dan halaman bahasa Jepang di `docs/ja/` dalam PR yang sama. Berikan contoh kode di tempat yang terbantu olehnya; tes mengompilasinya.

<!-- en: 966f6ea5e7 -->
### Terjemahan

Sunting halaman bahasa Inggris dan Jepang, dan biarkan bahasa lain. Bahasa lain mengikuti bahasa Inggris bagian demi bagian:

- Setiap bagian yang diterjemahkan menyebutkan teks bahasa Inggris asalnya: `<!-- en: 0123456789 -->`.
- Ketika bagian bahasa Inggris berubah, situs menampilkan teks bahasa Inggris yang baru di sana.
- Jadi terjemahan tidak pernah usang dan tidak pernah menghentikan PR Anda.

Kompilasi alat situs satu kali, lalu gunakan perintah `translate`-nya:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` menandai setiap bagian yang perlu diterjemahkan dengan `todo`: `<!-- en: 0123456789 todo -->`.
2. Terjemahkan teks di bawah tanda itu, lalu hapus kata `todo`. Pertahankan sisa tandanya.
3. Biarkan kode, tautan, dan tingkat judul apa adanya. Komentar dalam kode boleh diterjemahkan. `site build` melaporkan perbedaan lainnya.

**Bahasa baru** memerlukan tiga hal: kodenya di bawah `translations` dalam `docs/site.json`, sebuah `docs/<code>/language.json` berisi nama bahasa, kata-kata menu, dan judul halaman, serta sebuah `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commit dan Pull Request

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) menjelaskan cara menamai commit, apa yang diperlukan Pull Request, dan apa yang terjadi padanya. Laporkan masalah keamanan sesuai petunjuk [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), jangan pernah lewat issue.

<!-- en: fe87a5f758 -->
## Proses Rilis

[RELEASING.md](../RELEASING.md) mencantumkan langkah-langkahnya.

<!-- en: 28b031ee7a -->
## Langkah Berikutnya

- [Build dari Kode Sumber](building.md) - Petunjuk build terperinci
- [Arsitektur Kompilator](../reference/compiler-architecture.md) - Bagian dalam kompilator
- [Spesifikasi Bahasa](../reference/specification.md) - Rincian bahasa
