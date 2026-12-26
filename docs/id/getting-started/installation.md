<!-- en: 046cef0142 -->
# Instalasi

Panduan ini membantu Anda memasang dan menyiapkan bahasa pemrograman Onion di sistem Anda.

<!-- en: baa24277b8 -->
## Pasang

Cukup satu perintah. Tidak perlu Java maupun hak administrator, dan bisa dijalankan di mesin yang masih kosong.

**Linux dan macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Buka terminal baru dan cobalah:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Yang dilakukan pemasang:

- **Onion:** mengunduh rilis terbaru dan mencocokkannya dengan checksum rilis itu. Anda mendapat `onion`, `onionc`, `onion-repl`, dan `onion-lsp` untuk editor.
- **Java:** memakai JDK 17 atau lebih baru milik Anda. Jika tidak ada, ia mengunduh JDK ([Eclipse Temurin](https://adoptium.net/)) yang hanya dipakai Onion. Java milik Anda tetap seperti semula.
- **PATH:** menambahkan perintah-perintah itu ke `PATH`, di berkas awal shell Anda atau di pengaturan pengguna Windows.

|  | Linux dan macOS | Windows |
|---|---|---|
| Lokasi pemasangan | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Memperbarui | Jalankan perintah itu lagi | Jalankan perintah itu lagi |
| Lokasi lain | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Rilis tertentu | `--version=0.170.0` | `-Version 0.170.0` |
| Tanpa mengunduh JDK | `--no-jdk` | `-NoJdk` |
| Menambahkan ekstensi VS Code | `--vscode` | `-VSCode` |
| Membiarkan `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Menghapus Onion | `--uninstall` | `-Uninstall` |

Opsi ditulis di akhir:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Cara Lain untuk Memasang

<!-- en: 8dae5e9d9c -->
### Unduh ZIP

Cara ini memerlukan JDK 17 atau lebih baru.

1. Unduh `onion-dist-<version>.zip` dari [halaman rilis](https://github.com/onion-lang/onion/releases).
2. Ekstrak arsipnya:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Tambahkan direktori `bin` di dalamnya ke `PATH` Anda.

<!-- en: d096ce56f4 -->
### Build dari Kode Sumber

Cara ini memerlukan JDK 17 atau lebih baru, dan tidak ada yang lain.

1. Klon repositorinya:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Build distribusinya. Saat pertama dijalankan, dependensi dengan versi yang sudah ditetapkan akan diunduh.
   ```bash
   ./build.on dist
   ```

   Di Windows, jalankan `java -jar bootstrap/seed/onion-seed.jar build.on dist` sebagai gantinya.

   Arsipnya adalah `target/standalone/onion-dist.zip`. Anda juga bisa menambahkan `target/standalone/dist/bin` langsung ke PATH.

3. Untuk mengemas kompilator dan dependensinya dalam satu JAR, jalankan
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Jalankan pemasang lokal jika Anda ingin perintah shell di `~/.local/bin`:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Memeriksa Instalasi

Pastikan Onion terpasang dengan benar:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## Waktu Mulai dan Flag JVM

Onion memulai satu JVM setiap kali dijalankan, dan pemuatan kompilator memakan banyak dari waktu itu. Onion menyimpan kelas-kelas tersebut dalam arsip awal ([class-data sharing](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)), yang memangkas waktu menjalankan `run/Hello.on` dari sekitar 0,32 detik menjadi 0,15 detik (JDK 21).

Anda tidak perlu melakukan apa pun:

- Saat pertama dijalankan, arsip dibuat di latar belakang. Ini memakan waktu sekitar dua detik.
- Setelah Onion atau JDK ditingkatkan, eksekusi berikutnya membuat arsip baru.
- Arsip itu adalah `lib/onion.jsa` (sekitar 20 MB) di sebelah `onion.jar`. Jika Anda tidak bisa menulis di sana, arsip ditaruh di direktori cache Onion (`$ONION_CACHE_DIR`, atau `~/.cache/onion` di Linux).

`ONION_CDS_ARCHIVE=<path>` menaruh arsip di tempat lain, dan `ONION_CDS_ARCHIVE=off` mematikannya.

Flag JVM tambahan ditulis di `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` membuat peluncur berhenti menyembunyikan pesan class sharing dari JVM. Dengan begitu Anda bisa mengetahui mengapa sebuah arsip diabaikan.

<!-- en: 994d935ab4 -->
### Enkoding konsol (Windows)

Di Windows, `onion`, `onionc`, `onion repl`, dan perintah proyek menulis keluaran dan diagnostiknya dalam UTF-8 jika tujuannya bukan konsol Windows: sebuah pipe, berkas, atau terminal seperti Git Bash (mintty). Konsol sungguhan (cmd.exe, PowerShell, Windows Terminal, terminal VS Code) mempertahankan code page-nya sendiri, yang memang sudah ditampilkan dengan benar. stdout dan stderr dinilai terpisah, jadi `onion script.on > out.txt` menulis UTF-8 ke berkas sementara diagnostik di konsol tetap terbaca. Di platform lain, yang berpengaruh hanya locale yang tidak ada: di dalam kontainer atau di bawah cron, Java akan mengubah setiap `é` menjadi `?`, pada keluaran, argumen, dan nama berkas. Di sana Onion memakai UTF-8. Berkas sumber dibaca sebagai UTF-8 kecuali `-encoding` menentukan lain.

Masukan standar mengikuti aturan yang sama: `IO::readLine` dan pembaca `IO` lainnya mendekode pipe atau berkas sebagai UTF-8 (`echo 日本語 | onion script.on`), dan konsol Windows dengan code page-nya sendiri, di JDK 17 seperti di JDK 18+. Platform lain membaca stdin sebagai UTF-8, seperti yang sudah dilakukan JDK 18+. `onion.Files` dan `file"…"` selalu membaca dan menulis teks sebagai UTF-8, apa pun charset platformnya; untuk yang lain, `Files::readText`/`writeText` menerima `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` mengganti pilihan ini:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Tidak diatur, atau `auto`, berarti perilaku yang dijelaskan di atas. Untuk menetapkan enkoding lain, gabungkan `native` dengan flag JVM sendiri di `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` dan `-Dstderr.encoding=...` di JDK 19+, `-Dsun.stdout.encoding=...` dan `-Dsun.stderr.encoding=...` di JDK 17 dan 18. Masukan standar ditetapkan dengan `-Donion.stdin.encoding=...`, yang dibiarkan apa adanya oleh peluncur; dengan `native`, stdin didekode dengan charset bawaan JVM, seperti sebelumnya.

<!-- en: ba97e5b705 -->
### Daemon kompilasi

Setiap kali dijalankan, `onionc` memulai JVM, memuat kompilator, dan mengompilasinya secara just-in-time sebelum sampai ke berkas Anda. Dengan `ONION_DAEMON=1`, `onionc` menyerahkan baris perintah ke proses kompilator yang menetap, lalu meneruskan keluaran dan kode keluarnya. Proses itu dimulai saat pertama dipakai, satu untuk setiap pengguna, JDK, dan instalasi Onion. Daemon menyimpan kompilator yang sudah panas di antara eksekusi, sehingga kompilasi satu berkas biasa hanya memakan sebagian kecil waktunya:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Daemon berhenti sendiri setelah 30 menit tanpa pekerjaan; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (atau `status`) mengendalikannya secara manual. Ia mendengarkan pada Unix domain socket di direktori yang hanya bisa Anda baca (`$XDG_RUNTIME_DIR` atau direktori sementara; ganti dengan `ONION_DAEMON_SOCKET`), sehingga memerlukan Java 16 atau lebih baru. Jika daemon tidak bisa dihubungi atau dimulai, `onionc` mengompilasi di prosesnya sendiri seperti sebelumnya. `ONION_DAEMON_JAVA_OPTS` menambahkan flag JVM ke daemon itu sendiri. `onion script.on` juga memakainya: daemon mengompilasi dan menyerahkan kembali kelas-kelasnya, dan programnya sendiri tetap berjalan di proses Anda, seperti biasa.

<!-- en: 663008ccfa -->
## Menyiapkan IDE

<!-- en: 0ea7605785 -->
### Visual Studio Code

Cari "Onion Language" di tampilan Extensions, atau buka [halaman Marketplace-nya](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). VSCodium, Cursor, dan Windsurf menemukannya di [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Buka sebuah berkas `.on`, dan ekstensi akan menawarkan untuk memasang Onion juga.

Dari terminal, `--vscode` membuat pemasang menambahkan ekstensinya juga, di editor mana pun di atas.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Buka berkas `.on`, klik di kiri nomor baris untuk memasang breakpoint, lalu tekan F5. Anda mendapat pesan kesalahan, pelengkapan, pencarian referensi, dan debugger ([language server](../tools/language-server.md)).

- **Jika Onion berada di tempat lain,** atur `ONION_HOME` ke direktori yang berisi `bin`, atau atur `onion.serverPath` di VS Code ke path `onion-lsp`.
- **Untuk menambahkan ekstensi secara manual,** ambil `editors/onion-lang.vsix` dari distribusi, lalu jalankan `code --install-extension onion-lang.vsix`. Rilis menyertakannya mulai dari 0.171.0.

<!-- en: 2d5c74c8b5 -->
### Editor lain

Editor apa pun yang mendukung Language Server Protocol dapat menjalankan `onion-lsp`. Ia berkomunikasi lewat masukan dan keluaran standar. Lihat [Language Server](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Untuk mengembangkan kompilator Onion itu sendiri:

Buka akar repositori dan atur sebuah JDK. Jalankan `./build.on test` di terminal untuk mengambil dependensi, membuat build, dan menjalankan rangkaian tes Onion.

<!-- en: 455dc78d44 -->
## Langkah Berikutnya

- [Tutorial Hello World](hello-world.md) - Tulis program Onion pertama Anda
- [Panduan Mulai Cepat](quick-start.md) - Pelajari fitur-fitur penting
- Berasal dari [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md), atau [Python](../guide/from-python.md)
