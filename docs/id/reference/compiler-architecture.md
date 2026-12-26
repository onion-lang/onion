<!-- en: b887ec83ad -->
# Arsitektur Kompilator

Kompilator Onion mengubah berkas `.on` menjadi bytecode JVM dalam tujuh fase. Kompilator ini sendiri ditulis dalam Onion.

<!-- en: c2585966fd -->
## Ikhtisar

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` menjalankan fase secara berurutan. Fase yang menemukan kesalahan menghentikan kompilasi. Fase yang macet dilaporkan sebagai `I0000`, disertai nama fasenya.

Untuk melihat waktu yang dipakai setiap fase, kompilasi dengan `--profile-compile`.

<!-- en: 88821731d4 -->
## Letak Kode Sumbernya

Kompilator berada di dua pohon, karena [build](../contributing/building.md#how-the-build-works) mengompilasi yang satu sebelum yang lain:

| Pohon | Isinya |
|---|---|
| `src/main/onion/onion/compiler/` | Pemindai, kedua pohon sintaks, pencarian kelas, nilai kesalahan |
| `src/main/onion-late/onion/compiler/` | Fase-fasenya sendiri |

Path di bawah ini dimulai dari `onion/compiler/` di salah satu dari keduanya.

<!-- en: 9fd482972c -->
## Fase 1: Penguraian

Parsernya berjenis recursive descent dan ditulis tangan. Parser membaca token dari `parser/OnionScanner.on` dan membangun AST tanpa tipe, yang didefinisikan di `AST.on`.

Tata bahasanya dibagi ke dalam berkas-berkas di `parser/`:

| Berkas | Yang diurai |
|---|---|
| `TypeParser.on` | Tipe dan parameter |
| `LiteralParser.on` | Angka dan string |
| `ExpressionParser.on` | Operator, pemanggilan, lambda |
| `StatementParser.on` | Blok, alur kendali, pola |
| `DeclarationParser.on` | Fungsi, tipe, anggota |
| `OnionFastParser.on` | Seluruh berkas dan impornya |

Ketika parser gagal, `OnionSourceParsing.on` menjalankannya lagi dalam mode pemulihan. Putaran itu mengumpulkan beberapa kesalahan sintaks, bukan hanya yang pertama.

<!-- en: 9676dbb48f -->
## Fase 2: Penulisan Ulang

`rewrite/OnionRewriting.on` mengubah sintaks yang praktis menjadi sintaks yang lebih sederhana, sebelum tipe apa pun diketahui:

| Yang ditulis | Diubah di |
|---|---|
| `main` dengan parameter, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Instans trait | `TraitRewriting.on` |
| `enum` dengan `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Fase 3: Pemberian Tipe

`typing/TypingRun.on` menjalankan empat putaran atas semua berkas:

1. `OnionHeaderPass.on` mendaftarkan kelas, antarmuka, record, enum, dan alias.
2. `OnionOutlinePass.on` menentukan anggota, supertipe, dan parameter tipe.
3. `TypingBodyPass.on` memeriksa isi metode dan konstruktor, serta menyimpulkan tipe.
4. `OnionDuplicationPass.on` menemukan anggota ganda, dan metode yang menjadi sama karena penghapusan tipe.

Setelah itu efek dan kontrak diperiksa. Hasilnya adalah AST bertipe, yang didefinisikan di `TypedAST.on`: setiap ekspresi punya tipe, dan setiap nama menunjuk ke hal yang dimaksudnya.

Berkas di `typing/` yang perlu dikenal:

| Berkas | Yang dilakukan |
|---|---|
| `OnionExpressionDispatch.on` | Mengirim setiap jenis ekspresi ke kode yang memberinya tipe |
| `OnionNameResolution.on` | Menemukan tipe yang dimaksud sebuah nama |
| `MethodResolution.on` | Memilih di antara overload |
| `GenericMethodTypeArguments.on` | Menyimpulkan argumen tipe sebuah pemanggilan |
| `OnionMethodCalls.on` | Memberi tipe pada pemanggilan metode |

Kelas dicari lewat `ClassTable.on`, variabel lokal lewat `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Fase 4: Optimasi Pemanggilan Ekor

`optimization/OnionTailCallOptimization.on` mengubah metode yang memanggil dirinya sendiri di posisi ekor menjadi loop. Metode itu harus tidak dapat ditimpa oleh apa pun: private, static, final, atau berada di kelas yang tidak dapat diperluas.

<!-- en: 2afd6b3975 -->
## Fase 5: Optimasi Rekursi Timbal Balik

`optimization/OnionMutualRecursionOptimization.on` mengubah sekelompok metode `@TailRecursive` yang saling memanggil menjadi satu loop. Peringatan `W0016` muncul ketika sebuah kelompok tidak memenuhi syarat.

<!-- en: 1b7f753a7e -->
## Fase 6: Pembuatan Kode

`backend/asm/OnionCodeGeneration.on` menulis berkas kelas dengan pustaka [ASM](https://asm.ow2.io/). Berkas itu berjalan di Java 17 atau yang lebih baru.

| Berkas di `backend/asm/` | Yang dilakukan |
|---|---|
| `OnionCodeVisitor.on` | Mengirim setiap simpul AST bertipe ke kode yang mengeluarkannya |
| `MethodEmitter.on` | Menulis sebuah metode |
| `OnionLocalSlots.on` | Memberi slot kepada variabel lokal |
| `AsmUtil.on` | Memetakan tipe Onion ke tipe JVM |

<!-- en: 4a30e2176c -->
## Fase 7: Pemeriksaan Kontrak

`verification/OnionContractChecks.on` menjalankan bagian-bagian program yang baru saja dikompilasi:

- contoh penyangkal untuk klausa `history`;
- predikat dengan `ensures result`, pada nilai sampel;
- setiap `Shape`: yang dicetaknya harus terbaca kembali sebagai nilai yang sama.

Hanya kode tanpa efek ke luar yang dijalankan.

<!-- en: 162a4d4b9f -->
## Hasil dan Kesalahan

`OnionCompiler.on` adalah pintu masuk bagi alat-alatnya. `compile` mengembalikan `CompilationOutcome`:

- `Success(classes)`: berkas kelas, di memori;
- `Failure(errors)`: daftar `CompileError`.

`compileDetailed` juga memberikan peringatan, waktu, dan pohonnya.

`CompilationReporter.on` mencetak kesalahan beserta kode, tempat, dan sering kali petunjuknya:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Kode Kesalahan](error-codes.md) menjelaskan setiap kode.

<!-- en: dc785b21c2 -->
## Alat-Alatnya

Semua perintah memakai kompilator yang sama. Titik masuknya ada di `src/main/onion-late/onion/tools/`:

| Perintah | Berkas |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, yang menjalankan skrip lewat `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` menyimpan kelas-kelas sebuah skrip di memori dan memuatnya lewat `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Mengompilasi Diri Sendiri

Kompilator yang ditulis dalam bahasanya sendiri memerlukan salinan lama dirinya untuk memulai. Salinan itu adalah benih, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` memeriksa bahwa kompilator baru menghasilkan kembali berkas kelasnya sendiri byte demi byte.

<!-- en: 83ffe8871c -->
## Langkah Berikutnya

- [Spesifikasi Bahasa](specification.md) - Rincian bahasa
- [Build dari Kode Sumber](../contributing/building.md) - Mem-build kompilator
- [Panduan Pengembangan](../contributing/development.md) - Mengubah kompilator
