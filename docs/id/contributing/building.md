<!-- en: 5688e59e83 -->
# Build dari Kode Sumber

Anda memerlukan Git dan JDK versi 17 atau yang lebih baru. Tidak ada lagi yang perlu dipasang.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

Build-nya adalah `build.on`, sebuah skrip Onion. Skrip ini dijalankan oleh kompilator benih yang tersimpan di repositori, `bootstrap/seed/onion-seed.jar`.

Di Windows, jalankan lewat Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Tugas

Jalankan `./build.on <task>` dari direktori akar repositori.

| Tugas | Yang dilakukan | Hasil di `target/standalone/` |
|---|---|---|
| `build` | Mem-build kompilator, pustaka, dan alat-alatnya | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Menjalankan `test-onion`, `test-llm`, dan `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Menguji kompilator, pustaka, dan alat-alatnya | `onion-tests.xml` |
| `test-bootstrap` | Hanya memeriksa bahwa kompilator menghasilkan dirinya kembali byte demi byte. Sudah termasuk dalam `test-onion` |  |
| `test-llm` | Mem-build dan menguji [pustaka tambahan LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Menguji skrip milik repositori dan mem-build situs ini |  |
| `assembly` | Mengemas kompilator dan dependensinya menjadi satu JAR | `onion-assembly.jar` |
| `dist` | Mengemas distribusi | `onion-dist.zip` |
| `maven` | Menyiapkan berkas yang diterbitkan sebuah rilis ke Maven Central | `maven/` |
| `release` | Menjalankan `test`, `assembly`, dan `dist` bersama-sama | semua yang di atas kecuali `maven/` |
| `update-seed` | Mengganti benih dengan kompilator yang baru saja di-build | `bootstrap/seed/onion-seed.jar` |

Satu build memakan waktu sekitar 15 detik. Seluruh rangkaian tes memakan waktu sekitar 8 menit pada 4 inti.

| Opsi | Arti |
|---|---|
| `--language en` atau `--language ja` | Lokal yang dipakai saat tes berjalan. Nilai bawaannya adalah lokal mesin |
| `--offline` | Gagal alih-alih mengunduh dependensi yang belum ada |
| `--with-maven` | Bersama `test`, lakukan juga yang dilakukan `maven` |
| `--version X.Y.Z` | Versi yang ditulis `maven`, nilai bawaannya `0.0.0-local` |

Build pertama mengunduh dependensi dari Maven Central. `project/dependencies.lock` mengunci setiap dependensi dengan checksum.

Setiap build dimulai dari kode sumber, jadi tidak ada yang perlu dibersihkan. Hapus `target` untuk membuang semua keluaran, termasuk dependensi yang diunduh.

<!-- en: c7fed0a915 -->
## Cara Kerja Build

1. Benih mengompilasi `src/main/onion`.
2. Benih mengompilasi `src/main/onion-late` berdasarkan kelas-kelas itu.
3. Kompilator baru mengompilasi ulang kedua pohon. Hasilnya hanya berisi kelas-kelas ini.

Kedua pohon Onion hanya boleh memakai sintaks yang dipahami benih. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) menjelaskan urutannya.

<!-- en: df42b71eff -->
## Menggunakan Hasilnya

`target/standalone/dist` adalah instalasi yang lengkap:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` berjalan sendiri. `java -jar` menjalankan kompilator, `onionc`. Untuk menjalankan skrip, sebutkan titik masuknya:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Menjalankan Satu Rangkaian Tes {#one-suite}

Lakukan build dahulu. Lalu kompilasi pembantu tes bersama satu kali, dan jalankan berkas tes mana pun sebagai skrip:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Jalankan dari `src/test/onion`; tes menemukan repositori dari sana.
- Setelah mengubah kompilator, jalankan lagi `./build.on build` dari direktori akar.
- Untuk lokal Jepang, atur `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` juga memerlukan driver basis data H2. Atur `CLASSPATH` ke berkas `h2-*.jar` di `target/standalone/dependencies`, yang diunduh oleh `./build.on test-onion`.

<!-- en: 6e1d173384 -->
## Pengukuran Kinerja

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

Laporannya ditulis ke `target/readiness/benchmark-v3.json`. Untuk memeriksa dengan cepat bahwa pengukuran berjalan, pakai pengaturan terkecil:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

Yang diukur:

- mengompilasi `run/Hello.on`, `run/TodoManager.on`, dan `run/StatsApp.on` di JVM yang sudah panas;
- proses `onion run/Hello.on` yang baru, termasuk JVM mulai dan berhenti;
- masukan ke satu sesi REPL yang terus membesar;
- mengompilasi 20 berkas di `benchmarks/fixtures/automation-project/` sekaligus.

Masing-masing diukur 25 kali dengan batas waktu 30 detik. Proses baru mendapat 3 pemanasan dan yang lain 8; `--warmups N` mengubah semuanya. Laporan menyimpan waktu mentah, median, dan p95, serta pengaturan dan mesin yang dipakai untuk mengukur.

Batas-batas ini adalah tonggak praktis pertama:

| Pengukuran | Median | p95 |
|---|---:|---:|
| Proses `onion Hello.on` baru | 1.5 s | 2.5 s |
| Mengompilasi `Hello.on`, sudah panas | 150 ms | 300 ms |
| Mengompilasi `StatsApp.on`, sudah panas | 750 ms | 1.2 s |
| Masukan REPL berikutnya | 100 ms | 250 ms |
| Proyek 20 berkas, sekitar 2.000 baris | 2.0 s | 3.0 s |

Batas ini hanya berlaku di mesin acuan: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, dua prosesor, memori 4 GiB, heap maksimum 2 GiB, dan G1. Di sana, hasil yang melewati batas membuat pengukuran gagal. Di tempat lain, laporan menyebutkan `informational`.

Untuk melihat ke mana waktu satu kompilasi terpakai, gunakan `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

Adapun `benchmarks/runtime/Idioms.on` mengukur kode yang dihasilkan. Program ini membandingkan cara menulis yang alami dengan loop yang ditulis tangan; rasio mendekati 1 berarti cara alami tidak menambah biaya:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

Server web punya skrip sendiri, untuk membandingkan kecepatannya dengan nginx dan untuk beban berjam-jam: lihat [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) membandingkan program-program kecil dengan program yang sama dalam Go dan Rust.

<!-- en: b0d46fb087 -->
## Pemecahan Masalah

| Pesan | Yang harus dilakukan |
|---|---|
| `run this from the root of the checkout` | Pindah dengan `cd` ke direktori yang berisi `build.on` |
| `Missing offline dependency` | Jalankan sekali tanpa `--offline` |
| `HTTP 429 fetching ...` | Maven Central sedang membatasi alamat Anda; coba lagi nanti |
| `Unexpected contents: ...` | Hapus berkas yang disebutkan, lalu build lagi |
| `UnsupportedClassVersionError` | `java -version` menunjukkan JDK yang lebih lama dari 17; di macOS, jalankan `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Langkah Berikutnya

- [Panduan Pengembangan](development.md) - Berkontribusi ke Onion
- [Arsitektur Kompilator](../reference/compiler-architecture.md) - Bagian dalam
- [Pengujian](development.md#testing-strategy) - Menulis tes
