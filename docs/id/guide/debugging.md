<!-- en: 6e6b808c1d -->
# Debugging

Mulailah dari apa yang dikatakan laporan kesalahan. Lalu cetak nilainya, dan baru setelah itu hentikan program dengan debugger.

<!-- en: cd37de43b2 -->
## Membaca laporan

Skrip menyebut baris yang gagal dan menampilkannya. `onion run` juga demikian, beserta panggilan yang menuju ke sana:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Yang Anda jalankan | Untuk jejak lengkap |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | baris yang gagal ada di laporan; `--verbose` juga menampilkan apa yang dicetak pengujian |
| `java -jar app.jar` | selalu dicetak |

Dalam jejak, carilah berkas Anda sendiri:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Fungsi-fungsi `cart.on` berada di kelas `cartMain`. Kode sebuah lambda memiliki kelasnya sendiri, misalnya `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Mencetak dan mencatat log

- **`println(x)`** itu cepat. Record, list, dan map menampilkan isinya.
- **`Log::debug("cache", ["size": n])`** boleh tetap ada di program. Ia hanya mencetak dengan `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Menanyakan tipe

Jika kompilator tidak sependapat dengan Anda tentang sebuah tipe, tanyakan kepadanya. `:type` di REPL tidak menjalankan kode:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Editor dengan [language server](../tools/language-server.md) menampilkannya saat Anda menunjuk sebuah nama.

<!-- en: 3df8af2856 -->
## Melihat variabel tanpa melangkah satu per satu

`onion debug` menjalankan program sekali dan menulis laporan. Tidak perlu ada yang duduk di depan debugger, jadi ini cocok untuk agen AI, untuk log, dan saat terburu-buru. Exception disertai variabel dari setiap panggilan:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Untuk melihat bagaimana sebuah nilai terbentuk, ikuti sebuah fungsi. Setiap baris menunjukkan apa yang diubahnya:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Yang Anda inginkan | Opsi |
|---|---|
| Variabel pada sebuah baris atau fungsi | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Hanya kunjungan yang menarik | `--at "7 if sum > 100"` |
| Beberapa ekspresi, bukan semua variabel | `--at 7 --show "i.name()" --show "sum / 2"` |
| Setiap baris sebuah fungsi | `--trace total` |
| Juga exception yang ditangkap program | `--caught` |
| Lebih dari 5 kunjungan pertama ke suatu tempat | `--hits 50` |
| Jawaban lebih cepat dari 60 detik | `--timeout 5` |

- **Berlaku untuk** skrip, untuk proyek dengan `onion debug run -- <arguments>`, dan untuk pengujiannya dengan `onion debug test <name>`. Opsi ditulis sebelum kata-kata itu.
- **Program yang tidak berakhir** dihentikan pada batasnya. Laporan lalu menyebut posisi setiap thread beserta variabelnya, dan pada deadlock, siapa yang memegang kuncinya.
- **Yang dicetak program** berada di tempatnya di antara perhentian, setelah `out|` atau `err|`. Dari keluaran yang panjang, baris awal dan akhirnya disimpan.
- **Menampilkan nilai** menjalankan `toString()`-nya. `--show` atau `if` juga dapat memanggil metode program.
- **Kode keluar** adalah `0` jika program dapat dijalankan. Kode milik program sendiri ada di baris terakhir.

<!-- en: 10c394a06e -->
## Berhenti di sebuah baris

Di VS Code dengan [ekstensi Onion](../tools/language-server.md#vscode-integration), klik margin di samping baris itu lalu tekan F5. Program berhenti di sana dan menampilkan variabelnya.

Editor lain yang mendukung Debug Adapter Protocol, seperti Neovim atau Emacs, juga bisa melakukannya. [Siapkan](../tools/language-server.md#debugging) dengan `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Dengan jdb

Debugger JVM apa pun dapat menghentikan program Onion dan menampilkan variabelnya. Jalankan program agar menunggu debugger:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Sambungkan dari terminal lain. `jdb` disertakan dalam JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Perintah | Fungsi |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | memasang breakpoint, berdasarkan baris atau metode |
| `locals`, `print i` | menampilkan variabel, atau satu nilai |
| `next`, `step`, `cont` | menuju baris berikutnya, masuk ke panggilan, atau melanjutkan |
| `catch java.lang.IllegalArgumentException` | berhenti di tempat exception dilempar |

- Untuk jar, berikan opsi yang sama kepada Java: `java -agentlib:jdwp=... -jar app.jar`.
- Jalankan `unset ONION_JAVA_OPTS` setelah selesai. Jika tidak, setiap perintah `onion` menunggu debugger.
- **Pertahankan alamat `127.0.0.1`.** Siapa pun yang dapat menjangkau port itu dapat menjalankan kode atas nama Anda.

<!-- en: 6fdef30d5e -->
## Program yang macet atau lambat

Alat-alat JDK dapat dipakai pada program Onion yang sedang berjalan:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` menyebut fungsi dan baris Anda, seperti jejak. Ambil dua kali, berselang beberapa detik: baris yang muncul pada keduanya adalah tempat program menunggu.

Untuk melihat ke mana waktu terpakai, rekam dengan Flight Recorder lalu buka berkasnya di [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Untuk mengukur waktu satu bagian, gunakan `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Hanya di produksi

- Catat log dengan field agar dapat dicari: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` memberi setiap permintaan sebuah `id`. Baris exception memiliki id yang sama.
- [Menjalankan di Produksi](production.md) membahas log, metrik, dan pemeriksaan kesehatan.

<!-- en: e5c4aa8ce5 -->
## Kompilatornya yang salah

Jika kompilator crash, atau program melakukan hal yang berbeda dari kode sumbernya, itu bug di Onion. Persingkat program sependek mungkin dan [laporkan](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Langkah Berikutnya

- [Penjalan Skrip](../tools/script-runner.md) - Semua opsi `onion`
- [Kode Kesalahan](../reference/error-codes.md) - Arti sebuah kesalahan kompilasi
